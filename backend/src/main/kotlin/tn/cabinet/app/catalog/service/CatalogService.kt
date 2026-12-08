package tn.cabinet.app.catalog.service

import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tn.cabinet.app.catalog.dto.ActTemplateRequest
import tn.cabinet.app.catalog.dto.ActTemplateResponse
import tn.cabinet.app.catalog.dto.CatalogResponse
import tn.cabinet.app.catalog.dto.KitItemResponse
import tn.cabinet.app.catalog.dto.MedicineTemplateRequest
import tn.cabinet.app.catalog.dto.MedicineTemplateResponse
import tn.cabinet.app.catalog.dto.PrescriptionKitRequest
import tn.cabinet.app.catalog.dto.PrescriptionKitResponse
import tn.cabinet.app.catalog.model.ActTemplate
import tn.cabinet.app.catalog.model.MedicineTemplate
import tn.cabinet.app.catalog.model.PrescriptionKit
import tn.cabinet.app.catalog.model.PrescriptionKitItem
import tn.cabinet.app.catalog.repository.ActTemplateRepository
import tn.cabinet.app.catalog.repository.MedicineTemplateRepository
import tn.cabinet.app.catalog.repository.PrescriptionKitRepository
import tn.cabinet.app.shared.error.ConflictException
import tn.cabinet.app.shared.error.NotFoundException
import java.util.UUID

@Service
class CatalogService(
    private val acts: ActTemplateRepository,
    private val medicines: MedicineTemplateRepository,
    private val kits: PrescriptionKitRepository,
) {
    @Transactional(readOnly = true)
    fun all(): CatalogResponse = CatalogResponse(
        acts = acts.findAll(Sort.by("label")).map(::toResponse),
        medicines = medicines.findAll(Sort.by("name")).map(::toResponse),
        kits = kits.findAll(Sort.by("name")).map(::toResponse),
    )

    // --- Acts

    @Transactional
    fun createAct(request: ActTemplateRequest): ActTemplateResponse {
        val label = request.label.trim()
        if (acts.findByLabel(label) != null) throw duplicate("catalog.act_exists", "This act is already in the catalog")
        val shortcut = checkShortcut(request.shortcut, Scope.ACTS, null)
        return toResponse(acts.save(ActTemplate(label = label, shortcut = shortcut)))
    }

    @Transactional
    fun updateAct(id: UUID, request: ActTemplateRequest): ActTemplateResponse {
        val act = acts.findById(id).orElseThrow { notFound() }
        val label = request.label.trim()
        acts.findByLabel(label)?.takeIf { it.id != id }?.let { throw duplicate("catalog.act_exists", "This act is already in the catalog") }
        act.label = label
        act.shortcut = checkShortcut(request.shortcut, Scope.ACTS, id)
        return toResponse(act)
    }

    @Transactional
    fun deleteAct(id: UUID) = acts.delete(acts.findById(id).orElseThrow { notFound() })

    // --- Medicines

    @Transactional
    fun createMedicine(request: MedicineTemplateRequest): MedicineTemplateResponse {
        val name = request.name.trim()
        if (medicines.findByName(name) != null) throw duplicate("catalog.medicine_exists", "This medicine is already in the catalog")
        val medicine = MedicineTemplate(
            name = name,
            defaultDosage = request.defaultDosage.trim(),
            defaultDuration = request.defaultDuration.trim(),
            shortcut = checkShortcut(request.shortcut, Scope.PRESCRIPTION, null),
        )
        return toResponse(medicines.save(medicine))
    }

    @Transactional
    fun updateMedicine(id: UUID, request: MedicineTemplateRequest): MedicineTemplateResponse {
        val medicine = medicines.findById(id).orElseThrow { notFound() }
        val name = request.name.trim()
        medicines.findByName(name)?.takeIf { it.id != id }
            ?.let { throw duplicate("catalog.medicine_exists", "This medicine is already in the catalog") }
        medicine.name = name
        medicine.defaultDosage = request.defaultDosage.trim()
        medicine.defaultDuration = request.defaultDuration.trim()
        medicine.shortcut = checkShortcut(request.shortcut, Scope.PRESCRIPTION, id)
        return toResponse(medicine)
    }

    @Transactional
    fun deleteMedicine(id: UUID) = medicines.delete(medicines.findById(id).orElseThrow { notFound() })

    // --- Kits

    @Transactional
    fun createKit(request: PrescriptionKitRequest): PrescriptionKitResponse {
        val name = request.name.trim()
        if (kits.findByName(name) != null) throw duplicate("catalog.kit_exists", "A kit with this name already exists")
        val kit = PrescriptionKit(name = name, shortcut = checkShortcut(request.shortcut, Scope.PRESCRIPTION, null))
        setItems(kit, request)
        return toResponse(kits.save(kit))
    }

    @Transactional
    fun updateKit(id: UUID, request: PrescriptionKitRequest): PrescriptionKitResponse {
        val kit = kits.findById(id).orElseThrow { notFound() }
        val name = request.name.trim()
        kits.findByName(name)?.takeIf { it.id != id }?.let { throw duplicate("catalog.kit_exists", "A kit with this name already exists") }
        kit.name = name
        kit.shortcut = checkShortcut(request.shortcut, Scope.PRESCRIPTION, id)
        setItems(kit, request)
        return toResponse(kit)
    }

    @Transactional
    fun deleteKit(id: UUID) = kits.delete(kits.findById(id).orElseThrow { notFound() })

    private fun setItems(kit: PrescriptionKit, request: PrescriptionKitRequest) {
        kit.items.clear()
        request.items.forEach { kit.items += PrescriptionKitItem(it.medicine.trim(), it.dosage.trim(), it.duration.trim()) }
    }

    /**
     * Medicines and kits share the prescription field, so their shortcuts must not collide with
     * each other; act shortcuts live in their own field.
     */
    private enum class Scope { ACTS, PRESCRIPTION }

    private fun checkShortcut(raw: String?, scope: Scope, selfId: UUID?): String? {
        val shortcut = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val taken = when (scope) {
            Scope.ACTS -> acts.findByShortcut(shortcut)?.id
            Scope.PRESCRIPTION -> medicines.findByShortcut(shortcut)?.id ?: kits.findByShortcut(shortcut)?.id
        }
        if (taken != null && taken != selfId) throw duplicate("catalog.shortcut_taken", "This shortcut is already used")
        return shortcut
    }

    private fun duplicate(code: String, message: String) = ConflictException(code, message)

    private fun notFound() = NotFoundException("catalog.not_found", "Catalog entry not found")

    private fun toResponse(act: ActTemplate) = ActTemplateResponse(act.id, act.label, act.shortcut, act.usageCount)

    private fun toResponse(medicine: MedicineTemplate) = MedicineTemplateResponse(
        medicine.id, medicine.name, medicine.defaultDosage, medicine.defaultDuration, medicine.shortcut, medicine.usageCount,
    )

    private fun toResponse(kit: PrescriptionKit) = PrescriptionKitResponse(
        kit.id, kit.name, kit.shortcut, kit.items.map { KitItemResponse(it.medicine, it.dosage, it.duration) },
    )
}
