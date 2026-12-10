# libmuslim-kt

Kotlin bindings for libmuslim's `prayertimes.h` on Android. The C is compiled by the NDK into the AAR, so there is nothing to download at run time. minSdk is 26.

## Installation

There is no published artifact yet. Either include the module from a checkout with `includeBuild`, or copy the `prayertimes` module into your project.

With `includeBuild`, the consumer project needs these two lines, each shown with the file it belongs in.

```kotlin
// settings.gradle.kts
includeBuild("path/to/libmuslim-kt")

// build.gradle.kts of your module
dependencies {
    implementation("libmuslim-kt:prayertimes")
}
```

The build compiles C, so the Android NDK 28.2.13676358 and CMake 3.22.1 must be installed through the SDK Manager.

## Usage

Prayer times for one civil day at one location.

```kotlin
val times = PrayerTimes.calculate(
    date = LocalDate.of(2025, 11, 21),
    latitude = -6.2851291,
    longitude = 106.9814968,
    zone = ZoneOffset.ofHours(7),
    parameters = CalculationMethod.KEMENAG.parameters,
)
times.fajr // 2025-11-21T04:05+07:00
```

From `PrayerTimesTest`, `matches the upstream worked example`.

`zone` is the zone of the location you ask about, not the device's. A fixed `ZoneOffset` works, and so does a named zone such as `ZoneId.of("Asia/Jakarta")`. The C library takes one offset per day, so the zone's offset at local noon is used for the whole day. Without `parameters` the method is MWL.

Every time is a `ZonedDateTime` in that zone, rounded up to a whole minute. `times[Prayer.ASR]` reads a prayer by name.

### Today and what is next

```kotlin
val times = PrayerTimes.today(-6.2851291, 106.9814968, ZoneOffset.ofHours(7))
times.next()            // the first prayer still ahead, or null once isha has passed
times.timeUntilNext()   // a Duration, or null
```

From `PrayerTimesTest`, `today is the civil date in the zone, not on the device`, `next is the first prayer still ahead, and null after isha` and `timeUntilNext measures to the next prayer`. Each takes an optional `at: Instant`, and `today` takes an optional `clock: Clock`, which is how the tests pin the time.

### Choosing and changing a method

```kotlin
for (method in CalculationMethod.entries) {
    println("${method.key}: ${method.displayName}")
}
val method = CalculationMethod.fromKey("kemenag") // null for an unknown key
val hanafi = CalculationMethod.KARACHI.parameters.copy(asrSchool = AsrSchool.HANAFI)
val padded = CalculationMethod.MWL.parameters.copy(ihtiyatMinutes = 10)
```

From `CalculationMethodTest`, `fromKey ignores case and rejects unknown keys`, and `CalculationParametersTest`, `the hanafi school moves asr later` and `ihtiyat shifts dhuhr by exactly that many minutes`.

There are 21 methods. The key, display name and every default come from the C table, so they cannot drift from the library.

### A method of your own

```kotlin
val custom = CalculationParameters(fajrAngle = 18.0, isha = Isha.AfterMaghrib(minutes = 90))
```

From `CalculationParametersTest`, `a custom interval puts isha that long after maghrib`.

`Isha.Angle(0.0)` is refused with an `IllegalArgumentException`. In C an isha angle of 0 means "use the interval instead", so accepting it would silently switch modes. Use `Isha.AfterMaghrib` for an interval. An interval of 0 minutes is refused for the same reason.

### High latitudes and days that roll over

Every method defaults to `HighLatitudeRule.ANGLE_BASED` with a reference latitude of 45, except `MOONSIGHTING`, which uses `ONE_SEVENTH` with 60. Where the Sun never reaches the twilight angle, the rule substitutes a time. `HighLatitudeRule.NONE` turns that off.

```kotlin
val noSubstitute = CalculationMethod.MWL.parameters.copy(highLatitudeRule = HighLatitudeRule.NONE)
try {
    PrayerTimes.calculate(LocalDate.of(2026, 6, 21), 64.1466, -21.9426, ZoneOffset.UTC, noSubstitute)
} catch (e: PrayerTimesUnavailableException) {
    e.prayers // [FAJR, ISHA]
}
```

From `PrayerTimesTest`, `a time with no solution throws and names the prayers`. The day is all or nothing, so no `PrayerTimes` is returned when any prayer has no time.

A time can fall on the previous or next day. Isha at Reykjavik on 7 April 2025 is 00:09 on 8 April, and fajr at Alert on 6 September 2026 is 23:22 on 5 September. The `ZonedDateTime` keeps that date, so never reduce a time to a clock time and then build a date from the date you asked for. Read the date from the time itself.

From `PrayerTimesTest`, `an hour at or above 24 rolls onto the next day` and `an hour below 0 rolls onto the previous day`.

## Building and testing

```sh
./gradlew :prayertimes:assembleRelease
./gradlew :prayertimes:testDebugUnitTest
```

The unit tests run the C on the host, so they need `cmake`, a C compiler and a JDK.

`tools/oracle.c` compiles the vendored `prayertimes.h` on the host and prints the reference values the tests quote. Rerun it to regenerate the expected values after a header bump.

## License

Apache License 2.0. See `LICENSE`.
