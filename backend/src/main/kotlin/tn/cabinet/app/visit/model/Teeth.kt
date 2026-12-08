package tn.cabinet.app.visit.model

/**
 * Teeth in FDI notation: permanent 11–18, 21–28, 31–38, 41–48; primary 51–55, 61–65, 71–75, 81–85.
 * Input is forgiving ("36 37", "36,37", "36-37" all mean teeth 36 and 37); storage is canonical:
 * sorted, unique, comma-separated ("36,37").
 */
object Teeth {
    private val SEPARATORS = Regex("[\\s,;/+-]+")

    fun isValid(number: Int): Boolean {
        val quadrant = number / 10
        val position = number % 10
        return when (quadrant) {
            in 1..4 -> position in 1..8
            in 5..8 -> position in 1..5
            else -> false
        }
    }

    /** Canonical form, or null when the input holds something other than valid FDI numbers. */
    fun normalize(input: String): String? {
        val parts = input.trim().split(SEPARATORS).filter(String::isNotEmpty)
        val numbers = parts.map { it.toIntOrNull()?.takeIf(::isValid) ?: return null }
        return numbers.distinct().sorted().joinToString(",")
    }
}
