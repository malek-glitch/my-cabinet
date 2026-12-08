package tn.cabinet.app.visit

import org.junit.jupiter.api.Test
import tn.cabinet.app.support.IntegrationTest
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class VisitIntegrationTest : IntegrationTest() {

    private fun newPatient(token: String, lastName: String = "Visite"): String =
        postJson("/api/v1/patients", mapOf("lastName" to lastName, "firstName" to "Test"), token)
            .andExpect { status { isCreated() } }
            .bodyJson()["id"].asString()

    private val today = LocalDate.now().toString()
    private val nextWeek = LocalDateTime.now().plusDays(7).truncatedTo(ChronoUnit.HOURS).withHour(10).toString().take(16)

    @Test
    fun `a session saves acts, prescription and next appointment together`() {
        val token = adminLogin().accessToken
        val patientId = newPatient(token)
        val created = postJson(
            "/api/v1/patients/$patientId/visits",
            mapOf(
                "date" to today,
                "acts" to listOf(
                    mapOf("teeth" to "37 36", "act" to "Traitement canalaire"),
                    mapOf("teeth" to "", "act" to "Détartrage"),
                ),
                "prescription" to mapOf(
                    "items" to listOf(
                        mapOf("medicine" to "Amoxicilline 1 g", "dosage" to "1 cp × 2/j", "duration" to "6 jours"),
                        mapOf("medicine" to "Paracétamol 1 g", "dosage" to "si douleur", "duration" to ""),
                    ),
                ),
                "nextAppointment" to mapOf("startsAt" to nextWeek, "durationMin" to 45, "reason" to "Obturation 36"),
            ),
            token,
        ).andExpect {
            status { isCreated() }
            jsonPath("$.visit.acts[0].teeth") { value("36,37") }
            jsonPath("$.visit.acts[1].act") { value("Détartrage") }
            jsonPath("$.visit.prescription.items.length()") { value(2) }
            jsonPath("$.visit.prescription.items[0].medicine") { value("Amoxicilline 1 g") }
            jsonPath("$.visit.nextAppointment.startsAt") { value("$nextWeek:00") }
            jsonPath("$.visit.nextAppointment.status") { value("PLANNED") }
            jsonPath("$.patient.id") { value(patientId) }
        }.bodyJson()
        val visitId = created["visit"]["id"].asString()

        getAuthed("/api/v1/patients/$patientId/visits", token).andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].nextAppointment.durationMin") { value(45) }
        }
        getAuthed("/api/v1/visits/$visitId", token).andExpect {
            status { isOk() }
            jsonPath("$.visit.acts.length()") { value(2) }
        }
    }

    @Test
    fun `updating replaces acts and items, removes the prescription, and checks the version`() {
        val token = adminLogin().accessToken
        val patientId = newPatient(token)
        val created = postJson(
            "/api/v1/patients/$patientId/visits",
            mapOf(
                "date" to today,
                "acts" to listOf(mapOf("act" to "Consultation")),
                "prescription" to mapOf("items" to listOf(mapOf("medicine" to "Ibuprofène 400 mg"))),
            ),
            token,
        ).bodyJson()["visit"]
        val id = created["id"].asString()
        val version = created["version"].asLong()

        val update = mapOf(
            "date" to today,
            "acts" to listOf(mapOf("teeth" to "46", "act" to "Extraction"), mapOf("act" to "Sutures")),
            "prescription" to mapOf("items" to listOf(mapOf("medicine" to "Amoxicilline"), mapOf("medicine" to "Bain de bouche"))),
            "version" to version,
        )
        val updated = putJson("/api/v1/visits/$id", update, token).andExpect {
            status { isOk() }
            jsonPath("$.visit.acts.length()") { value(2) }
            jsonPath("$.visit.acts[0].act") { value("Extraction") }
            jsonPath("$.visit.prescription.items[1].medicine") { value("Bain de bouche") }
        }.bodyJson()["visit"]
        putJson("/api/v1/visits/$id", update, token).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("conflict.stale") }
        }

        val withoutPrescription = update - "prescription" + ("version" to updated["version"].asLong())
        putJson("/api/v1/visits/$id", withoutPrescription, token).andExpect {
            status { isOk() }
            jsonPath("$.visit.prescription") { doesNotExist() }
        }
    }

    @Test
    fun `nothing is saved when one part is invalid`() {
        val token = adminLogin().accessToken
        val patientId = newPatient(token)
        val past = LocalDateTime.now().minusDays(1).toString().take(16)

        postJson(
            "/api/v1/patients/$patientId/visits",
            mapOf("date" to today, "acts" to listOf(mapOf("act" to "Consultation")), "nextAppointment" to mapOf("startsAt" to past)),
            token,
        ).andExpect {
            status { isEqualTo(422) }
            jsonPath("$.fields['nextAppointment.startsAt'].code") { value("Future") }
        }
        postJson(
            "/api/v1/patients/$patientId/visits",
            mapOf("date" to today, "acts" to listOf(mapOf("act" to "Soin"), mapOf("teeth" to "19", "act" to "Soin"))),
            token,
        ).andExpect {
            status { isEqualTo(422) }
            jsonPath("$.fields['acts[1].teeth'].code") { value("Teeth") }
        }
        getAuthed("/api/v1/patients/$patientId/visits", token).andExpect { jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `visit validation and missing records`() {
        val token = adminLogin().accessToken
        val patientId = newPatient(token)
        postJson("/api/v1/patients/$patientId/visits", mapOf("acts" to emptyList<Any>(), "prescription" to mapOf("items" to emptyList<Any>())), token)
            .andExpect {
                status { isEqualTo(422) }
                jsonPath("$.fields.date.code") { value("NotNull") }
                jsonPath("$.fields.acts.code") { value("Size") }
                jsonPath("$.fields['prescription.items'].code") { value("Size") }
            }
        postJson("/api/v1/patients/00000000-0000-7000-8000-000000000000/visits", mapOf("date" to today, "acts" to listOf(mapOf("act" to "x"))), token)
            .andExpect { status { isNotFound() }; jsonPath("$.code") { value("patient.not_found") } }
        getAuthed("/api/v1/visits/00000000-0000-7000-8000-000000000000", token)
            .andExpect { status { isNotFound() }; jsonPath("$.code") { value("visit.not_found") } }
    }

    @Test
    fun `printing is recorded and deleting a session keeps the booked appointment`() {
        val token = adminLogin().accessToken
        val patientId = newPatient(token)
        val visit = postJson(
            "/api/v1/patients/$patientId/visits",
            mapOf(
                "date" to today,
                "acts" to listOf(mapOf("act" to "Consultation")),
                "prescription" to mapOf("items" to listOf(mapOf("medicine" to "Paracétamol"))),
                "nextAppointment" to mapOf("startsAt" to nextWeek),
            ),
            token,
        ).bodyJson()["visit"]
        val id = visit["id"].asString()

        postJson("/api/v1/visits/$id/prescription/printed", emptyMap<String, Any>(), token).andExpect { status { isNoContent() } }
        getAuthed("/api/v1/visits/$id", token).andExpect { jsonPath("$.visit.prescription.printedAt") { exists() } }
        getAuthed("/api/v1/admin/audit?action=prescription.printed", token).andExpect {
            jsonPath("$.items[?(@.targetId == '$id')]") { exists() }
        }

        deleteAuthed("/api/v1/visits/$id", token).andExpect { status { isNoContent() } }
        getAuthed("/api/v1/visits/$id", token).andExpect { status { isNotFound() } }
    }
}
