package tn.cabinet.app.visit.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.appointment.dto.AppointmentResponse
import tn.cabinet.app.appointment.dto.AppointmentSlot
import tn.cabinet.app.appointment.model.Appointment
import tn.cabinet.app.appointment.model.AppointmentStatus
import tn.cabinet.app.appointment.repository.AppointmentRepository
import tn.cabinet.app.audit.AuditActions
import tn.cabinet.app.audit.AuditService
import tn.cabinet.app.audit.AuditSubject
import tn.cabinet.app.patient.service.PatientService
import tn.cabinet.app.shared.config.CabinetClock
import tn.cabinet.app.shared.error.BadRequestException
import tn.cabinet.app.shared.error.ConflictException
import tn.cabinet.app.shared.error.FieldValidationException
import tn.cabinet.app.shared.error.NotFoundException
import tn.cabinet.app.shared.security.CurrentUser
import tn.cabinet.app.shared.web.ClientContext
import tn.cabinet.app.visit.dto.ActResponse
import tn.cabinet.app.visit.dto.PrescriptionItemResponse
import tn.cabinet.app.visit.dto.PrescriptionResponse
import tn.cabinet.app.visit.dto.VisitDetail
import tn.cabinet.app.visit.dto.VisitRequest
import tn.cabinet.app.visit.dto.VisitResponse
import tn.cabinet.app.visit.model.Prescription
import tn.cabinet.app.visit.model.PrescriptionItem
import tn.cabinet.app.visit.model.Teeth
import tn.cabinet.app.visit.model.Visit
import tn.cabinet.app.visit.model.VisitAct
import tn.cabinet.app.visit.repository.VisitRepository
import java.time.Clock
import java.util.UUID

