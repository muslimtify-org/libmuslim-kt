package org.muslimtify.libmuslim.prayertimes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class PrayerTimesTest {
    private val jakartaZone = ZoneOffset.ofHours(7)

    private fun jakarta(parameters: CalculationParameters = CalculationMethod.KEMENAG.parameters) =
        PrayerTimes.calculate(
            date = LocalDate.of(2025, 11, 21),
            latitude = -6.2851291,
            longitude = 106.9814968,
            zone = jakartaZone,
            parameters = parameters,
        )

    @Test
    fun `matches the upstream worked example`() {
        // tools/oracle.c: jakarta fajr=4.068016, so 04:04:05 rounds up to 04:05.
        assertEquals(ZonedDateTime.of(2025, 11, 21, 4, 5, 0, 0, jakartaZone), jakarta().fajr)
    }

    @Test
    fun `every time is a whole minute in the location zone and in order`() {
        val times = jakarta()
        val all = Prayer.entries.map { times[it] }
        for (time in all) {
            assertEquals(jakartaZone, time.zone)
            assertEquals(0, time.second)
            assertEquals(0, time.nano)
        }
        assertEquals(all, all.sortedBy { it.toInstant() })
    }

    @Test
    fun `an hour at or above 24 rolls onto the next day`() {
        // tools/oracle.c: reykjavik isha=24.135902, 00:08:09 on 8 April, rounded up to 00:09.
        val times = PrayerTimes.calculate(LocalDate.of(2025, 4, 7), 64.15, -21.94, ZoneOffset.UTC)
        assertEquals(ZonedDateTime.of(2025, 4, 8, 0, 9, 0, 0, ZoneOffset.UTC), times.isha)
    }

    @Test
    fun `an hour below 0 rolls onto the previous day`() {
        // tools/oracle.c: alert fajr=-0.649757, which is 38 minutes before
        // midnight once the minute is rounded up: 23:22 on 5 September.
        val zone = ZoneOffset.ofHours(-5)
        val times = PrayerTimes.calculate(LocalDate.of(2026, 9, 6), 82.50, -62.35, zone)
        assertEquals(ZonedDateTime.of(2026, 9, 5, 23, 22, 0, 0, zone), times.fajr)
        assertTrue(times.fajr.isBefore(times.dhuhr))
    }

    @Test
    fun `a time with no solution throws and names the prayers`() {
        // tools/oracle.c: midsummer fajr=nan and isha=nan, the other three finite.
        val error = assertThrows(PrayerTimesUnavailableException::class.java) {
            PrayerTimes.calculate(
                LocalDate.of(2026, 6, 21), 64.1466, -21.9426, ZoneOffset.UTC,
                CalculationMethod.MWL.parameters.copy(highLatitudeRule = HighLatitudeRule.NONE),
            )
        }
        assertEquals(listOf(Prayer.FAJR, Prayer.ISHA), error.prayers)
    }

    @Test
    fun `the default method is MWL`() {
        val date = LocalDate.of(2025, 11, 21)
        assertEquals(
            PrayerTimes.calculate(date, -6.2851291, 106.9814968, jakartaZone, CalculationMethod.MWL.parameters).fajr,
            PrayerTimes.calculate(date, -6.2851291, 106.9814968, jakartaZone).fajr,
        )
    }

    @Test
    fun `a named zone uses its offset on that date`() {
        val zone = ZoneId.of("Asia/Jakarta")
        val times = PrayerTimes.calculate(LocalDate.of(2025, 11, 21), -6.2851291, 106.9814968, zone,
            CalculationMethod.KEMENAG.parameters)
        assertEquals(zone, times.fajr.zone)
        assertEquals(jakarta().fajr.toInstant(), times.fajr.toInstant())
    }

    @Test
    fun `next is the first prayer still ahead, and null after isha`() {
        val times = jakarta()
        assertEquals(Prayer.DHUHR, times.next(times.fajr.plusMinutes(1).toInstant()))
        assertNull(times.next(times.isha.plusMinutes(1).toInstant()))
        assertNull(times.timeUntilNext(times.isha.toInstant()))
    }

    @Test
    fun `timeUntilNext measures to the next prayer`() {
        val times = jakarta()
        val at = times.dhuhr.minusMinutes(30).toInstant()
        assertEquals(Duration.ofMinutes(30), times.timeUntilNext(at))
    }

    @Test
    fun `today is the civil date in the zone, not on the device`() {
        // 18:00 UTC on 20 November is already 01:00 on 21 November in Jakarta.
        val clock = Clock.fixed(Instant.parse("2025-11-20T18:00:00Z"), ZoneOffset.UTC)
        val times = PrayerTimes.today(-6.2851291, 106.9814968, jakartaZone, clock = clock)
        assertEquals(LocalDate.of(2025, 11, 21), times.date)
    }

    @Test
    fun `bad coordinates are rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            PrayerTimes.calculate(LocalDate.of(2025, 11, 21), 91.0, 0.0, ZoneOffset.UTC)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PrayerTimes.calculate(LocalDate.of(2025, 11, 21), 0.0, Double.NaN, ZoneOffset.UTC)
        }
    }

    @Test
    fun `minutesFrom rounds up and keeps the day offset`() {
        assertEquals(Duration.ofMinutes(4 * 60 + 5), minutesFrom(4.068016))
        assertEquals(Duration.ofMinutes(24 * 60 + 9), minutesFrom(24.135902))
        assertEquals(Duration.ofMinutes(-38), minutesFrom(-0.649757))
    }
}
