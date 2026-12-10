package org.muslimtify.libmuslim.prayertimes

/**
 * The JNI surface of `prayertimes_jni.c`. Only primitives and arrays cross it,
 * so no C struct layout is mirrored on this side.
 */
internal object Native {
    init {
        System.loadLibrary("muslim_jni")
    }

    /** The five C hours in [Prayer] order, untouched: NaN and values outside 0 to 24 included. */
    external fun calculate(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        offsetHours: Double,
        fajrAngle: Double,
        ishaAngle: Double,
        ishaInterval: Int,
        maghribInterval: Int,
        asrShadow: Int,
        ihtiyat: Int,
        highLatMethod: Int,
        highLatRef: Double,
    ): DoubleArray

    /**
     * `[fajrAngle, ishaAngle, ishaInterval, maghribInterval, asrShadow,
     * ihtiyat, highLatMethod, highLatRef]`, or null for an unknown method.
     */
    external fun methodParams(method: Int): DoubleArray?

    /** `[key, displayName]`, or null for an unknown method. */
    external fun methodStrings(method: Int): Array<String>?

    /** C's `CALC_CUSTOM`, which is also the number of published methods. */
    external fun customMethodIndex(): Int
}
