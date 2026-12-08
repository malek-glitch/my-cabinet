package tn.cabinet.app.shared.text

import java.text.Normalizer

/**
 * Search helpers. SQLite's `lower()` and `like` only fold ASCII, so "Hélène" wouldn't match
 * "helene": searchable columns store a folded copy computed here, and queries are folded the
 * same way before they reach SQL.
 */
object SearchText {
    private val MARKS = Regex("\\p{Mn}+")
    private val SPACES = Regex("\\s+")
    private val NON_DIGITS = Regex("\\D+")

    /** "  Hélène  Ben-Ali " -> "helene ben-ali": no accents, lower case, single spaces. */
    fun fold(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD).replace(MARKS, "").lowercase().replace(SPACES, " ").trim()

    /** The query split into folded words: every word must match. */
    fun terms(query: String?): List<String> = fold(query.orEmpty()).split(' ').filter(String::isNotEmpty)

    /** "+216 98 123 456" -> "21698123456". */
    fun digits(value: String?): String = value.orEmpty().replace(NON_DIGITS, "")
}
