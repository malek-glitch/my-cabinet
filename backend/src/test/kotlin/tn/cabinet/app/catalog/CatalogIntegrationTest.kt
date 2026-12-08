package tn.cabinet.app.catalog

import org.junit.jupiter.api.Test
import tn.cabinet.app.support.IntegrationTest
import java.time.LocalDate
import java.util.UUID

class CatalogIntegrationTest : IntegrationTest() {

    private fun unique(prefix: String) = "$prefix ${UUID.randomUUID().toString().take(6)}"

    @Test
    fun `the catalog starts with common acts, medicines and kits`() {
        getAuthed("/api/v1/catalog", adminLogin().accessToken).andExpect {
            status { isOk() }
            jsonPath("$.acts[?(@.shortcut == 'det')].label") { value("Détartrage") }
            jsonPath("$.medicines[?(@.shortcut == 'amox')].defaultDuration") { value("6 jours") }
            jsonPath("$.kits[?(@.shortcut == 'postext')].items.length()") { value(3) }
        }
    }

    @Test
    fun `saving a session teaches the catalog new acts and medicines and counts uses`() {
        val token = adminLogin().accessToken
        val act = unique("Gingivectomie")
        val medicine = unique("Arnica")
        val patientId = postJson("/api/v1/patients", mapOf("lastName" to "Catalogue", "firstName" to "Test"), token).bodyJson()["id"].asString()
        repeat(2) {
            postJson(
                "/api/v1/patients/$patientId/visits",
                mapOf(
                    "date" to LocalDate.now().toString(),
                    "acts" to listOf(mapOf("act" to act), mapOf("act" to "Détartrage")),
                    "prescription" to mapOf("items" to listOf(mapOf("medicine" to medicine, "dosage" to "5 granules", "duration" to "5 jours"))),
                ),
                token,
            ).andExpect { status { isCreated() } }
        }
        getAuthed("/api/v1/catalog", token).andExpect {
            jsonPath("$.acts[?(@.label == '$act')].usageCount") { value(2) }
            jsonPath("$.acts[?(@.label == 'Détartrage' && @.usageCount >= 2)]") { exists() }
            jsonPath("$.medicines[?(@.name == '$medicine')].defaultDosage") { value("5 granules") }
            jsonPath("$.medicines[?(@.name == '$medicine')].usageCount") { value(2) }
        }
    }

    @Test
    fun `entries are edited, shortcuts never collide, duplicates are refused`() {
        val token = adminLogin().accessToken
        val label = unique("Contention")
        val id = postJson("/api/v1/catalog/acts", mapOf("label" to label, "shortcut" to "cont${label.takeLast(4)}"), token)
            .andExpect { status { isCreated() } }
            .bodyJson()["id"].asString()

        postJson("/api/v1/catalog/acts", mapOf("label" to label.uppercase()), token)
            .andExpect { status { isConflict() }; jsonPath("$.code") { value("catalog.act_exists") } }
        putJson("/api/v1/catalog/acts/$id", mapOf("label" to label, "shortcut" to "DET"), token)
            .andExpect { status { isConflict() }; jsonPath("$.code") { value("catalog.shortcut_taken") } }
        putJson("/api/v1/catalog/acts/$id", mapOf("label" to label, "shortcut" to "two words"), token)
            .andExpect { status { isEqualTo(422) }; jsonPath("$.fields.shortcut.code") { value("Pattern") } }

        // Medicines and kits share the prescription field: a kit can't take a medicine's shortcut.
        postJson(
            "/api/v1/catalog/kits",
            mapOf("name" to unique("Kit"), "shortcut" to "amox", "items" to listOf(mapOf("medicine" to "Amoxicilline 1 g"))),
            token,
        ).andExpect { status { isConflict() }; jsonPath("$.code") { value("catalog.shortcut_taken") } }

        val kit = postJson(
            "/api/v1/catalog/kits",
            mapOf("name" to unique("Kit"), "items" to listOf(mapOf("medicine" to "A"), mapOf("medicine" to "B", "dosage" to "2/j"))),
            token,
        ).andExpect {
            status { isCreated() }
            jsonPath("$.items[1].dosage") { value("2/j") }
        }.bodyJson()
        deleteAuthed("/api/v1/catalog/kits/${kit["id"].asString()}", token).andExpect { status { isNoContent() } }
        deleteAuthed("/api/v1/catalog/acts/$id", token).andExpect { status { isNoContent() } }
        deleteAuthed("/api/v1/catalog/acts/$id", token).andExpect { status { isNotFound() } }
    }
}
