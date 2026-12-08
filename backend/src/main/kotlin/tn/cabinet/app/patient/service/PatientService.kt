package tn.cabinet.app.patient.service

import jakarta.persistence.criteria.Predicate
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.audit.AuditActions
import tn.cabinet.app.audit.AuditService
import tn.cabinet.app.audit.AuditSubject
import tn.cabinet.app.patient.dto.PatientRequest
import tn.cabinet.app.patient.dto.PatientResponse
import tn.cabinet.app.patient.dto.PatientSummary
import tn.cabinet.app.patient.model.Patient
import tn.cabinet.app.patient.repository.PatientRepository
import tn.cabinet.app.shared.error.ConflictException
import tn.cabinet.app.shared.error.FieldValidationException
import tn.cabinet.app.shared.error.NotFoundException
import tn.cabinet.app.shared.persistence.LIKE_ESCAPE
import tn.cabinet.app.shared.persistence.containsPattern
import tn.cabinet.app.shared.security.CurrentUser
import tn.cabinet.app.shared.text.SearchText
import tn.cabinet.app.shared.web.ClientContext
import java.time.LocalDate
import java.util.UUID

@Service
class PatientService(
    private val patients: PatientRepository,
    private val audit: AuditService,
) {
    /**
     * Every word of [query] must match (accents and case ignored): the name, or, for a word of
     * digits, the phone number, or, for a date-like word ("12/04/1990", "04/1990", "1990"), the
     * birth date. [birthDate] filters on an exact birth date. Without a query, the most recently
     * updated come first.
     */
    @Transactional(readOnly = true)
    fun search(query: String?, birthDate: LocalDate?, archived: Boolean, pageable: Pageable): Page<PatientSummary> {
        val terms = SearchText.terms(query)
        var spec = Specification.where<Patient> { root, _, cb -> cb.equal(root.get<Boolean>("archived"), archived) }
        if (birthDate != null) {
            spec = spec.and { root, _, cb -> cb.equal(root.get<LocalDate>("birthDate"), birthDate) }
        }
        for (term in terms) {
            val pattern = containsPattern(term)
            val digits = SearchText.digits(term)
            val dates = BirthDateQuery.parse(term)
            spec = spec.and { root, _, cb ->
                val options = mutableListOf<Predicate>()
                if (dates == null || digits == term) options += cb.like(root.get("searchKey"), pattern, LIKE_ESCAPE)
                if (digits.length >= 2 && digits == term) {
                    options += cb.like(root.get("phoneDigits"), containsPattern(digits), LIKE_ESCAPE)
                }
                if (dates != null) options += cb.between(root.get("birthDate"), dates.start, dates.endInclusive)
                cb.or(*options.toTypedArray())
            }
        }
        val sort = if (terms.isEmpty() && birthDate == null) {
            Sort.by(Sort.Order.desc("updatedAt"))
        } else {
            Sort.by(Sort.Order.asc("searchKey"))
        }
        val paged = PageRequest.of(pageable.pageNumber, pageable.pageSize, sort)
        return patients.findAll(spec, paged).map(::toSummary)
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): PatientResponse = toResponse(load(id))

    @Transactional
    fun create(request: PatientRequest): PatientResponse {
        val patient = Patient(lastName = "", firstName = "")
        apply(patient, request)
        return toResponse(patients.saveAndFlush(patient))
    }

    @Transactional
    fun update(id: UUID, request: PatientRequest): PatientResponse {
        val patient = load(id)
        if (request.version == null) throw FieldValidationException("version", "NotNull", "must not be null")
        if (request.version != patient.version) {
            throw ConflictException("conflict.stale", "This patient was changed elsewhere. Reload and try again.")
        }
        apply(patient, request)
        return toResponse(patients.saveAndFlush(patient))
    }

    @Transactional
    fun setArchived(current: CurrentUser, id: UUID, archived: Boolean, ctx: ClientContext): PatientResponse {
        val patient = load(id)
        if (patient.archived != archived) {
            patient.archived = archived
            audit.record(
                if (archived) AuditActions.PATIENT_ARCHIVED else AuditActions.PATIENT_RESTORED,
                actorId = current.id,
                ctx = ctx,
                subject = AuditSubject("patient", patient.id, fullName(patient)),
            )
        }
        return toResponse(patients.saveAndFlush(patient))
    }

    fun load(id: UUID): Patient = patients.findById(id).orElseThrow { NotFoundException("patient.not_found", "Patient not found") }

    private fun apply(patient: Patient, request: PatientRequest) {
        patient.lastName = request.lastName.trim()
        patient.firstName = request.firstName.trim()
        patient.birthDate = request.birthDate
        patient.phone = request.phone?.trim()?.takeIf { it.isNotEmpty() }
        patient.observations = request.observations.trim()
    }

    companion object {
        fun fullName(patient: Patient) = "${patient.lastName} ${patient.firstName}"

        fun toSummary(patient: Patient) = PatientSummary(
            id = patient.id,
            lastName = patient.lastName,
            firstName = patient.firstName,
            birthDate = patient.birthDate,
            phone = patient.phone,
            hasObservations = patient.observations.isNotBlank(),
            archived = patient.archived,
        )

        fun toResponse(patient: Patient) = PatientResponse(
            id = patient.id,
            lastName = patient.lastName,
            firstName = patient.firstName,
            birthDate = patient.birthDate,
            phone = patient.phone,
            observations = patient.observations,
            archived = patient.archived,
            createdAt = patient.createdAt,
            updatedAt = patient.updatedAt,
            version = patient.version ?: 0,
        )
    }
}
