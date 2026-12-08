package tn.cabinet.app.auth.service

import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.time.Instant
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Time-based one-time passwords (RFC 6238): 6 digits, 30-second steps, HMAC-SHA1, the defaults
 * every authenticator app (Google Authenticator, Aegis, 1Password…) understands.
 */
object Totp {
    private const val STEP_SECONDS = 30L
    private const val DIGITS = 6
    private val random = SecureRandom()
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** 160 random bits, base32 (32 characters). */
    fun newSecret(): String {
        val bytes = ByteArray(20).also(random::nextBytes)
        return base32(bytes)
    }

    fun step(at: Instant): Long = at.epochSecond / STEP_SECONDS

    fun code(secret: String, step: Long): String {
        val mac = Mac.getInstance("HmacSHA1").apply { init(SecretKeySpec(decodeBase32(secret), "HmacSHA1")) }
        val hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array())
        val offset = hash.last().toInt() and 0x0f
        val binary = ((hash[offset].toInt() and 0x7f) shl 24) or
            ((hash[offset + 1].toInt() and 0xff) shl 16) or
            ((hash[offset + 2].toInt() and 0xff) shl 8) or
            (hash[offset + 3].toInt() and 0xff)
        return (binary % 1_000_000).toString().padStart(DIGITS, '0')
    }

    /**
     * The step [code] matches, allowing one step of clock drift either way, or null. Callers
     * refuse a step at or before the last one used, so a code works only once.
     */
    fun matchingStep(secret: String, code: String, at: Instant): Long? {
        val cleaned = code.filter(Char::isDigit)
        if (cleaned.length != DIGITS) return null
        val now = step(at)
        return (now - 1..now + 1).firstOrNull { constantTimeEquals(code(secret, it), cleaned) }
    }

    fun otpauthUri(secret: String, account: String, issuer: String): String {
        val label = URLEncoder.encode("$issuer:$account", StandardCharsets.UTF_8).replace("+", "%20")
        val issuerParam = URLEncoder.encode(issuer, StandardCharsets.UTF_8).replace("+", "%20")
        return "otpauth://totp/$label?secret=$secret&issuer=$issuerParam&digits=$DIGITS&period=$STEP_SECONDS"
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        java.security.MessageDigest.isEqual(a.toByteArray(), b.toByteArray())

    fun base32(bytes: ByteArray): String {
        val out = StringBuilder()
        var buffer = 0
        var bits = 0
        for (byte in bytes) {
            buffer = (buffer shl 8) or (byte.toInt() and 0xff)
            bits += 8
            while (bits >= 5) {
                out.append(ALPHABET[(buffer shr (bits - 5)) and 31])
                bits -= 5
            }
        }
        if (bits > 0) out.append(ALPHABET[(buffer shl (5 - bits)) and 31])
        return out.toString()
    }

    fun decodeBase32(value: String): ByteArray {
        val cleaned = value.uppercase().filter { it != '=' && !it.isWhitespace() }
        val out = java.io.ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (char in cleaned) {
            val index = ALPHABET.indexOf(char)
            require(index >= 0) { "Not base32" }
            buffer = (buffer shl 5) or index
            bits += 5
            if (bits >= 8) {
                out.write((buffer shr (bits - 8)) and 0xff)
                bits -= 8
            }
        }
        return out.toByteArray()
    }
}
