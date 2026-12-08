package tn.cabinet.app.visit.model

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OneToOne
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import tn.cabinet.app.patient.model.Patient
import tn.cabinet.app.shared.persistence.BaseEntity
import java.time.Instant
import java.time.LocalDate

/** A session at the cabinet: what was done (acts), and possibly a prescription. */
@Entity
@Table(name = "visits")
class Visit(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    val patient: Patient,

    @Column(name = "visit_date", nullable = false)
    var date: LocalDate,

    @Column(name = "notes", nullable = false, length = 2000)
    var notes: String = "",
) : BaseEntity() {

    /** Replaced as a whole on every save; `position` keeps the order they were typed in. */
    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true)
    @JoinColumn(name = "visit_id", nullable = false)
    @OrderColumn(name = "position", nullable = false)
    val acts: MutableList<VisitAct> = mutableListOf()

    @OneToOne(mappedBy = "visit", cascade = [CascadeType.ALL], orphanRemoval = true)
    var prescription: Prescription? = null

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
}

@Entity
@Table(name = "visit_acts")
class VisitAct(
    /** Canonical FDI list ("36,37"), or empty when the act isn't about specific teeth. */
    @Column(name = "teeth", nullable = false, length = 60)
    var teeth: String = "",

    @Column(name = "act", nullable = false, length = 300)
    var act: String,
) : BaseEntity()

@Entity
@Table(name = "prescriptions")
class Prescription(
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visit_id", nullable = false, updatable = false)
    val visit: Visit,
) : BaseEntity() {

    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true)
    @JoinColumn(name = "prescription_id", nullable = false)
    @OrderColumn(name = "position", nullable = false)
    val items: MutableList<PrescriptionItem> = mutableListOf()

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    /** Last time it was sent to the printer. */
    @Column(name = "printed_at")
    var printedAt: Instant? = null
}

@Entity
@Table(name = "prescription_items")
class PrescriptionItem(
    @Column(name = "medicine", nullable = false, length = 200)
    var medicine: String,

    /** How to take it, e.g. "1 cp × 3/j après les repas". */
    @Column(name = "dosage", nullable = false, length = 200)
    var dosage: String = "",

    /** For how long, e.g. "7 jours". */
    @Column(name = "duration", nullable = false, length = 100)
    var duration: String = "",
) : BaseEntity()
