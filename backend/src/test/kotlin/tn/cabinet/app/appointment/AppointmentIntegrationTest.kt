package tn.cabinet.app.appointment

import org.junit.jupiter.api.Test
import tn.cabinet.app.support.IntegrationTest
import java.time.LocalDate

class AppointmentIntegrationTest : IntegrationTest() {

    /** A far-future day of its own, so tests sharing the database don't see each other's appointments. */
    private val day = LocalDate.of(2090, 1, 1).plusDays((0L..20000L).random())

    private fun newPatient(token: String) =
        postJson("/api/v1/patients", mapOf("lastName" to "Agenda", "firstName" to "Test", "phone" to "98 111 222"), token)
            .bodyJson()["id"].asString()

    @Test
    fun `book, list by day, reschedule, mark missed and delete`() {
        val token = adminLogin().accessToken
        val patientId = newPatient(token)
        val created = postJson(
            "/api/v1/appointments",
            mapOf("patientId" to patientId, "startsAt" to "${day}T10:30", "durationMin" to 45, "reason" to "Contrôle"),
            token,
        ).andExpect {
            status { isCreated() }
            jsonPath("$.appointment.status") { value("PLANNED") }
            jsonPath("$.patient.phone") { value("98 111 222") }
        }.bodyJson()["appointment"]
        val id = created["id"].asString()
        postJson("/api/v1/appointments", mapOf("patientId" to patientId, "startsAt" to "${day}T08:00"), token)
            .andExpect { status { isCreated() } }

        getAuthed("/api/v1/appointments?from=$day&to=$day", token).andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].appointment.startsAt") { value("${day}T08:00:00") }
            jsonPath("$[1].appointment.reason") { value("Contrôle") }
        }
        getAuthed("/api/v1/appointments?from=${day.plusDays(1)}&to=${day.plusDays(1)}", token)
            .andExpect { jsonPath("$.length()") { value(0) } }

        putJson(
            "/api/v1/appointments/$id",
            mapOf("startsAt" to "${day.plusDays(1)}T09:00", "durationMin" to 30, "reason" to "Contrôle", "version" to created["version"].asLong()),
            token,
        ).andExpect { status { isOk() } }
        getAuthed("/api/v1/appointments?from=${day.plusDays(1)}&to=${day.plusDays(1)}", token)
            .andExpect { jsonPath("$.length()") { value(1) } }

        putJson("/api/v1/appointments/$id/status", mapOf("status" to "MISSED"), token)
            .andExpect { status { isOk() }; jsonPath("$.appointment.status") { value("MISSED") } }
        putJson("/api/v1/appointments/$id/status", mapOf("status" to "DONE"), token)
            .andExpect { status { isBadRequest() }; jsonPath("$.code") { value("appointment.done_needs_visit") } }

        deleteAuthed("/api/v1/appointments/$id", token).andExpect { status { isNoContent() } }
        deleteAuthed("/api/v1/appointments/$id", token).andExpect { status { isNotFound() } }
    }

    @Test
    fun `recording the session marks the appointment done and lists upcoming ones`() {
        val token = adminLogin().accessToken
        val patientId = newPatient(token)
        val id = postJson("/api/v1/appointments", mapOf("patientId" to patientId, "startsAt" to "${day}T14:00"), token)
            .bodyJson()["appointment"]["id"].asString()

        getAuthed("/api/v1/patients/$patientId/appointments", token).andExpect {
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].id") { value(id) }
        }

        val visitId = postJson(
            "/api/v1/patients/$patientId/visits",
            mapOf("date" to LocalDate.now().toString(), "acts" to listOf(mapOf("act" to "Contrôle")), "appointmentId" to id),
            token,
        ).andExpect { status { isCreated() } }.bodyJson()["visit"]["id"].asString()

        getAuthed("/api/v1/appointments?from=$day&to=$day", token).andExpect {
            jsonPath("$[0].appointment.status") { value("DONE") }
            jsonPath("$[0].appointment.visitId") { value(visitId) }
        }
        getAuthed("/api/v1/patients/$patientId/appointments", token).andExpect { jsonPath("$.length()") { value(0) } }
        putJson("/api/v1/appointments/$id/status", mapOf("status" to "CANCELLED"), token)
            .andExpect { status { isConflict() }; jsonPath("$.code") { value("appointment.already_done") } }

        // An appointment of another patient can't be claimed by this session.
        val other = newPatient(token)
        val foreign = postJson("/api/v1/appointments", mapOf("patientId" to other, "startsAt" to "${day}T15:00"), token)
            .bodyJson()["appointment"]["id"].asString()
        postJson(
            "/api/v1/patients/$patientId/visits",
            mapOf("date" to LocalDate.now().toString(), "acts" to listOf(mapOf("act" to "Contrôle")), "appointmentId" to foreign),
            token,
        ).andExpect { status { isEqualTo(422) }; jsonPath("$.fields.appointmentId.code") { value("Invalid") } }
    }

    @Test
    fun `agenda ranges are validated`() {
        val token = adminLogin().accessToken
        getAuthed("/api/v1/appointments?from=$day&to=${day.minusDays(1)}", token)
            .andExpect { status { isBadRequest() }; jsonPath("$.code") { value("agenda.invalid_range") } }
        getAuthed("/api/v1/appointments?from=$day&to=${day.plusDays(90)}", token)
            .andExpect { status { isBadRequest() } }
        postJson("/api/v1/appointments", mapOf("startsAt" to "${day}T10:00", "durationMin" to 2), token).andExpect {
            status { isEqualTo(422) }
            jsonPath("$.fields.patientId.code") { value("NotNull") }
            jsonPath("$.fields.durationMin.code") { value("Min") }
        }
    }
}
