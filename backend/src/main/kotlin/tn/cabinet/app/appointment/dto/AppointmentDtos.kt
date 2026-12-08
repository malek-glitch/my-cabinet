package tn.cabinet.app.appointment.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import tn.cabinet.app.appointment.model.Appointment
import tn.cabinet.app.appointment.model.AppointmentStatus
import tn.cabinet.app.patient.dto.PatientSummary
import java.time.LocalDateTime
import java.util.UUID

data class AppointmentResponse(
    val id: UUID,
    val patientId: UUID,
    /** Wall-clock time in the cabinet, 'YYYY-MM-DDTHH:MM' (no time zone). */
    val startsAt: LocalDateTime,
    val durationMin: Int,
    val reason: String,
    val status: AppointmentStatus,
    val sourceVisitId: UUID?,
    val visitId: UUID?,
    val version: Long,
) {
    companion object {
        fun of(appointment: Appointment) = AppointmentResponse(
            id = appointment.id,
            patientId = appointment.patient.id,
            startsAt = appointment.startsAt,
            durationMin = appointment.durationMin,
            reason = appointment.reason,
            status = appointment.status,
            sourceVisitId = appointment.sourceVisitId,
            visitId = appointment.visitId,
            version = appointment.version ?: 0,
        )
    }
}

/** The appointment part of a visit or agenda form. */
data class AppointmentSlot(
    @field:NotNull
    val startsAt: LocalDateTime? = null,
    @field:Min(5) @field:Max(480)
    val durationMin: Int = 30,
    @field:Size(max = 200)
    val reason: String = "",
)

/** One line of the agenda: the appointment and who's coming. */
data class AgendaEntry(
    val appointment: AppointmentResponse,
    val patient: PatientSummary,
)

data class CreateAppointmentRequest(
    @field:NotNull
    val patientId: UUID? = null,
    @field:NotNull
    val startsAt: LocalDateTime? = null,
    @field:Min(5) @field:Max(480)
    val durationMin: Int = 30,
    @field:Size(max = 200)
    val reason: String = "",
)

data class UpdateAppointmentRequest(
    @field:NotNull
    val startsAt: LocalDateTime? = null,
    @field:Min(5) @field:Max(480)
    val durationMin: Int = 30,
    @field:Size(max = 200)
    val reason: String = "",
    @field:NotNull
    val version: Long? = null,
)

data class AppointmentStatusRequest(
    @field:NotNull
    val status: AppointmentStatus? = null,
)
