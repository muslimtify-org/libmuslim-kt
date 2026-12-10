package org.muslimtify.libmuslim.prayertimes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculationMethodTest {
    @Test
    fun `there is one entry per published C method`() {
        assertEquals(Native.customMethodIndex(), CalculationMethod.entries.size)
    }

    @Test
    fun `every ordinal names the C method whose key matches the entry`() {
        // A reordered or missing entry maps an ordinal onto a different C
        // method, whose key then disagrees with the entry's name.
        for (method in CalculationMethod.entries) {
            assertEquals(method.name, method.name.lowercase(), method.key)
        }
    }

    @Test
    fun `every method has a display name`() {
        for (method in CalculationMethod.entries) {
            assertTrue(method.name, method.displayName.isNotBlank())
        }
        assertEquals("KEMENAG, Indonesia", CalculationMethod.KEMENAG.displayName)
    }

    @Test
    fun `fromKey ignores case and rejects unknown keys`() {
        assertEquals(CalculationMethod.KEMENAG, CalculationMethod.fromKey("KEMENAG"))
        assertEquals(CalculationMethod.MWL, CalculationMethod.fromKey("mwl"))
        assertNull(CalculationMethod.fromKey("custom"))
        assertNull(CalculationMethod.fromKey("nope"))
    }

    @Test
    fun `the shim rejects an out-of-range method`() {
        assertNull(Native.methodParams(-1))
        assertNull(Native.methodStrings(Native.customMethodIndex() + 1))
    }
}
