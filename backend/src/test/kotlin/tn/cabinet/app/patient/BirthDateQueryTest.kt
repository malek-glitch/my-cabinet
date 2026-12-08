package tn.cabinet.app.patient

import org.junit.jupiter.api.Test
import tn.cabinet.app.patient.service.BirthDateQuery
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BirthDateQueryTest {
    private fun d(value: String) = LocalDate.parse(value)

    @Test
    fun `reads French dates, ISO dates, months and years`() {
        assertEquals(d("1990-04-12")..d("1990-04-12"), BirthDateQuery.parse("12/04/1990"))
        assertEquals(d("1990-04-02")..d("1990-04-02"), BirthDateQuery.parse("2-4-1990"))
        assertEquals(d("1990-04-12")..d("1990-04-12"), BirthDateQuery.parse("12.04.1990"))
        assertEquals(d("1990-04-12")..d("1990-04-12"), BirthDateQuery.parse("1990-04-12"))
        assertEquals(d("2024-02-01")..d("2024-02-29"), BirthDateQuery.parse("02/2024"))
        assertEquals(d("1985-01-01")..d("1985-12-31"), BirthDateQuery.parse("1985"))
    }

    @Test
    fun `ignores words that are not dates`() {
        assertNull(BirthDateQuery.parse("31/02/1990"))
        assertNull(BirthDateQuery.parse("13/1990"))
        assertNull(BirthDateQuery.parse("98123456"))
        assertNull(BirthDateQuery.parse("1234"))
        assertNull(BirthDateQuery.parse("helene"))
    }
}
