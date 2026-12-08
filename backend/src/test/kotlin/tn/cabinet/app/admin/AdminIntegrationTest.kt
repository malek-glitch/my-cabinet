package tn.cabinet.app.admin

import org.hamcrest.Matchers.greaterThanOrEqualTo
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import tn.cabinet.app.support.IntegrationTest
import tn.cabinet.app.user.model.Role

class AdminIntegrationTest : IntegrationTest() {

    @Test
    fun `settings are changed at runtime, validated and audited`() {
        val admin = adminLogin()
        try {
            putJson("/api/v1/admin/settings/print.showAge", mapOf("value" to "false"), admin.accessToken).andExpect {
                status { isOk() }
                jsonPath("$.value") { value("false") }
            }
            mvc.get("/api/v1/public/config").andExpect { jsonPath("$.settings['print.showAge']") { value(false) } }
        } finally {
            putJson("/api/v1/admin/settings/print.showAge", mapOf("value" to "true"), admin.accessToken)
        }
        putJson("/api/v1/admin/settings/print.showAge", mapOf("value" to "maybe"), admin.accessToken)
            .andExpect { status { isEqualTo(422) }; jsonPath("$.fields.value.code") { value("Boolean") } }
        putJson("/api/v1/admin/settings/security.idleLockMinutes", mapOf("value" to "soon"), admin.accessToken)
            .andExpect { status { isEqualTo(422) }; jsonPath("$.fields.value.code") { value("Integer") } }
        putJson("/api/v1/admin/settings/print.fontSize", mapOf("value" to "40"), admin.accessToken)
            .andExpect { status { isEqualTo(422) }; jsonPath("$.fields.value.code") { value("Range") } }
        putJson("/api/v1/admin/settings/print.paper", mapOf("value" to "Letter"), admin.accessToken)
            .andExpect { status { isEqualTo(422) }; jsonPath("$.fields.value.code") { value("Choice") } }
        putJson("/api/v1/admin/settings/no.such.key", mapOf("value" to "x"), admin.accessToken)
            .andExpect { status { isNotFound() }; jsonPath("$.code") { value("settings.unknown_key") } }

        getAuthed("/api/v1/admin/audit?action=admin.setting_changed", admin.accessToken).andExpect {
            status { isOk() }
            jsonPath("$.items.length()") { value(greaterThanOrEqualTo(2)) }
        }
    }

    @Test
    fun `non-admin accounts cannot reach admin endpoints`() {
        val session = signUp(role = Role.USER)
        getAuthed("/api/v1/admin/settings", session.accessToken).andExpect {
            status { isForbidden() }
            jsonPath("$.code") { value("auth.forbidden") }
        }
    }
}
