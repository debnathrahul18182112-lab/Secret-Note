package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class RelayUploadResult(
    val blobId: String,
    val relayCode: String
)

/**
 * Ephemeral encrypted binary relay client.
 * Uploads ONLY opaque AES-256-GCM binary ciphertext (application/octet-stream, zero image headers)
 * to bytebin.lucko.me (primary) or paste.rs (fallback).
 */
object EncryptedRelayClient {
    private const val BYTEBIN_POST_URL = "https://bytebin.lucko.me/post"
    private const val BYTEBIN_GET_PREFIX = "https://bytebin.lucko.me/"
    private const val PASTERS_URL = "https://paste.rs/"
    private const val USER_AGENT = "GhostDrop-Android/2.0"
    private const val TIMEOUT_MS = 18_000
    private const val MAX_DOWNLOAD_BYTES = 20 * 1024 * 1024
    private val B64_PREFIX = "GD2B64:".toByteArray(StandardCharsets.US_ASCII)

    suspend fun uploadEncryptedBlob(ciphertext: ByteArray): Result<RelayUploadResult> =
        withContext(Dispatchers.IO) {
            // 1. Primary: bytebin.lucko.me/post (CORS-enabled for GitHub Pages browser reader)
            val bytebinAttempt = runCatching { uploadToBytebin(ciphertext) }
            if (bytebinAttempt.isSuccess) return@withContext bytebinAttempt

            // 2. Fallback: paste.rs (encoded as text-safe GD2B64:<base64url> so no bytes corrupt)
            val pasteAttempt = runCatching { uploadToPasteRs(ciphertext) }
            if (pasteAttempt.isSuccess) return@withContext pasteAttempt

            Result.failure(
                bytebinAttempt.exceptionOrNull()
                    ?: pasteAttempt.exceptionOrNull()
                    ?: IllegalStateException("Encrypted relay upload failed. Use 'Share as .gdrop File' for 100% offline sharing.")
            )
        }

    suspend fun downloadEncryptedBlob(info: RelayLinkInfo): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = resolveRelayGetUrl(info)
                    ?: throw IllegalArgumentException("Unsupported relay identifier")
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    useCaches = false
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/octet-stream, text/plain, */*")
                }
                try {
                    val code = conn.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_FOUND || code == 410) {
                        throw IllegalStateException("Encrypted relay blob expired or no longer available.")
                    }
                    if (code !in 200..299) {
                        throw IllegalStateException("Relay returned HTTP $code")
                    }
                    val out = ByteArrayOutputStream()
                    conn.inputStream.use { input ->
                        val buffer = ByteArray(16 * 1024)
                        var total = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_DOWNLOAD_BYTES) {
                                throw IllegalStateException("Encrypted payload exceeds 20 MB limit")
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                    val rawBytes = out.toByteArray()
                    unwrapEnvelopeBytes(rawBytes)
                } finally {
                    conn.disconnect()
                }
            }
        }

    internal fun unwrapEnvelopeBytes(rawBytes: ByteArray): ByteArray {
        if (SecretNoteCodec.isV2BinaryEnvelope(rawBytes)) {
            return rawBytes
        }
        val text = String(rawBytes, StandardCharsets.UTF_8).trim()
        val payloadB64 = when {
            text.startsWith("GD2B64:") -> text.removePrefix("GD2B64:").trim()
            else -> text
        }
        val decoded = SecretNoteCodec.base64UrlDecode(payloadB64)
        if (decoded != null && SecretNoteCodec.isV2BinaryEnvelope(decoded)) {
            return decoded
        }
        return rawBytes
    }

    fun buildRelayFragment(
        upload: RelayUploadResult,
        fragmentKey: String?
    ): String {
        val sb = StringBuilder()
        sb.append("b=").append(upload.blobId)
        sb.append("&r=").append(upload.relayCode)
        if (!fragmentKey.isNullOrEmpty()) {
            sb.append("&k=").append(fragmentKey)
        }
        return sb.toString()
    }

    private fun resolveRelayGetUrl(info: RelayLinkInfo): String? {
        val safeId = info.blobId.trim()
        if (!Regex("^[A-Za-z0-9_-]{3,64}$").matches(safeId)) return null
        return when (info.relayCode.lowercase()) {
            "bb", "bytebin" -> "$BYTEBIN_GET_PREFIX$safeId"
            "prs", "pasters", "paste.rs" -> "$PASTERS_URL$safeId"
            else -> null
        }
    }

    private fun uploadToBytebin(ciphertext: ByteArray): RelayUploadResult {
        val conn = (URL(BYTEBIN_POST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            useCaches = false
            setFixedLengthStreamingMode(ciphertext.size)
            setRequestProperty("Content-Type", "application/octet-stream")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            conn.outputStream.use { it.write(ciphertext) }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Bytebin upload failed (HTTP $code)")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val key = JSONObject(body).optString("key", "").trim()
            if (key.isEmpty()) throw IllegalStateException("Missing blob key from bytebin")
            RelayUploadResult(blobId = key, relayCode = "bb")
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadToPasteRs(ciphertext: ByteArray): RelayUploadResult {
        val textPayload = (B64_PREFIX + SecretNoteCodec.base64UrlEncode(ciphertext).toByteArray(StandardCharsets.US_ASCII))
        val conn = (URL(PASTERS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            useCaches = false
            setFixedLengthStreamingMode(textPayload.size)
            setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            conn.outputStream.use { it.write(textPayload) }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Paste.rs upload failed (HTTP $code)")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            val blobId = body.substringAfterLast('/').trim()
            if (!Regex("^[A-Za-z0-9_-]{3,64}$").matches(blobId)) {
                throw IllegalStateException("Invalid paste.rs key")
            }
            RelayUploadResult(blobId = blobId, relayCode = "prs")
        } finally {
            conn.disconnect()
        }
    }
}
