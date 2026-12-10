package org.muslimtify.libmuslim.prayertimes

/**
 * A published prayer-time calculation method, in the order of C's `CalcMethod`.
 *
 * C's `CALC_CUSTOM` has no entry here. A method of your own is a
 * [CalculationParameters] built directly.
 */
public enum class CalculationMethod {
    MWL,
    MAKKAH,
    ISNA,
    EGYPT,
    KARACHI,
    TURKEY,
    SINGAPORE,
    JAKIM,
    KEMENAG,
    FRANCE,
    RUSSIA,
    DUBAI,
    QATAR,
    KUWAIT,
    JORDAN,
    GULF,
    TUNISIA,
    ALGERIA,
    MOROCCO,
    PORTUGAL,
    MOONSIGHTING;

    /** The method's short key, for example `kemenag`. Read from the C table. */
    public val key: String get() = strings()[0]

    /** The authority's own name, for example `KEMENAG, Indonesia`. Read from the C table. */
    public val displayName: String get() = strings()[1]

    /**
     * The method's published parameters, read from the C table. Change any of
     * them with [CalculationParameters.copy].
     */
    public val parameters: CalculationParameters
        get() {
            val v = checkNotNull(Native.methodParams(ordinal)) {
                "the C method table has no entry for $name, so the Kotlin enum and the compiled library are out of step"
            }
            val ishaInterval = v[2].toInt()
            return CalculationParameters(
                fajrAngle = v[0],
                // C: an isha angle of 0 means the interval applies.
                isha = if (ishaInterval > 0) Isha.AfterMaghrib(ishaInterval) else Isha.Angle(v[1]),
                maghribDelayMinutes = v[3].toInt(),
                asrSchool = AsrSchool.entries.first { it.shadowFactor == v[4].toInt() },
                ihtiyatMinutes = v[5].toInt(),
                highLatitudeRule = HighLatitudeRule.entries.first { it.cValue == v[6].toInt() },
                highLatitudeReferenceLatitude = v[7],
            )
        }

    private fun strings(): Array<String> = checkNotNull(Native.methodStrings(ordinal)) {
        "the C method table has no entry for $name, so the Kotlin enum and the compiled library are out of step"
    }

    public companion object {
        /** The method whose [key] matches [key], ignoring ASCII case, or null. */
        @JvmStatic
        public fun fromKey(key: String): CalculationMethod? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}
