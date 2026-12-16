package com.example.data

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

enum class ImageQualityPreset(
    val id: String,
    val maxDimension: Int,
    val mimeType: String,
    val quality: Int,
    val extension: String,
    val label: String
) {
    COMPACT_1080(
        id = "compact",
        maxDimension = 1080,
        mimeType = "image/webp",
        quality = 80,
        extension = "webp",
        label = "Compact 1080px WebP"
    ),
    HIGH_1600(
        id = "high",
        maxDimension = 1600,
        mimeType = "image/webp",
        quality = 88,
        extension = "webp",
        label = "High 1600px"
    )
}

data class AttachedMediaDraft(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val cleanBitmap: Bitmap,
    val previewBitmap: ImageBitmap
)

data class DecodedMediaItem(
    val name: String,
    val mime: String,
    val rawBytes: ByteArray,
    val imageBitmap: ImageBitmap,
    val blurredBitmap: ImageBitmap
)

object MediaAttachmentHelper {

    const val MAX_ATTACHMENTS = 4
    private const val MAX_INPUT_BYTES = 25 * 1024 * 1024

    /**
     * Decodes a picked photo into an in-memory Bitmap scaled to <= 1600px with EXIF orientation
     * applied and ALL EXIF/GPS/camera metadata completely stripped.
     */
    suspend fun processPickedImage(context: Context, uri: Uri): AttachedMediaDraft? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = decodeAndStripMetadata(context, uri, maxDim = 1600) ?: return@runCatching null
                val name = "img_${System.currentTimeMillis() % 10000}"
                AttachedMediaDraft(
                    displayName = name,
                    cleanBitmap = bitmap,
                    previewBitmap = bitmap.asImageBitmap()
                )
            }.getOrNull()
        }

    suspend fun encodeDraftsToMediaItems(
        drafts: List<AttachedMediaDraft>,
        preset: ImageQualityPreset
    ): List<VaultMediaItem> = withContext(Dispatchers.Default) {
        drafts.mapIndexed { index, draft ->
            val scaled = scaleBitmapIfNeeded(draft.cleanBitmap, preset.maxDimension)
            val baos = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            scaled.compress(format, preset.quality, baos)
            if (scaled !== draft.cleanBitmap) {
                scaled.recycle()
            }
            val encodedBytes = baos.toByteArray()
            VaultMediaItem(
                mime = preset.mimeType,
                name = "img_${index + 1}.${preset.extension}",
                dataBase64 = SecretNoteCodec.standardBase64Encode(encodedBytes)
            )
        }
    }

    suspend fun decodeMediaItemsInMemory(items: List<VaultMediaItem>): List<DecodedMediaItem> =
        withContext(Dispatchers.Default) {
            items.mapNotNull { item ->
                val raw = item.decodeBytes() ?: return@mapNotNull null
                val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@mapNotNull null
                val blurred = createPrivacyBlurBitmap(bmp)
                DecodedMediaItem(
                    name = item.name,
                    mime = item.mime,
                    rawBytes = raw,
                    imageBitmap = bmp.asImageBitmap(),
                    blurredBitmap = blurred.asImageBitmap()
                )
            }
        }

    /**
     * Generates a heavily blurred preview bitmap in memory so Privacy Shield works identically
     * on API 26-30 (where Compose Modifier.blur is a no-op) as well as API 31+.
     */
    private fun createPrivacyBlurBitmap(source: Bitmap): Bitmap {
        val tinyW = 14
        val tinyH = (source.height.toFloat() / source.width.coerceAtLeast(1) * tinyW)
            .toInt()
            .coerceIn(8, 22)
        val downscaled = Bitmap.createScaledBitmap(source, tinyW, tinyH, true)
        val upscaledW = (source.width / 4).coerceIn(64, 240)
        val upscaledH = (source.height / 4).coerceIn(64, 240)
        val blurred = Bitmap.createScaledBitmap(downscaled, upscaledW, upscaledH, true)
        if (downscaled !== source) downscaled.recycle()
        return blurred
    }

    suspend fun readBytesFromUri(context: Context, uri: Uri): ByteArray? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_INPUT_BYTES) {
                            throw IllegalStateException("File exceeds 25 MB limit")
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
            }.getOrNull()
        }

    suspend fun createGdropShareIntent(
        context: Context,
        encryptedBytes: ByteArray
    ): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "gdrop").apply { mkdirs() }
            exportDir.listFiles()?.forEach { it.delete() }
            val file = File(exportDir, "GhostDrop_${System.currentTimeMillis()}.gdrop")
            file.writeBytes(encryptedBytes)

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "GhostDrop Encrypted Bundle")
                clipData = ClipData.newRawUri("GhostDrop Encrypted Bundle", contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(sendIntent, "Share Encrypted .gdrop File")
        }
    }

    /**
     * Explicit user-triggered Save to Gallery (Pictures/GhostDrop) via MediaStore on API 29+ (zero permissions).
     * Returns false on API 26-28 so caller can trigger SAF CreateDocument fallback without WRITE_EXTERNAL_STORAGE.
     */
    suspend fun saveToGalleryMediaStore(
        context: Context,
        media: DecodedMediaItem
    ): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, media.name)
                put(MediaStore.Images.Media.MIME_TYPE, media.mime)
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/GhostDrop"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(itemUri)?.use { out ->
                out.write(media.rawBytes)
                out.flush()
            } ?: return@runCatching false

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
            true
        }.getOrDefault(false)
    }

    private fun decodeAndStripMetadata(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                if (w > maxDim || h > maxDim) {
                    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
                    decoder.setTargetSize(
                        (w * ratio).toInt().coerceAtLeast(1),
                        (h * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        }

        // API 26-27 fallback: decode bounds, downsample, read Exif orientation, rotate, strip EXIF
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim * 2 ||
            boundsOpts.outHeight / sampleSize > maxDim * 2
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val rotated = rotateBitmap(rawBmp, orientation)
        if (rotated !== rawBmp) rawBmp.recycle()
        val scaled = scaleBitmapIfNeeded(rotated, maxDim)
        if (scaled !== rotated) rotated.recycle()
        return scaled
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDimension && h <= maxDimension) return bitmap
        val ratio = minOf(maxDimension.toFloat() / w, maxDimension.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
