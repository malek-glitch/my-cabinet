package tn.cabinet.app.appointment.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import tn.cabinet.app.patient.model.Patient
import tn.cabinet.app.shared.persistence.BaseEntity
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

enum class AppointmentStatus { PLANNED, DONE, CANCELLED, MISSED }

@Entity
@Table(name = "appointments")
class Appointment(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    val patient: Patient,

    /** Wall-clock time in the cabinet (no time zone). */
    @Column(name = "starts_at", nullable = false)
    var startsAt: LocalDateTime,

    @Column(name = "duration_min", nullable = false)
    var durationMin: Int = 30,

    @Column(name = "reason", nullable = false, length = 200)
    var reason: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: AppointmentStatus = AppointmentStatus.PLANNED,

    /** The visit where this appointment was booked as the "next session". */
    @Column(name = "source_visit_id")
    var sourceVisitId: UUID? = null,

    /** The visit that took place for this appointment. */
    @Column(name = "visit_id")
    var visitId: UUID? = null,
) : BaseEntity() {

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
}
