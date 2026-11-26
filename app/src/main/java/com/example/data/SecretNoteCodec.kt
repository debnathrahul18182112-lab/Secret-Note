package com.example.data

import java.nio.charset.StandardCharsets

/**
 * Payload model 100% compatible with SecretNote web HTML format:
 * { "m": "<message or xor-ciphered message>", "p": <true|false>, "v": "<xor VALID_CHECK or empty>" }
 */
data class SecretPayload(
    val message: String,
    val isPasswordProtected: Boolean,
    val validator: String
)

sealed interface DecodeLinkResult {
    data class Success(val payload: SecretPayload) : DecodeLinkResult
    data object Invalid : DecodeLinkResult
}

sealed interface UnlockResult {
    data class Unlocked(val plaintext: String) : UnlockResult
    data object WrongPassword : UnlockResult
}

object SecretNoteCodec {
    private const val VALID_SENTINEL = "VALID_CHECK"
    private const val BASE64_URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    /**
     * UTF-16 code-unit XOR cipher matching the JavaScript implementation:
     * String.fromCharCode(text.charCodeAt(i) ^ pass.charCodeAt(i % pass.length))
     */
    fun xorCipher(text: String, password: String): String {
        if (password.isEmpty()) return text
        val result = StringBuilder(text.length)
        for (i in text.indices) {
            val xored = text[i].code xor password[i % password.length].code
            result.append(xored.toChar())
        }
        return result.toString()
    }

    /**
     * Encodes a secret message and optional password into a compact Base64URL payload fragment.
     */
    fun encodePayload(message: String, password: String): String {
        val hasPass = password.isNotEmpty()
        val payload = SecretPayload(
            message = if (hasPass) xorCipher(message, password) else message,
            isPasswordProtected = hasPass,
            validator = if (hasPass) xorCipher(VALID_SENTINEL, password) else ""
        )
        val json = serializePayloadJson(payload)
        val utf8Bytes = json.toByteArray(StandardCharsets.UTF_8)
        return base64UrlEncode(utf8Bytes)
    }

    /**
     * Builds the final shareable URL for any base address (GitHub Pages, Custom HTTPS, or secretnote://open).
     */
    fun buildShareLink(baseUrl: String, encodedPayload: String): String {
        val cleanBase = baseUrl.trim().substringBefore('#')
        return if (cleanBase.isEmpty()) {
            "#$encodedPayload"
        } else {
            "$cleanBase#$encodedPayload"
        }
    }

    /**
     * Extracts the encoded payload from a full URL, WhatsApp share text, deep link, or raw Base64URL string.
     */
    fun extractEncodedPayload(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        // Look for any URL or fragment containing #<base64url>
        val hashRegex = Regex("#([A-Za-z0-9_-]{8,})")
        val hashMatch = hashRegex.findAll(trimmed).lastOrNull()
        if (hashMatch != null) {
            return hashMatch.groupValues[1]
        }

        // Otherwise check if the user pasted a raw Base64URL payload directly
        val tokenRegex = Regex("^[A-Za-z0-9_-]{8,}$")
        val singleToken = trimmed.replace("\\s+".toRegex(), "")
        if (tokenRegex.matches(singleToken)) {
            return singleToken
        }
        return null
    }

    /**
     * Decodes a raw link or Base64URL payload into a [SecretPayload].
     */
    fun decodeLink(rawInput: String): DecodeLinkResult {
        val encoded = extractEncodedPayload(rawInput) ?: return DecodeLinkResult.Invalid
        return try {
            val bytes = base64UrlDecode(encoded) ?: return DecodeLinkResult.Invalid
            val json = String(bytes, StandardCharsets.UTF_8)
            val payload = parsePayloadJson(json) ?: return DecodeLinkResult.Invalid
            DecodeLinkResult.Success(payload)
        } catch (_: Exception) {
            DecodeLinkResult.Invalid
        }
    }

    /**
     * Attempts to unlock a password-protected [SecretPayload].
     */
    fun unlock(payload: SecretPayload, password: String): UnlockResult {
        if (!payload.isPasswordProtected) {
            return UnlockResult.Unlocked(payload.message)
        }
        if (password.isEmpty()) {
            return UnlockResult.WrongPassword
        }
        val check = xorCipher(payload.validator, password)
        return if (check == VALID_SENTINEL) {
            UnlockResult.Unlocked(xorCipher(payload.message, password))
        } else {
            UnlockResult.WrongPassword
        }
    }

