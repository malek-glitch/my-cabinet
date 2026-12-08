package tn.cabinet.app.patient.service

import java.time.LocalDate
import java.time.YearMonth

/**
 * A search word read as a birth date, in French order: "12/04/1990" (also with - or .),
 * "1990-04-12", "04/1990" (the whole month) or "1990" (the whole year).
 * Returns the matching range of days, or null when the word isn't a date.
 */
object BirthDateQuery {
    private val DAY = Regex("""^(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})$""")
    private val ISO = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
    private val MONTH = Regex("""^(\d{1,2})[/.-](\d{4})$""")
    private val YEAR = Regex("""^(19|20)\d{2}$""")

    fun parse(term: String): ClosedRange<LocalDate>? {
        ISO.matchEntire(term)?.destructured?.let { (y, m, d) -> return day(y, m, d) }
        DAY.matchEntire(term)?.destructured?.let { (d, m, y) -> return day(y, m, d) }
        MONTH.matchEntire(term)?.destructured?.let { (m, y) ->
            val month = runCatching { YearMonth.of(y.toInt(), m.toInt()) }.getOrNull() ?: return null
            return month.atDay(1)..month.atEndOfMonth()
        }
        if (YEAR.matches(term)) {
            val year = term.toInt()
            return LocalDate.of(year, 1, 1)..LocalDate.of(year, 12, 31)
        }
        return null
    }

    private fun day(y: String, m: String, d: String): ClosedRange<LocalDate>? =
        runCatching { LocalDate.of(y.toInt(), m.toInt(), d.toInt()) }.getOrNull()?.let { it..it }
}
