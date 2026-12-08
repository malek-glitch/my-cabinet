package tn.cabinet.app.auth

import org.junit.jupiter.api.Test
import tn.cabinet.app.auth.service.Totp
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TotpTest {
    /** RFC 6238 appendix B, SHA-1 secret "12345678901234567890" (8-digit vectors, last 6 digits). */
    private val rfcSecret = Totp.base32("12345678901234567890".toByteArray())

    @Test
    fun `matches the RFC 6238 test vectors`() {
        assertEquals("287082", Totp.code(rfcSecret, Totp.step(Instant.ofEpochSecond(59))))
        assertEquals("081804", Totp.code(rfcSecret, Totp.step(Instant.ofEpochSecond(1111111109))))
        assertEquals("050471", Totp.code(rfcSecret, Totp.step(Instant.ofEpochSecond(1111111111))))
        assertEquals("005924", Totp.code(rfcSecret, Totp.step(Instant.ofEpochSecond(1234567890))))
    }

    @Test
    fun `accepts one step of drift and nothing more`() {
        val now = Instant.ofEpochSecond(1_800_000_000)
        val secret = Totp.newSecret()
        val step = Totp.step(now)
        assertEquals(step - 1, Totp.matchingStep(secret, Totp.code(secret, step - 1), now))
        assertEquals(step + 1, Totp.matchingStep(secret, Totp.code(secret, step + 1), now))
        assertNull(Totp.matchingStep(secret, Totp.code(secret, step - 2), now))
        assertNull(Totp.matchingStep(secret, "12345", now))
    }

    @Test
    fun `base32 round-trips`() {
        val bytes = ByteArray(20) { it.toByte() }
        assertEquals(bytes.toList(), Totp.decodeBase32(Totp.base32(bytes)).toList())
    }
}