    // --- Pure Kotlin RFC 4648 Base64URL (works identically on Android minSdk 24+ and JVM tests) ---

    internal fun base64UrlEncode(input: ByteArray): String {
        val out = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val hasB2 = i + 2 < input.size
            val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(BASE64_URL_ALPHABET[(triple ushr 18) and 0x3F])
            out.append(BASE64_URL_ALPHABET[(triple ushr 12) and 0x3F])
            if (hasB1) out.append(BASE64_URL_ALPHABET[(triple ushr 6) and 0x3F])
            if (hasB2) out.append(BASE64_URL_ALPHABET[triple and 0x3F])
            i += 3
        }
        return out.toString()
    }

    internal fun base64UrlDecode(input: String): ByteArray? {
        val clean = input.trim().trimEnd('=')
        if (clean.isEmpty() || clean.length % 4 == 1) return null

        val out = ByteArray((clean.length * 3) / 4)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = decodeBase64Char(clean[i])
            val c1 = decodeBase64Char(clean[i + 1])
            if (c0 < 0 || c1 < 0) return null

            val hasC2 = i + 2 < clean.length
            val hasC3 = i + 3 < clean.length
            val c2 = if (hasC2) decodeBase64Char(clean[i + 2]) else 0
            val c3 = if (hasC3) decodeBase64Char(clean[i + 3]) else 0
            if (c2 < 0 || c3 < 0) return null

            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
            if (hasC2 && outIdx < out.size) {
                out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
            }
            if (hasC3 && outIdx < out.size) {
                out[outIdx++] = (triple and 0xFF).toByte()
            }
            i += 4
        }
        return out
    }

    private fun decodeBase64Char(ch: Char): Int = when (ch) {
        in 'A'..'Z' -> ch - 'A'
        in 'a'..'z' -> ch - 'a' + 26
        in '0'..'9' -> ch - '0' + 52
        '-', '+' -> 62
        '_', '/' -> 63
        else -> -1
    }

    // --- Minimal strict JSON serializer & parser for {"m":string,"p":bool,"v":string} ---

    private fun serializePayloadJson(payload: SecretPayload): String {
        val sb = StringBuilder()
        sb.append("{\"m\":")
        appendJsonString(sb, payload.message)
        sb.append(",\"p\":")
        sb.append(if (payload.isPasswordProtected) "true" else "false")
        sb.append(",\"v\":")
        appendJsonString(sb, payload.validator)
        sb.append('}')
        return sb.toString()
    }

    private fun appendJsonString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u")
                        sb.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private fun parsePayloadJson(json: String): SecretPayload? {
        val parser = SimpleJsonObjectParser(json)
        val map = parser.parseObject() ?: return null
        val m = map["m"] as? String ?: return null
        val p = (map["p"] as? Boolean) ?: false
        val v = (map["v"] as? String) ?: ""
        return SecretPayload(message = m, isPasswordProtected = p, validator = v)
    }

    private class SimpleJsonObjectParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?>? {
            skipWhitespace()
            if (pos >= src.length || src[pos] != '{') return null
            pos++
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString() ?: return null
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') return null
                pos++
                skipWhitespace()
                val value = parseValue() ?: return null
                map[key] = value
                skipWhitespace()
                if (pos >= src.length) return null
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> return null
                }
            }
            return null
        }

        private fun parseValue(): Any? {
            if (pos >= src.length) return null
            return when (src[pos]) {
                '"' -> parseString()
                't' -> if (src.startsWith("true", pos)) { pos += 4; true } else null
                'f' -> if (src.startsWith("false", pos)) { pos += 5; false } else null
                'n' -> if (src.startsWith("null", pos)) { pos += 4; "" } else null
                else -> null
            }
        }

        private fun parseString(): String? {
            if (pos >= src.length || src[pos] != '"') return null
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) return null
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) return null
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16) ?: return null
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> return null
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return null
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }

    const val DEFAULT_APP_BASE_URL = "secretnote://open"
}
