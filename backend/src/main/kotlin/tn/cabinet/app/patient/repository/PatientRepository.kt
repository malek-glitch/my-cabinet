package tn.cabinet.app.patient.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import tn.cabinet.app.patient.model.Patient
import java.util.UUID

interface PatientRepository : JpaRepository<Patient, UUID>, JpaSpecificationExecutor<Patient>
