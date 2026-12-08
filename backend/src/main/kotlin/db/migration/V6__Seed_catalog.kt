package db.migration

import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context
import tn.cabinet.app.shared.persistence.UuidV7

/**
 * A starting catalog of common French dental acts and prescriptions, inserted once. The dentist
 * reviews and edits it under Settings → Catalogue; nothing here is medical advice, only typing
 * shortcuts. A Kotlin migration because the ids are UUIDv7, generated in code.
 */
@Suppress("ClassName", "unused")
class V6__Seed_catalog : BaseJavaMigration() {

    private val acts = listOf(
        "Consultation" to "cons",
        "Contrôle" to "ctrl",
        "Détartrage" to "det",
        "Détartrage et polissage" to "detp",
        "Extraction simple" to "ext",
        "Extraction chirurgicale" to "extc",
        "Extraction de dent de sagesse" to "sag",
        "Obturation composite" to "comp",
        "Obturation amalgame" to "amal",
        "Pansement provisoire" to "pans",
        "Pulpotomie" to "pulpo",
        "Pulpectomie" to "pulpe",
        "Traitement canalaire, séance 1" to "tc1",
        "Traitement canalaire, séance 2" to "tc2",
        "Obturation canalaire" to "oc",
        "Retraitement endodontique" to "retr",
        "Radiographie rétro-alvéolaire" to "rx",
        "Radiographie panoramique" to "pano",
        "Curetage" to "cur",
        "Surfaçage radiculaire" to "surf",
        "Incision d'abcès" to "abc",
        "Sutures" to "sut",
        "Ablation des fils" to "fils",
        "Prise d'empreinte" to "emp",
        "Préparation pour couronne" to "prep",
        "Pose de couronne" to "cour",
        "Inlay-core" to "inlay",
        "Scellement" to "scel",
        "Essayage de prothèse" to "essai",
        "Ajustage de prothèse" to "ajust",
        "Scellement de sillons" to "sill",
        "Application de fluor" to "fluo",
        "Blanchiment" to "blanc",
    )

    private data class Medicine(val name: String, val dosage: String, val duration: String, val shortcut: String)

    private val medicines = listOf(
        Medicine("Amoxicilline 1 g", "1 comprimé matin et soir", "6 jours", "amox"),
        Medicine("Amoxicilline + acide clavulanique 1 g", "1 sachet matin et soir", "7 jours", "augm"),
        Medicine("Spiramycine + métronidazole", "2 comprimés matin et soir", "7 jours", "rodo"),
        Medicine("Métronidazole 500 mg", "1 comprimé 3 fois par jour", "7 jours", "metro"),
        Medicine("Clindamycine 300 mg", "1 gélule 3 fois par jour", "7 jours", "clinda"),
        Medicine("Azithromycine 500 mg", "1 comprimé par jour", "3 jours", "azi"),
        Medicine("Paracétamol 1 g", "1 comprimé si douleur, 3 par jour au maximum", "3 jours", "para"),
        Medicine("Ibuprofène 400 mg", "1 comprimé 3 fois par jour après les repas", "3 jours", "ibu"),
        Medicine("Kétoprofène 100 mg", "1 comprimé matin et soir après les repas", "3 jours", "keto"),
        Medicine("Paracétamol + codéine", "1 à 2 comprimés si douleur, 6 par jour au maximum", "3 jours", "codo"),
        Medicine("Tramadol 50 mg", "1 gélule si douleur, 4 par jour au maximum", "3 jours", "trama"),
        Medicine("Prednisolone 20 mg", "3 comprimés le matin", "3 jours", "cortic"),
        Medicine("Chlorhexidine 0,12 % bain de bouche", "3 bains de bouche par jour après le brossage", "10 jours", "chx"),
        Medicine("Gel gingival", "2 applications par jour", "7 jours", "gel"),
        Medicine("Oméprazole 20 mg", "1 gélule le matin à jeun", "7 jours", "ome"),
    )

    private val kits = listOf(
        Triple("Après extraction", "postext", listOf("amox", "para", "chx")),
        Triple("Infection, abcès", "abces", listOf("augm", "para", "chx")),
        Triple("Douleur", "douleur", listOf("para", "ibu")),
        Triple("Allergie à la pénicilline", "allpen", listOf("clinda", "para", "chx")),
    )

    override fun migrate(context: Context) {
        val now = System.currentTimeMillis()
        val connection = context.connection
        connection.prepareStatement(
            "insert into act_templates (id, label, shortcut, usage_count, created_at, updated_at) values (?, ?, ?, 0, ?, ?)",
        ).use { insert ->
            for ((label, shortcut) in acts) {
                insert.setString(1, UuidV7.generate().toString())
                insert.setString(2, label)
                insert.setString(3, shortcut)
                insert.setLong(4, now)
                insert.setLong(5, now)
                insert.executeUpdate()
            }
        }
        connection.prepareStatement(
            "insert into medicine_templates (id, name, default_dosage, default_duration, shortcut, usage_count, created_at, updated_at) " +
                "values (?, ?, ?, ?, ?, 0, ?, ?)",
        ).use { insert ->
            for (medicine in medicines) {
                insert.setString(1, UuidV7.generate().toString())
                insert.setString(2, medicine.name)
                insert.setString(3, medicine.dosage)
                insert.setString(4, medicine.duration)
                insert.setString(5, medicine.shortcut)
                insert.setLong(6, now)
                insert.setLong(7, now)
                insert.executeUpdate()
            }
        }
        val byShortcut = medicines.associateBy { it.shortcut }
        val insertKit = connection.prepareStatement(
            "insert into prescription_kits (id, name, shortcut, created_at, updated_at) values (?, ?, ?, ?, ?)",
        )
        val insertItem = connection.prepareStatement(
            "insert into prescription_kit_items (id, kit_id, position, medicine, dosage, duration) values (?, ?, ?, ?, ?, ?)",
        )
        insertKit.use {
            insertItem.use {
                for ((name, shortcut, items) in kits) {
                    val kitId = UuidV7.generate().toString()
                    insertKit.setString(1, kitId)
                    insertKit.setString(2, name)
                    insertKit.setString(3, shortcut)
                    insertKit.setLong(4, now)
                    insertKit.setLong(5, now)
                    insertKit.executeUpdate()
                    items.forEachIndexed { position, key ->
                        val medicine = byShortcut.getValue(key)
                        insertItem.setString(1, UuidV7.generate().toString())
                        insertItem.setString(2, kitId)
                        insertItem.setInt(3, position)
                        insertItem.setString(4, medicine.name)
                        insertItem.setString(5, medicine.dosage)
                        insertItem.setString(6, medicine.duration)
                        insertItem.executeUpdate()
                    }
                }
            }
        }
    }
}
