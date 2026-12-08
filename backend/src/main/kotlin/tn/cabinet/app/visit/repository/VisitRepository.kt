package tn.cabinet.app.visit.repository

import org.springframework.data.jpa.repository.JpaRepository
import tn.cabinet.app.visit.model.Visit
import java.util.UUID

interface VisitRepository : JpaRepository<Visit, UUID> {
    fun findByPatientIdOrderByDateDescCreatedAtDesc(patientId: UUID): List<Visit>
}
