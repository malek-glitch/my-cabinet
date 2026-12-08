package tn.cabinet.app.appointment.repository

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import tn.cabinet.app.appointment.model.Appointment
import tn.cabinet.app.appointment.model.AppointmentStatus
import java.time.LocalDateTime
import java.util.UUID

interface AppointmentRepository : JpaRepository<Appointment, UUID> {
    fun findBySourceVisitIdIn(visitIds: Collection<UUID>): List<Appointment>

    fun findFirstBySourceVisitIdOrderByStartsAtAsc(visitId: UUID): Appointment?

    fun findByPatientIdAndStatusAndStartsAtGreaterThanEqualOrderByStartsAtAsc(
        patientId: UUID,
        status: AppointmentStatus,
        from: LocalDateTime,
    ): List<Appointment>

    @EntityGraph(attributePaths = ["patient"])
    fun findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAtAsc(from: LocalDateTime, to: LocalDateTime): List<Appointment>
}
