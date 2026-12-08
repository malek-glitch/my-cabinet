package tn.cabinet.app.appointment.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.appointment.dto.AgendaEntry
import tn.cabinet.app.appointment.dto.AppointmentResponse
import tn.cabinet.app.appointment.dto.CreateAppointmentRequest
import tn.cabinet.app.appointment.dto.UpdateAppointmentRequest
import tn.cabinet.app.appointment.model.Appointment
import tn.cabinet.app.appointment.model.AppointmentStatus
import tn.cabinet.app.appointment.repository.AppointmentRepository
import tn.cabinet.app.patient.service.PatientService
import tn.cabinet.app.shared.error.BadRequestException
import tn.cabinet.app.shared.error.ConflictException
import tn.cabinet.app.shared.error.NotFoundException
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Service
class AppointmentService(
    private val appointments: AppointmentRepository,
    private val patients: PatientService,
    private val clock: Clock,
) {
    /** Every appointment from [from] to [to] inclusive (local days), in time order. At most 62 days. */
    @Transactional(readOnly = true)
    fun agenda(from: LocalDate, to: LocalDate): List<AgendaEntry> {
        if (to.isBefore(from)) throw BadRequestException("agenda.invalid_range", "'to' is before 'from'")
        if (from.plusDays(62).isBefore(to)) throw BadRequestException("agenda.invalid_range", "The range is limited to 62 days")
        return appointments.findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAtAsc(from.atStartOfDay(), to.plusDays(1).atStartOfDay())
            .map(::toEntry)
    }

    /** The patient's planned appointments from now on. */
    @Transactional(readOnly = true)
    fun upcoming(patientId: UUID): List<AppointmentResponse> {
        patients.load(patientId)
        return appointments.findByPatientIdAndStatusAndStartsAtGreaterThanEqualOrderByStartsAtAsc(
            patientId,
            AppointmentStatus.PLANNED,
            LocalDateTime.now(clock).toLocalDate().atStartOfDay(),
        ).map(AppointmentResponse::of)
    }

    @Transactional
    fun create(request: CreateAppointmentRequest): AgendaEntry {
        val patient = patients.load(request.patientId!!)
        val appointment = Appointment(
            patient = patient,
            startsAt = request.startsAt!!,
            durationMin = request.durationMin,
            reason = request.reason.trim(),
        )
        return toEntry(appointments.saveAndFlush(appointment))
    }

    @Transactional
    fun update(id: UUID, request: UpdateAppointmentRequest): AgendaEntry {
        val appointment = load(id)
        if (request.version != appointment.version) {
            throw ConflictException("conflict.stale", "This appointment was changed elsewhere. Reload and try again.")
        }
        appointment.startsAt = request.startsAt!!
        appointment.durationMin = request.durationMin
        appointment.reason = request.reason.trim()
        return toEntry(appointments.saveAndFlush(appointment))
    }

    /** Missed, cancelled, or back to planned. DONE is set by recording the session (VisitService). */
    @Transactional
    fun setStatus(id: UUID, status: AppointmentStatus): AgendaEntry {
        val appointment = load(id)
        if (status == AppointmentStatus.DONE && appointment.visitId == null) {
            throw BadRequestException("appointment.done_needs_visit", "Record the session to mark an appointment done")
        }
        if (appointment.status == AppointmentStatus.DONE && status != AppointmentStatus.DONE) {
            throw ConflictException("appointment.already_done", "A session was recorded for this appointment")
        }
        appointment.status = status
        return toEntry(appointments.saveAndFlush(appointment))
    }

    @Transactional
    fun delete(id: UUID) = appointments.delete(load(id))

    private fun load(id: UUID): Appointment =
        appointments.findById(id).orElseThrow { NotFoundException("appointment.not_found", "Appointment not found") }

    private fun toEntry(appointment: Appointment) =
        AgendaEntry(AppointmentResponse.of(appointment), PatientService.toSummary(appointment.patient))
}
