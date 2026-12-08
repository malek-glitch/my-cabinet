package tn.cabinet.app.visit.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import tn.cabinet.app.appointment.dto.AppointmentResponse
import tn.cabinet.app.appointment.dto.AppointmentSlot
import tn.cabinet.app.patient.dto.PatientSummary
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ActLine(
    /** FDI numbers, any separator ("36 37", "36,37"); empty when the act isn't about specific teeth. */
    @field:Size(max = 60)
    val teeth: String = "",
    @field:NotBlank @field:Size(max = 300)
    val act: String = "",
)

data class PrescriptionLine(
    @field:NotBlank @field:Size(max = 200)
    val medicine: String = "",
    @field:Size(max = 200)
    val dosage: String = "",
    @field:Size(max = 100)
    val duration: String = "",
)

data class PrescriptionRequest(
    @field:Valid @field:Size(min = 1, max = 15)
    val items: List<PrescriptionLine> = emptyList(),
)

/**
 * Everything a session records, saved in one transaction: the acts, the prescription (null =
 * none; on update, null removes it) and the next appointment to book (on create, or on an
 * update of a visit that hasn't booked one yet).
 */
data class VisitRequest(
    @field:NotNull
    val date: LocalDate? = null,
    @field:Valid @field:Size(min = 1, max = 30)
    val acts: List<ActLine> = emptyList(),
    @field:Size(max = 2000)
    val notes: String = "",
    @field:Valid
    val prescription: PrescriptionRequest? = null,
    @field:Valid
    val nextAppointment: AppointmentSlot? = null,
    /** On create: the agenda appointment this session fulfils (marked done and linked). */
    val appointmentId: UUID? = null,
    /** Required on update. */
    val version: Long? = null,
)

data class ActResponse(val teeth: String, val act: String)

data class PrescriptionItemResponse(val medicine: String, val dosage: String, val duration: String)

data class PrescriptionResponse(
    val id: UUID,
    val items: List<PrescriptionItemResponse>,
    val printedAt: Instant?,
)

data class VisitResponse(
    val id: UUID,
    val patientId: UUID,
    val date: LocalDate,
    val notes: String,
    val acts: List<ActResponse>,
    val prescription: PrescriptionResponse?,
    /** The appointment this visit booked as the next session, if any. */
    val nextAppointment: AppointmentResponse?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long,
)

/** One visit with its patient: the editor and the print view need both. */
data class VisitDetail(
    val visit: VisitResponse,
    val patient: PatientSummary,
)
