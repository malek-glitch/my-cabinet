package tn.cabinet.app.auth

import org.junit.jupiter.api.Test
import tn.cabinet.app.auth.dto.TokenResponse
import tn.cabinet.app.support.IntegrationTest
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AuthFlowIntegrationTest : IntegrationTest() {

    private fun refresh(refreshToken: String) = postJson("/api/v1/auth/refresh", mapOf("refreshToken" to refreshToken))

    @Test
    fun `refresh rotates the token and a replayed token revokes the session`() {
        val first = signUp()
        val second = refresh(first.refreshToken).andExpect { status { isOk() } }.bodyAs(TokenResponse::class.java)
        assertNotEquals(first.refreshToken, second.refreshToken)

        refresh(first.refreshToken).andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("auth.refresh_reused") }
        }
        refresh(second.refreshToken).andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("auth.refresh_invalid") }
        }
    }

    @Test
    fun `logout revokes the session`() {
        val session = signUp()
        postJson("/api/v1/auth/logout", mapOf("refreshToken" to session.refreshToken)).andExpect { status { isNoContent() } }
        refresh(session.refreshToken).andExpect { status { isUnauthorized() } }
        // idempotent
        postJson("/api/v1/auth/logout", mapOf("refreshToken" to session.refreshToken)).andExpect { status { isNoContent() } }
    }

    @Test
    fun `a wrong password and an unknown email get the same answer`() {
        val email = uniqueEmail()
        signUp(email)
        for (credentials in listOf(email to "wrong-password", uniqueEmail("nobody") to PASSWORD)) {
            postJson("/api/v1/auth/login", mapOf("email" to credentials.first, "password" to credentials.second))
                .andExpect {
                    status { isUnauthorized() }
                    jsonPath("$.code") { value("auth.invalid_credentials") }
                }
        }
    }

    @Test
    fun `changing the password keeps this device signed in and signs out the others`() {
        val email = uniqueEmail()
        val deviceA = signUp(email)
        val deviceB = login(email)
        putJson("/api/v1/me/password", mapOf("currentPassword" to PASSWORD, "newPassword" to "another-strong-pass"), deviceA.accessToken)
            .andExpect { status { isNoContent() } }

        getAuthed("/api/v1/me", deviceA.accessToken).andExpect { status { isUnauthorized() } }
        val refreshedA = refresh(deviceA.refreshToken).andExpect { status { isOk() } }.bodyAs(TokenResponse::class.java)
        getAuthed("/api/v1/me", refreshedA.accessToken).andExpect { status { isOk() } }
        refresh(deviceB.refreshToken).andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `a wrong current password is reported on its field`() {
        val session = signUp()
        putJson("/api/v1/me/password", mapOf("currentPassword" to "nope", "newPassword" to "another-strong-pass"), session.accessToken)
            .andExpect {
                status { isEqualTo(422) }
                jsonPath("$.fields.currentPassword.code") { value("Incorrect") }
            }
    }

    @Test
    fun `sessions can be listed and revoked`() {
        val email = uniqueEmail()
        val deviceA = signUp(email)
        val deviceB = login(email)
        getAuthed("/api/v1/me/sessions", deviceA.accessToken).andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[?(@.current == true)]") { exists() }
        }
        deleteAuthed("/api/v1/me/sessions", deviceA.accessToken).andExpect { status { isNoContent() } }
        refresh(deviceB.refreshToken).andExpect { status { isUnauthorized() } }
        refresh(deviceA.refreshToken).andExpect { status { isOk() } }
    }

    @Test
    fun `the bootstrapped account can sign in and there is no sign-up`() {
        val admin = adminLogin()
        assertEquals("ADMIN", admin.user.role.name)
        postJson("/api/v1/auth/register", mapOf("email" to uniqueEmail(), "password" to PASSWORD))
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `failed logins are audited`() {
        val email = uniqueEmail()
        signUp(email)
        postJson("/api/v1/auth/login", mapOf("email" to email, "password" to "wrong-password")).andExpect { status { isUnauthorized() } }
        getAuthed("/api/v1/admin/audit?action=user.login_failed", adminLogin().accessToken).andExpect {
            status { isOk() }
            jsonPath("$.items[?(@.targetLabel == '$email')]") { exists() }
        }
    }
}
