package tn.cabinet.app.catalog.service

import org.springframework.stereotype.Component
import tn.cabinet.app.catalog.model.ActTemplate
import tn.cabinet.app.catalog.model.MedicineTemplate
import tn.cabinet.app.catalog.repository.ActTemplateRepository
import tn.cabinet.app.catalog.repository.MedicineTemplateRepository
import tn.cabinet.app.visit.model.Visit
import tn.cabinet.app.visit.service.VisitSavedListener
import java.time.Clock

/**
 * The catalog learns from saved sessions, in the same transaction: acts and medicines typed for
 * the first time are added (a new medicine keeps the dosage and duration used), and every use
 * counts, so frequent entries rank first in the suggestions.
 */
@Component
class CatalogLearner(
    private val acts: ActTemplateRepository,
    private val medicines: MedicineTemplateRepository,
    private val clock: Clock,
) : VisitSavedListener {

    override fun visitSaved(visit: Visit) {
        val now = clock.instant()
        visit.acts.map { it.act }.distinctBy { it.lowercase() }.forEach { label ->
            val act = acts.findByLabel(label) ?: acts.save(ActTemplate(label = label))
            act.usageCount += 1
            act.lastUsedAt = now
        }
        visit.prescription?.items.orEmpty().distinctBy { it.medicine.lowercase() }.forEach { item ->
            val medicine = medicines.findByName(item.medicine)
                ?: medicines.save(MedicineTemplate(name = item.medicine, defaultDosage = item.dosage, defaultDuration = item.duration))
            medicine.usageCount += 1
            medicine.lastUsedAt = now
        }
    }
}
