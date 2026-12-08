package tn.cabinet.app.visit

import org.junit.jupiter.api.Test
import tn.cabinet.app.visit.model.Teeth
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TeethTest {
    @Test
    fun `accepts permanent and primary FDI numbers with any separator`() {
        assertEquals("36,37", Teeth.normalize("37 36"))
        assertEquals("11,21", Teeth.normalize(" 11, 21 "))
        assertEquals("18,28,38,48", Teeth.normalize("18-28/38+48"))
        assertEquals("55,85", Teeth.normalize("85;55;55"))
        assertEquals("", Teeth.normalize(""))
        assertEquals("", Teeth.normalize("   "))
    }

    @Test
    fun `rejects numbers that are not teeth`() {
        assertNull(Teeth.normalize("19"))
        assertNull(Teeth.normalize("56"))
        assertNull(Teeth.normalize("90"))
        assertNull(Teeth.normalize("10"))
        assertNull(Teeth.normalize("36 molaire"))
    }
}
