package com.example

import com.example.data.DecodeLinkResult
import com.example.data.DecryptV2Result
import com.example.data.ParsedVaultInput
import com.example.data.SecretNoteCodec
import com.example.data.UnlockResult
import com.example.data.VaultMediaItem
import com.example.data.VaultNoteBundle
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretNoteCodecTest {

    @Test
    fun roundTripPlainMessageWithBanglaAndEmoji() {
        val original = "হ্যালো বন্ধু! Secret message 🔐✨\nLine 2 with \"quotes\" & slashes \\/"
        val encoded = SecretNoteCodec.encodePayload(original, "")
        val link = SecretNoteCodec.buildShareLink("https://eclipse-lab-dev.github.io/Secret-Note/", encoded)

        val decoded = SecretNoteCodec.decodeLink(link)
        assertTrue(decoded is DecodeLinkResult.Success)
        val payload = (decoded as DecodeLinkResult.Success).payload
        assertFalse(payload.isPasswordProtected)
        assertEquals(original, payload.message)
    }

    @Test
    fun roundTripPasswordProtectedMessage() {
        val original = "Tomar secret PIN holo 9876 🔐 বাংলা টেক্সট!"
        val password = "mySecret123"
        val encoded = SecretNoteCodec.encodePayload(original, password)
        val whatsAppShare = "Tomar jonno ekta secret message pathiyechi 👇\nhttps://eclipse-lab-dev.github.io/Secret-Note/#$encoded"

        val decoded = SecretNoteCodec.decodeLink(whatsAppShare)
        assertTrue(decoded is DecodeLinkResult.Success)
        val payload = (decoded as DecodeLinkResult.Success).payload
        assertTrue(payload.isPasswordProtected)

        assertTrue(SecretNoteCodec.unlock(payload, "wrong") is UnlockResult.WrongPassword)

        val unlocked = SecretNoteCodec.unlock(payload, password)
        assertTrue(unlocked is UnlockResult.Unlocked)
        assertEquals(original, (unlocked as UnlockResult.Unlocked).plaintext)
    }

    @Test
    fun decodesExactPayloadGeneratedByWebHtml() {
        val webPayload = "eyJtIjoiSGVsbG8gQmFuZ2xhISIsInAiOmZhbHNlLCJ2IjoiIn0"
        val decoded = SecretNoteCodec.decodeLink("https://eclipse-lab-dev.github.io/Secret-Note/#$webPayload")
        assertTrue(decoded is DecodeLinkResult.Success)
        val payload = (decoded as DecodeLinkResult.Success).payload
        assertEquals("Hello Bangla!", payload.message)
        assertFalse(payload.isPasswordProtected)
    }

    @Test
    fun rejectsMalformedPayload() {
        val decoded = SecretNoteCodec.decodeLink("https://example.com/not-a-secret-link")
        assertTrue(decoded is DecodeLinkResult.Invalid)
    }

    @Test
    fun v2RoundTripPasswordProtectedWithMedia() {
        val sampleBytes = byteArrayOf(1, 2, 3, 4, 5, 99, -12, 42)
        val bundle = VaultNoteBundle(
            version = 2,
            text = "Private drop with media 📸 বাংলা",
            createdAt = 1_700_000_000_000L,
            expireHours = 0,
            blurDefault = true,
            media = listOf(
                VaultMediaItem(
                    mime = "image/webp",
                    name = "img_1.webp",
                    dataBase64 = SecretNoteCodec.standardBase64Encode(sampleBytes)
                )
            )
        )
        val envelope = SecretNoteCodec.encryptV2Bundle(bundle, password = "ghost-password")
        assertTrue(SecretNoteCodec.isV2BinaryEnvelope(envelope))
        assertTrue(SecretNoteCodec.requiresPasswordPrompt(envelope))

        val wrong = SecretNoteCodec.decryptV2Envelope(envelope, passwordOrKey = "wrong")
        assertTrue(wrong is DecryptV2Result.WrongPassword)

        val ok = SecretNoteCodec.decryptV2Envelope(envelope, passwordOrKey = "ghost-password")
        assertTrue(ok is DecryptV2Result.Success)
        val decoded = ok as DecryptV2Result.Success
        assertTrue(decoded.wasPasswordProtected)
        assertEquals(bundle.text, decoded.bundle.text)
        assertTrue(decoded.bundle.blurDefault)
        assertEquals(1, decoded.bundle.media.size)
        assertArrayEquals(sampleBytes, decoded.bundle.media[0].decodeBytes())
    }

    @Test
    fun v2RoundTripDirectInlineLinkAndFragmentKey() {
        val bundle = VaultNoteBundle(
            version = 2,
            text = "Direct inline v2 message",
            createdAt = 1_700_000_000_000L,
            expireHours = 24,
            blurDefault = false
        )
        val frag = SecretNoteCodec.encodeV2InlineFragment(bundle, password = "")
        val link = SecretNoteCodec.buildV2ShareLink("https://eclipse-lab-dev.github.io/Secret-Note/", frag)

        val parsed = SecretNoteCodec.inspectInput(link)
        assertTrue(parsed is ParsedVaultInput.V2Inline)
        val inline = parsed as ParsedVaultInput.V2Inline
        assertFalse(SecretNoteCodec.requiresPasswordPrompt(inline.envelopeBytes))

        val result = SecretNoteCodec.decryptV2Envelope(
            inline.envelopeBytes,
            passwordOrKey = null,
            nowMs = 1_700_000_000_000L + 3_600_000L
        )
        assertTrue(result is DecryptV2Result.Success)
        assertEquals("Direct inline v2 message", (result as DecryptV2Result.Success).bundle.text)

        val fragKey = SecretNoteCodec.generateRandomKeyToken()
        val relayEnvelope = SecretNoteCodec.encryptV2Bundle(bundle, password = "", fragmentKey = fragKey)
        val missingKeyRes = SecretNoteCodec.decryptV2Envelope(relayEnvelope, passwordOrKey = null)
        assertTrue(missingKeyRes is DecryptV2Result.PasswordRequired)
        val withKeyRes = SecretNoteCodec.decryptV2Envelope(
            relayEnvelope,
            passwordOrKey = fragKey,
            nowMs = 1_700_000_000_000L + 3_600_000L
        )
        assertTrue(withKeyRes is DecryptV2Result.Success)
    }

    @Test
    fun v2ExpirationEnforced() {
        val created = 1_700_000_000_000L
        val bundle = VaultNoteBundle(
            version = 2,
            text = "Expiring drop",
            createdAt = created,
            expireHours = 24,
            blurDefault = true
        )
        val envelope = SecretNoteCodec.encryptV2Bundle(bundle, password = "")
        val expiredResult = SecretNoteCodec.decryptV2Envelope(
            envelope,
            passwordOrKey = null,
            nowMs = created + 25L * 3_600_000L
        )
        assertTrue(expiredResult is DecryptV2Result.Expired)
    }

    @Test
    fun v2RelayLinkInspectionParsesCleanly() {
        val text = "Tomar jonno ekta GhostDrop pathiyechi 👇\nhttps://eclipse-lab-dev.github.io/Secret-Note/#b=AbCd123&r=bb&k=SecretKeyToken_123."
        val parsed = SecretNoteCodec.inspectInput(text)
        assertTrue(parsed is ParsedVaultInput.RelayBlob)
        val relay = (parsed as ParsedVaultInput.RelayBlob).info
        assertEquals("AbCd123", relay.blobId)
        assertEquals("bb", relay.relayCode)
        assertEquals("SecretKeyToken_123", relay.fragmentKey)
    }
}
