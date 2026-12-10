/* Prints the raw C hours that the Kotlin tests derive their expected values
 * from. After bumping the vendored header, rebuild and rerun this, then update
 * any test whose comment quotes a value that moved.
 *
 *   mkdir -p build && gcc -std=c11 -Wall -Werror tools/oracle.c -lm -o build/oracle && ./build/oracle
 */
#define PRAYERTIMES_IMPLEMENTATION
#include "../prayertimes/src/main/cpp/prayertimes.h"

#include <stdio.h>

static void print(const char *label, int y, int m, int d, double lat,
                  double lon, double offset, const MethodParams *params) {
  struct PrayerTimes t = calculate_prayer_times(y, m, d, lat, lon, offset, params);
  printf("%-10s fajr=%.6f dhuhr=%.6f asr=%.6f maghrib=%.6f isha=%.6f\n", label,
         t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha);
}

int main(void) {
  print("jakarta", 2025, 11, 21, -6.2851291, 106.9814968, 7.0,
        method_params_get(CALC_KEMENAG));
  print("reykjavik", 2025, 4, 7, 64.15, -21.94, 0.0,
        method_params_get(CALC_MWL));
  print("alert", 2026, 9, 6, 82.50, -62.35, -5.0, method_params_get(CALC_MWL));

  MethodParams none = *method_params_get(CALC_MWL);
  none.high_lat_method = HIGHLAT_NONE;
  print("midsummer", 2026, 6, 21, 64.1466, -21.9426, 0.0, &none);
  return 0;
}
