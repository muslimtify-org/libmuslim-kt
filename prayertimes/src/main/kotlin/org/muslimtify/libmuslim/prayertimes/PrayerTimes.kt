package org.muslimtify.libmuslim.prayertimes

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.ceil
import kotlin.math.floor

/**
 * The five prayer times for one civil day at one location, each in the
 * location's [zone].
 *
 * Times are whole minutes, rounded up, as the C library formats them. A time
 * the high-latitude rules move onto the previous or next day keeps that day:
 * isha can fall after midnight and fajr before it.
 */
public class PrayerTimes private constructor(
    public val date: LocalDate,
    public val latitude: Double,
    public val longitude: Double,
    public val zone: ZoneId,
    public val fajr: ZonedDateTime,
    public val dhuhr: ZonedDateTime,
    public val asr: ZonedDateTime,
    public val maghrib: ZonedDateTime,
    public val isha: ZonedDateTime,
) {
    /** The time of [prayer]. */
    public operator fun get(prayer: Prayer): ZonedDateTime = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    /** The first prayer after [at], or null once isha has passed. This day only. */
    @JvmOverloads
    public fun next(at: Instant = Instant.now()): Prayer? =
        Prayer.entries.firstOrNull { get(it).toInstant().isAfter(at) }

    /** How long from [at] until [next], or null once isha has passed. */
    @JvmOverloads
    public fun timeUntilNext(at: Instant = Instant.now()): Duration? =
        next(at)?.let { Duration.between(at, get(it).toInstant()) }

    override fun toString(): String =
        "PrayerTimes(date=$date, latitude=$latitude, longitude=$longitude, zone=$zone, " +
            "fajr=$fajr, dhuhr=$dhuhr, asr=$asr, maghrib=$maghrib, isha=$isha)"

    public companion object {
        /**
         * Prayer times for [date] at the given location.
         *
         * [zone] is the zone of the location asked about, not the device's.
         * A fixed offset such as `ZoneOffset.ofHours(7)` works too. The C
         * library takes one offset per day, so the zone's offset at local noon
         * on [date] is used for the whole day.
         *
         * @throws IllegalArgumentException for a latitude outside -90 to 90 or a
         *   longitude outside -180 to 180, or either not finite.
         * @throws PrayerTimesUnavailableException when any prayer has no time.
         */
        @JvmStatic
        @JvmOverloads
        public fun calculate(
            date: LocalDate,
            latitude: Double,
            longitude: Double,
            zone: ZoneId,
            parameters: CalculationParameters = CalculationMethod.MWL.parameters,
        ): PrayerTimes {
            require(latitude.isFinite() && latitude in -90.0..90.0) {
                "latitude must be a finite value between -90 and 90 degrees, was $latitude"
            }
            require(longitude.isFinite() && longitude in -180.0..180.0) {
                "longitude must be a finite value between -180 and 180 degrees, was $longitude"
            }

            val offset = zone.rules.getOffset(date.atTime(LocalTime.NOON))
            val (ishaAngle, ishaInterval) = when (val isha = parameters.isha) {
                is Isha.Angle -> isha.degrees to 0
                is Isha.AfterMaghrib -> 0.0 to isha.minutes
            }
            val hours = Native.calculate(
                date.year, date.monthValue, date.dayOfMonth,
                latitude, longitude, offset.totalSeconds / 3600.0,
                parameters.fajrAngle, ishaAngle, ishaInterval,
                parameters.maghribDelayMinutes, parameters.asrSchool.shadowFactor,
                parameters.ihtiyatMinutes, parameters.highLatitudeRule.cValue,
                parameters.highLatitudeReferenceLatitude,
            )

            val unavailable = Prayer.entries.filter { !hours[it.ordinal].isFinite() }
            if (unavailable.isNotEmpty()) {
                throw PrayerTimesUnavailableException(unavailable, date, latitude, longitude)
            }

            val midnight = date.atStartOfDay().atOffset(offset)
            fun at(prayer: Prayer): ZonedDateTime =
                midnight.plus(minutesFrom(hours[prayer.ordinal])).atZoneSameInstant(zone)

            return PrayerTimes(
                date, latitude, longitude, zone,
                at(Prayer.FAJR), at(Prayer.DHUHR), at(Prayer.ASR), at(Prayer.MAGHRIB), at(Prayer.ISHA),
            )
        }

        /**
         * Prayer times for today at the given location, where "today" is the
         * civil date in [zone] according to [clock], not on the device.
         */
        @JvmStatic
        @JvmOverloads
        public fun today(
            latitude: Double,
            longitude: Double,
            zone: ZoneId,
            parameters: CalculationParameters = CalculationMethod.MWL.parameters,
            clock: Clock = Clock.systemUTC(),
        ): PrayerTimes = calculate(
            clock.instant().atZone(zone).toLocalDate(),
            latitude, longitude, zone, parameters,
        )
    }
}

/**
 * Decimal hours to whole minutes the way `format_time_hm` rounds: whole hours,
 * then the remaining minutes rounded up.
 *
 * C's `hours %= 24` is deliberately not reproduced. The returned duration is
 * added to local midnight, so an hour at or above 24 rolls into the next day
 * and one below 0 into the previous day, which is the only place that offset
 * is carried.
 */
internal fun minutesFrom(hours: Double): Duration {
    val whole = floor(hours)
    val minutes = ceil((hours - whole) * 60.0)
    return Duration.ofMinutes(whole.toLong() * 60 + minutes.toLong())
}
