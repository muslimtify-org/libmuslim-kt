package org.muslimtify.libmuslim.prayertimes

import java.time.LocalDate

/**
 * Thrown when a prayer has no time on [date] at the location, for example fajr
 * and isha at high latitude in summer under [HighLatitudeRule.NONE].
 *
 * The day is all or nothing: no [PrayerTimes] is returned when any prayer is
 * unavailable.
 */
public class PrayerTimesUnavailableException(
    /** The prayers with no time, in [Prayer] order. */
    public val prayers: List<Prayer>,
    public val date: LocalDate,
    public val latitude: Double,
    public val longitude: Double,
) : RuntimeException(
    "no ${prayers.joinToString { it.name.lowercase() }} on $date at latitude $latitude, longitude $longitude",
)
