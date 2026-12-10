package org.muslimtify.libmuslim.prayertimes

/** Which shadow length marks the start of asr. */
public enum class AsrSchool(internal val shadowFactor: Int) {
    /** A shadow equal to the object's length. */
    STANDARD(1),

    /** A shadow twice the object's length. */
    HANAFI(2),
}

/**
 * What to do for fajr and isha when the Sun never reaches the method's angle.
 *
 * Every rule except [NEAREST_LATITUDE] is measured in units of the night
 * between sunset and sunrise, so none of them can answer inside the polar
 * circle. [CalculationParameters.highLatitudeReferenceLatitude] covers that.
 */
public enum class HighLatitudeRule(internal val cValue: Int) {
    /** No substitution. The time is unavailable. */
    NONE(0),

    /** Half the night. */
    MIDDLE_OF_NIGHT(1),

    /** One seventh of the night. */
    ONE_SEVENTH(2),

    /** The twilight angle divided by 60, as a fraction of the night. */
    ANGLE_BASED(3),

    /** The same fraction of the night as at the reference latitude. */
    NEAREST_LATITUDE(4),
}

/** How isha is placed: by a depression angle, or a fixed interval after maghrib. */
public sealed interface Isha {
    /** When the Sun is [degrees] below the horizon. Must be above 0. */
    public data class Angle(val degrees: Double) : Isha

    /** A fixed number of [minutes] after maghrib. Must be above 0. */
    public data class AfterMaghrib(val minutes: Int) : Isha
}

/**
 * The parameter set a calculation runs with.
 *
 * Start from a published method and change what you need with [copy]:
 *
 *     CalculationMethod.KARACHI.parameters.copy(asrSchool = AsrSchool.HANAFI)
 *
 * or build one from scratch. Invalid values throw [IllegalArgumentException].
 *
 * @property highLatitudeReferenceLatitude the latitude the polar case borrows
 *   its night from, in degrees. 0 turns the polar fallback off, which leaves
 *   fajr and isha unavailable where there is no sunset or sunrise.
 */
public data class CalculationParameters(
    val fajrAngle: Double,
    val isha: Isha,
    val maghribDelayMinutes: Int = 0,
    val asrSchool: AsrSchool = AsrSchool.STANDARD,
    val ihtiyatMinutes: Int = 0,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
    val highLatitudeReferenceLatitude: Double = 45.0,
) {
    init {
        requireAngle(fajrAngle, "fajrAngle")
        when (isha) {
            // In C an isha angle of 0 means "use the interval", so 0 is refused
            // here rather than silently switching modes.
            is Isha.Angle -> {
                requireAngle(isha.degrees, "isha angle")
                require(isha.degrees > 0.0) {
                    "isha angle must be above 0, use Isha.AfterMaghrib for an interval"
                }
            }
            // In C an interval of 0 means "use the angle", so 0 is refused too.
            is Isha.AfterMaghrib -> require(isha.minutes > 0) {
                "isha interval must be above 0 minutes, was ${isha.minutes}"
            }
        }
        require(maghribDelayMinutes >= 0) {
            "maghribDelayMinutes must not be negative, was $maghribDelayMinutes"
        }
        require(ihtiyatMinutes >= 0) { "ihtiyatMinutes must not be negative, was $ihtiyatMinutes" }
        requireAngle(highLatitudeReferenceLatitude, "highLatitudeReferenceLatitude")
    }
}

private fun requireAngle(value: Double, name: String) {
    require(value.isFinite() && value in 0.0..90.0) {
        "$name must be a finite angle between 0 and 90 degrees, was $value"
    }
}
