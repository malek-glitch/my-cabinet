package tn.cabinet.app.patient

import org.junit.jupiter.api.Test
import tn.cabinet.app.support.IntegrationTest
import java.util.UUID

class PatientIntegrationTest : IntegrationTest() {

    private fun patient(
        lastName: String,
        firstName: String = "Test",
        phone: String? = null,
        birthDate: String? = "1990-04-12",
        observations: String = "",
    ) = mapOf("lastName" to lastName, "firstName" to firstName, "phone" to phone, "birthDate" to birthDate, "observations" to observations)

    /** Unique per test run, since every test shares one database. */
    private fun unique(name: String) = "$name${UUID.randomUUID().toString().take(6)}"

    @Test
    fun `create, read, update with optimistic locking`() {
        val token = adminLogin().accessToken
        val created = postJson("/api/v1/patients", patient("Ben Salah", "Hélène", "+216 98 123 456", observations = "Allergie pénicilline"), token)
            .andExpect {
                status { isCreated() }
                jsonPath("$.lastName") { value("Ben Salah") }
                jsonPath("$.birthDate") { value("1990-04-12") }
            }
            .bodyJson()
        val id = created["id"].asString()
        val version = created["version"].asLong()

        getAuthed("/api/v1/patients/$id", token).andExpect {
            status { isOk() }
            jsonPath("$.observations") { value("Allergie pénicilline") }
        }

        val update = patient("Ben Salah", "Hélène", "+216 98 123 457") + ("version" to version)
        putJson("/api/v1/patients/$id", update, token).andExpect {
            status { isOk() }
            jsonPath("$.phone") { value("+216 98 123 457") }
            jsonPath("$.observations") { value("") }
        }
        putJson("/api/v1/patients/$id", update, token).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("conflict.stale") }
        }
        getAuthed("/api/v1/patients/${UUID.randomUUID()}", token).andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("patient.not_found") }
        }
    }

    @Test
    fun `search ignores accents and case, needs every word, and finds phone digits`() {
        val token = adminLogin().accessToken
        val family = unique("Trabelsi")
        postJson("/api/v1/patients", patient(family, "Hélène", "98 765 432"), token).andExpect { status { isCreated() } }
        postJson("/api/v1/patients", patient(family, "Mohamed"), token).andExpect { status { isCreated() } }

        getAuthed("/api/v1/patients?q=${family.uppercase()}", token).andExpect { jsonPath("$.totalItems") { value(2) } }
        getAuthed("/api/v1/patients?q=helene $family", token).andExpect {
            jsonPath("$.totalItems") { value(1) }
            jsonPath("$.items[0].firstName") { value("Hélène") }
        }
        getAuthed("/api/v1/patients?q=765432", token).andExpect {
            jsonPath("$.items[?(@.lastName == '$family')]") { exists() }
        }
        // LIKE wildcards are literal
        getAuthed("/api/v1/patients?q=%", token).andExpect { jsonPath("$.totalItems") { value(0) } }
    }

    @Test
    fun `archived patients leave the search but keep their file`() {
        val token = adminLogin().accessToken
        val name = unique("Archive")
        val id = postJson("/api/v1/patients", patient(name), token).bodyJson()["id"].asString()

        putJson("/api/v1/patients/$id/archived", mapOf("archived" to true), token).andExpect {
            status { isOk() }
            jsonPath("$.archived") { value(true) }
        }
        getAuthed("/api/v1/patients?q=$name", token).andExpect { jsonPath("$.totalItems") { value(0) } }
        getAuthed("/api/v1/patients?q=$name&archived=true", token).andExpect { jsonPath("$.totalItems") { value(1) } }
        getAuthed("/api/v1/patients/$id", token).andExpect { status { isOk() } }
        getAuthed("/api/v1/admin/audit?action=patient.", token).andExpect {
            jsonPath("$.items[?(@.targetId == '$id')]") { exists() }
        }

        putJson("/api/v1/patients/$id/archived", mapOf("archived" to false), token).andExpect { status { isOk() } }
        getAuthed("/api/v1/patients?q=$name", token).andExpect { jsonPath("$.totalItems") { value(1) } }
    }

    @Test
    fun `patient validation`() {
        val token = adminLogin().accessToken
        postJson("/api/v1/patients", patient(" ", "", phone = "call me", birthDate = "2999-01-01"), token).andExpect {
            status { isEqualTo(422) }
            jsonPath("$.fields.lastName.code") { value("NotBlank") }
            jsonPath("$.fields.firstName.code") { value("NotBlank") }
            jsonPath("$.fields.phone.code") { value("Pattern") }
            jsonPath("$.fields.birthDate.code") { value("Past") }
        }
        postJson("/api/v1/patients", patient("Sans", "Date", birthDate = null), token).andExpect { status { isCreated() } }
    }

    @Test
    fun `patients require a signed-in user`() {
        getAuthed("/api/v1/patients", null).andExpect { status { isUnauthorized() } }
    }
}
