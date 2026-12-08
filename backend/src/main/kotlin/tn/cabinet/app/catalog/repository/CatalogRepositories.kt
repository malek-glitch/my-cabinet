package tn.cabinet.app.catalog.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import tn.cabinet.app.catalog.model.ActTemplate
import tn.cabinet.app.catalog.model.MedicineTemplate
import tn.cabinet.app.catalog.model.PrescriptionKit
import java.util.UUID

// Labels, names and shortcuts are `collate nocase` columns: these lookups ignore case.

interface ActTemplateRepository : JpaRepository<ActTemplate, UUID> {
    @Query("select a from ActTemplate a where a.label = :label")
    fun findByLabel(label: String): ActTemplate?

    @Query("select a from ActTemplate a where a.shortcut = :shortcut")
    fun findByShortcut(shortcut: String): ActTemplate?
}

interface MedicineTemplateRepository : JpaRepository<MedicineTemplate, UUID> {
    @Query("select m from MedicineTemplate m where m.name = :name")
    fun findByName(name: String): MedicineTemplate?

    @Query("select m from MedicineTemplate m where m.shortcut = :shortcut")
    fun findByShortcut(shortcut: String): MedicineTemplate?
}

interface PrescriptionKitRepository : JpaRepository<PrescriptionKit, UUID> {
    @Query("select k from PrescriptionKit k where k.name = :name")
    fun findByName(name: String): PrescriptionKit?

    @Query("select k from PrescriptionKit k where k.shortcut = :shortcut")
    fun findByShortcut(shortcut: String): PrescriptionKit?
}
