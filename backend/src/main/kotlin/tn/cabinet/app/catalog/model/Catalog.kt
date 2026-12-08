package tn.cabinet.app.catalog.model

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import tn.cabinet.app.shared.persistence.BaseEntity
import java.time.Instant

@Entity
@Table(name = "act_templates")
class ActTemplate(
    @Column(name = "label", nullable = false, length = 300)
    var label: String,

    @Column(name = "shortcut", length = 20)
    var shortcut: String? = null,

    @Column(name = "usage_count", nullable = false)
    var usageCount: Int = 0,

    @Column(name = "last_used_at")
    var lastUsedAt: Instant? = null,
) : BaseEntity() {
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
}

@Entity
@Table(name = "medicine_templates")
class MedicineTemplate(
    @Column(name = "name", nullable = false, length = 200)
    var name: String,

    @Column(name = "default_dosage", nullable = false, length = 200)
    var defaultDosage: String = "",

    @Column(name = "default_duration", nullable = false, length = 100)
    var defaultDuration: String = "",

    @Column(name = "shortcut", length = 20)
    var shortcut: String? = null,

    @Column(name = "usage_count", nullable = false)
    var usageCount: Int = 0,

    @Column(name = "last_used_at")
    var lastUsedAt: Instant? = null,
) : BaseEntity() {
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
}

@Entity
@Table(name = "prescription_kits")
class PrescriptionKit(
    @Column(name = "name", nullable = false, length = 100)
    var name: String,

    @Column(name = "shortcut", length = 20)
    var shortcut: String? = null,
) : BaseEntity() {
    @OneToMany(cascade = [CascadeType.ALL], orphanRemoval = true)
    @JoinColumn(name = "kit_id", nullable = false)
    @OrderColumn(name = "position", nullable = false)
    val items: MutableList<PrescriptionKitItem> = mutableListOf()

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
}

@Entity
@Table(name = "prescription_kit_items")
class PrescriptionKitItem(
    @Column(name = "medicine", nullable = false, length = 200)
    var medicine: String,

    @Column(name = "dosage", nullable = false, length = 200)
    var dosage: String = "",

    @Column(name = "duration", nullable = false, length = 100)
    var duration: String = "",
) : BaseEntity()
