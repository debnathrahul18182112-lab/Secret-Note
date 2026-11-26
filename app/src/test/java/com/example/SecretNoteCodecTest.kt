package com.example

import com.example.data.DecodeLinkResult
import com.example.data.SecretNoteCodec
import com.example.data.UnlockResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretNoteCodecTest {

    @Test
    fun roundTripPlainMessageWithBanglaAndEmoji() {
        val original = "হ্যালো বন্ধু! Secret message 🔐✨\nLine 2 with \"quotes\" & slashes \\/"
        val encoded = SecretNoteCodec.encodePayload(original, "")
        val link = SecretNoteCodec.buildShareLink("https://rahul.github.io/SecretNote/", encoded)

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
        val whatsAppShare = "Tomar jonno ekta secret message pathiyechi 👇\nhttps://user.github.io/SecretNote/#$encoded"

        val decoded = SecretNoteCodec.decodeLink(whatsAppShare)
        assertTrue(decoded is DecodeLinkResult.Success)
        val payload = (decoded as DecodeLinkResult.Success).payload
        assertTrue(payload.isPasswordProtected)

        // Wrong password rejected
        assertTrue(SecretNoteCodec.unlock(payload, "wrong") is UnlockResult.WrongPassword)

        // Correct password reveals exact original message
        val unlocked = SecretNoteCodec.unlock(payload, password)
        assertTrue(unlocked is UnlockResult.Unlocked)
        assertEquals(original, (unlocked as UnlockResult.Unlocked).plaintext)
    }

    @Test
    fun decodesExactPayloadGeneratedByWebHtml() {
        // Exact Base64URL for {"m":"Hello Bangla!","p":false,"v":""}
        val webPayload = "eyJtIjoiSGVsbG8gQmFuZ2xhISIsInAiOmZhbHNlLCJ2IjoiIn0"
        val decoded = SecretNoteCodec.decodeLink("https://example.github.io/secretnote/#$webPayload")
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
}
