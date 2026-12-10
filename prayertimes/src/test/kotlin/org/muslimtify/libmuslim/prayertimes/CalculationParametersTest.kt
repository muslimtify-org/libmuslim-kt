package org.muslimtify.libmuslim.prayertimes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset

class CalculationParametersTest {
    private fun jakarta(parameters: CalculationParameters) = PrayerTimes.calculate(
        LocalDate.of(2025, 11, 21), -6.2851291, 106.9814968, ZoneOffset.ofHours(7), parameters,
    )

    @Test
    fun `published parameters come from the C table`() {
        assertEquals(2, CalculationMethod.KEMENAG.parameters.ihtiyatMinutes)
        assertEquals(Isha.AfterMaghrib(90), CalculationMethod.MAKKAH.parameters.isha)
        assertEquals(Isha.Angle(17.0), CalculationMethod.MWL.parameters.isha)
        val moonsighting = CalculationMethod.MOONSIGHTING.parameters
        assertEquals(3, moonsighting.maghribDelayMinutes)
        assertEquals(HighLatitudeRule.ONE_SEVENTH, moonsighting.highLatitudeRule)
        assertEquals(60.0, moonsighting.highLatitudeReferenceLatitude, 0.0)
    }

    @Test
    fun `every published method builds valid parameters`() {
        for (method in CalculationMethod.entries) {
            method.parameters
        }
    }

    @Test
    fun `the hanafi school moves asr later`() {
        val standard = CalculationMethod.KARACHI.parameters
        val hanafi = standard.copy(asrSchool = AsrSchool.HANAFI)
        assertTrue(jakarta(hanafi).asr.isAfter(jakarta(standard).asr))
    }

    @Test
    fun `ihtiyat shifts dhuhr by exactly that many minutes`() {
        val base = CalculationMethod.MWL.parameters
        val padded = base.copy(ihtiyatMinutes = 10)
        assertEquals(
            Duration.ofMinutes(10),
            Duration.between(jakarta(base).dhuhr, jakarta(padded).dhuhr),
        )
    }

    @Test
    fun `a custom interval puts isha that long after maghrib`() {
        val custom = CalculationParameters(fajrAngle = 18.0, isha = Isha.AfterMaghrib(minutes = 90))
        val times = jakarta(custom)
        assertEquals(Duration.ofMinutes(90), Duration.between(times.maghrib, times.isha))
    }

    @Test
    fun `invalid parameters are rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            CalculationParameters(fajrAngle = 91.0, isha = Isha.Angle(17.0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationParameters(fajrAngle = 18.0, isha = Isha.Angle(0.0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationParameters(fajrAngle = 18.0, isha = Isha.AfterMaghrib(0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationMethod.MWL.parameters.copy(ihtiyatMinutes = -1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationMethod.MWL.parameters.copy(highLatitudeReferenceLatitude = Double.NaN)
        }
    }
}
