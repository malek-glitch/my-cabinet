package tn.cabinet.app.patient.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import tn.cabinet.app.shared.persistence.BaseEntity
import tn.cabinet.app.shared.text.SearchText
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(name = "patients")
class Patient(
    @Column(name = "last_name", nullable = false, length = 100)
    var lastName: String,

    @Column(name = "first_name", nullable = false, length = 100)
    var firstName: String,

    @Column(name = "birth_date")
    var birthDate: LocalDate? = null,

    @Column(name = "phone", length = 30)
    var phone: String? = null,

    /** Allergies, medical history, anything the dentist must see before treating. */
    @Column(name = "observations", nullable = false, columnDefinition = "text")
    var observations: String = "",

    /** Archived patients drop out of search and lists but keep their history. */
    @Column(name = "archived", nullable = false)
    var archived: Boolean = false,
) : BaseEntity() {

    @Column(name = "search_key", nullable = false)
    var searchKey: String = ""
        protected set

    @Column(name = "phone_digits", nullable = false)
    var phoneDigits: String = ""
        protected set

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now()

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()

    @PrePersist
    @PreUpdate
    fun deriveSearchColumns() {
        searchKey = SearchText.fold("$lastName $firstName")
        phoneDigits = SearchText.digits(phone)
    }
}