@Service
class VisitService(
    private val visits: VisitRepository,
    private val appointments: AppointmentRepository,
    private val patients: PatientService,
    private val listeners: List<VisitSavedListener>,
    private val audit: AuditService,
    private val clock: Clock,
    private val cabinetClock: CabinetClock,
) {
    /** Newest first, with acts, prescriptions and booked appointments. */
    @Transactional(readOnly = true)
    fun listForPatient(patientId: UUID): List<VisitResponse> {
        patients.load(patientId) // 404 for an unknown patient rather than an empty list
        val list = visits.findByPatientIdOrderByDateDescCreatedAtDesc(patientId)
        val booked = appointments.findBySourceVisitIdIn(list.map { it.id })
            .groupBy { it.sourceVisitId }
            .mapValues { (_, value) -> value.minBy { it.startsAt } }
        return list.map { toResponse(it, booked[it.id]) }
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): VisitDetail {
        val visit = load(id)
        return VisitDetail(toResponse(visit, appointments.findFirstBySourceVisitIdOrderByStartsAtAsc(id)), PatientService.toSummary(visit.patient))
    }

    @Transactional
    fun create(patientId: UUID, request: VisitRequest): VisitDetail {
        val patient = patients.load(patientId)
        val visit = Visit(patient = patient, date = request.date!!)
        apply(visit, request)
        visits.save(visit)

        request.appointmentId?.let { appointmentId ->
            val fulfilled = appointments.findById(appointmentId).orElse(null)
                ?.takeIf { it.patient.id == patientId }
                ?: throw FieldValidationException("appointmentId", "Invalid", "is not an appointment of this patient")
            fulfilled.status = AppointmentStatus.DONE
            fulfilled.visitId = visit.id
        }
        val next = request.nextAppointment?.let { book(visit, it) }
        // Shows the patient at the top of "recently updated".
        patient.updatedAt = clock.instant()
        listeners.forEach { it.visitSaved(visit) }
        visits.flush()
        return VisitDetail(toResponse(visit, next), PatientService.toSummary(patient))
    }

    @Transactional
    fun update(id: UUID, request: VisitRequest): VisitDetail {
        val visit = load(id)
        if (request.version == null) throw FieldValidationException("version", "NotNull", "must not be null")
        if (request.version != visit.version) {
            throw ConflictException("conflict.stale", "This session was changed elsewhere. Reload and try again.")
        }
        if (request.appointmentId != null) {
            throw BadRequestException("visit.appointment_on_update", "An appointment can only be linked when the session is created")
        }
        visit.date = request.date!!
        apply(visit, request)
        val existing = appointments.findFirstBySourceVisitIdOrderByStartsAtAsc(visit.id)
        val next = existing ?: request.nextAppointment?.let { book(visit, it) }
        listeners.forEach { it.visitSaved(visit) }
        visits.flush()
        return VisitDetail(toResponse(visit, next), PatientService.toSummary(visit.patient))
    }

    @Transactional
    fun delete(current: CurrentUser, id: UUID, ctx: ClientContext) {
        val visit = load(id)
        audit.record(
            AuditActions.VISIT_DELETED,
            actorId = current.id,
            ctx = ctx,
            subject = AuditSubject("visit", visit.id, "${PatientService.fullName(visit.patient)} ${visit.date}"),
        )
        visits.delete(visit)
    }

    /** Called by the print view: remembers when the prescription went to the printer. */
    @Transactional
    fun markPrinted(current: CurrentUser, id: UUID, ctx: ClientContext) {
        val visit = load(id)
        val prescription = visit.prescription ?: throw NotFoundException("prescription.not_found", "This session has no prescription")
        prescription.printedAt = clock.instant()
        audit.record(
            AuditActions.PRESCRIPTION_PRINTED,
            actorId = current.id,
            ctx = ctx,
            subject = AuditSubject("visit", visit.id, PatientService.fullName(visit.patient)),
        )
    }

    private fun load(id: UUID): Visit = visits.findById(id).orElseThrow { NotFoundException("visit.not_found", "Session not found") }

    private fun apply(visit: Visit, request: VisitRequest) {
        visit.notes = request.notes.trim()
        visit.acts.clear()
        request.acts.forEachIndexed { index, line ->
            val teeth = Teeth.normalize(line.teeth)
                ?: throw FieldValidationException("acts[$index].teeth", "Teeth", "must be FDI tooth numbers such as 36 or 11,21")
            visit.acts += VisitAct(teeth = teeth, act = line.act.trim())
        }
        val wanted = request.prescription
        if (wanted == null) {
            visit.prescription = null
        } else {
            // Reuse the row: a new one would collide with the old one's unique visit_id before it is deleted.
            val prescription = visit.prescription ?: Prescription(visit).also { visit.prescription = it }
            prescription.items.clear()
            wanted.items.forEach { line ->
                prescription.items += PrescriptionItem(line.medicine.trim(), line.dosage.trim(), line.duration.trim())
            }
        }
    }

    private fun book(visit: Visit, slot: AppointmentSlot): Appointment {
        val startsAt = slot.startsAt!!
        if (!startsAt.isAfter(cabinetClock.now())) {
            throw FieldValidationException("nextAppointment.startsAt", "Future", "must be in the future")
        }
        return appointments.save(
            Appointment(
                patient = visit.patient,
                startsAt = startsAt,
                durationMin = slot.durationMin,
                reason = slot.reason.trim(),
                sourceVisitId = visit.id,
            ),
        )
    }

    private fun toResponse(visit: Visit, next: Appointment?) = VisitResponse(
        id = visit.id,
        patientId = visit.patient.id,
        date = visit.date,
        notes = visit.notes,
        acts = visit.acts.map { ActResponse(it.teeth, it.act) },
        prescription = visit.prescription?.let { prescription ->
            PrescriptionResponse(
                id = prescription.id,
                items = prescription.items.map { PrescriptionItemResponse(it.medicine, it.dosage, it.duration) },
                printedAt = prescription.printedAt,
            )
        },
        nextAppointment = next?.let(AppointmentResponse::of),
        createdAt = visit.createdAt,
        updatedAt = visit.updatedAt,
        version = visit.version ?: 0,
    )
}

/** Hook for features that learn from saved sessions (the autocomplete catalog). */
fun interface VisitSavedListener {
    fun visitSaved(visit: Visit)
}
