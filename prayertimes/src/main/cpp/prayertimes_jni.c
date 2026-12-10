/* JNI shim over prayertimes.h.
 *
 * Only primitives and arrays cross JNI. Kotlin never mirrors a C struct, so
 * the C compiler owns the layout of MethodParams and struct PrayerTimes, and
 * the only ABI surface left is the enum integers pinned below. */
#include <jni.h>

#define PRAYERTIMES_IMPLEMENTATION
#include "prayertimes.h"

/* CalculationMethod.kt relies on its ordinals matching these. */
_Static_assert(CALC_MWL == 0, "CALC_MWL");
_Static_assert(CALC_MAKKAH == 1, "CALC_MAKKAH");
_Static_assert(CALC_ISNA == 2, "CALC_ISNA");
_Static_assert(CALC_EGYPT == 3, "CALC_EGYPT");
_Static_assert(CALC_KARACHI == 4, "CALC_KARACHI");
_Static_assert(CALC_TURKEY == 5, "CALC_TURKEY");
_Static_assert(CALC_SINGAPORE == 6, "CALC_SINGAPORE");
_Static_assert(CALC_JAKIM == 7, "CALC_JAKIM");
_Static_assert(CALC_KEMENAG == 8, "CALC_KEMENAG");
_Static_assert(CALC_FRANCE == 9, "CALC_FRANCE");
_Static_assert(CALC_RUSSIA == 10, "CALC_RUSSIA");
_Static_assert(CALC_DUBAI == 11, "CALC_DUBAI");
_Static_assert(CALC_QATAR == 12, "CALC_QATAR");
_Static_assert(CALC_KUWAIT == 13, "CALC_KUWAIT");
_Static_assert(CALC_JORDAN == 14, "CALC_JORDAN");
_Static_assert(CALC_GULF == 15, "CALC_GULF");
_Static_assert(CALC_TUNISIA == 16, "CALC_TUNISIA");
_Static_assert(CALC_ALGERIA == 17, "CALC_ALGERIA");
_Static_assert(CALC_MOROCCO == 18, "CALC_MOROCCO");
_Static_assert(CALC_PORTUGAL == 19, "CALC_PORTUGAL");
_Static_assert(CALC_MOONSIGHTING == 20, "CALC_MOONSIGHTING");
_Static_assert(CALC_CUSTOM == 21, "CALC_CUSTOM");
_Static_assert(CALC_COUNT == 22, "CALC_COUNT");

/* AsrSchool.shadowFactor and HighLatitudeRule.cValue carry these values. */
_Static_assert(ASR_STANDARD == 1 && ASR_HANAFI == 2, "AsrSchool");
_Static_assert(HIGHLAT_NONE == 0 && HIGHLAT_MIDDLE_OF_NIGHT == 1 &&
                   HIGHLAT_ONE_SEVENTH == 2 && HIGHLAT_ANGLE_BASED == 3 &&
                   HIGHLAT_NEAREST_LATITUDE == 4,
               "HighLatMethod");

#define JNI_FN(name) Java_org_muslimtify_libmuslim_prayertimes_Native_##name

static jdoubleArray to_array(JNIEnv *env, const jdouble *values, jsize n) {
  jdoubleArray out = (*env)->NewDoubleArray(env, n);
  if (out != NULL) {
    (*env)->SetDoubleArrayRegion(env, out, 0, n, values);
  }
  return out;
}

JNIEXPORT jdoubleArray JNICALL JNI_FN(calculate)(
    JNIEnv *env, jobject self, jint year, jint month, jint day,
    jdouble latitude, jdouble longitude, jdouble offset_hours,
    jdouble fajr_angle, jdouble isha_angle, jint isha_interval,
    jint maghrib_interval, jint asr_shadow, jint ihtiyat,
    jint high_lat_method, jdouble high_lat_ref) {
  (void)self;
  MethodParams params = {0};
  /* name is never read by the calculation. A literal has static storage, so
   * no string lifetime crosses JNI. */
  params.name = "kotlin";
  params.fajr_angle = fajr_angle;
  params.isha_angle = isha_angle;
  params.isha_interval = isha_interval;
  params.maghrib_interval = maghrib_interval;
  params.asr_shadow = asr_shadow;
  params.midnight_mode = MIDNIGHT_STANDARD;
  params.ihtiyat = ihtiyat;
  params.high_lat_method = (HighLatMethod)high_lat_method;
  params.high_lat_ref = high_lat_ref;

  struct PrayerTimes t = calculate_prayer_times(
      year, month, day, latitude, longitude, offset_hours, &params);
  jdouble hours[5] = {t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha};
  return to_array(env, hours, 5);
}

/* [fajr_angle, isha_angle, isha_interval, maghrib_interval, asr_shadow,
 *  ihtiyat, high_lat_method, high_lat_ref], or null for an unknown method. */
JNIEXPORT jdoubleArray JNICALL JNI_FN(methodParams)(JNIEnv *env, jobject self,
                                                    jint method) {
  (void)self;
  if (method < 0 || method >= CALC_COUNT) {
    return NULL;
  }
  const MethodParams *p = method_params_get((CalcMethod)method);
  if (p == NULL) {
    return NULL;
  }
  jdouble values[8] = {p->fajr_angle,     p->isha_angle, p->isha_interval,
                       p->maghrib_interval, p->asr_shadow, p->ihtiyat,
                       p->high_lat_method, p->high_lat_ref};
  return to_array(env, values, 8);
}

/* [key, displayName], or null for an unknown method. */
JNIEXPORT jobjectArray JNICALL JNI_FN(methodStrings)(JNIEnv *env,
                                                     jobject self,
                                                     jint method) {
  (void)self;
  if (method < 0 || method >= CALC_COUNT) {
    return NULL;
  }
  const MethodParams *p = method_params_get((CalcMethod)method);
  if (p == NULL) {
    return NULL;
  }
  jclass string_class = (*env)->FindClass(env, "java/lang/String");
  if (string_class == NULL) {
    return NULL;
  }
  jobjectArray out = (*env)->NewObjectArray(env, 2, string_class, NULL);
  if (out == NULL) {
    return NULL;
  }
  jstring key = (*env)->NewStringUTF(env, method_to_string((CalcMethod)method));
  if (key == NULL) {
    return NULL;
  }
  (*env)->SetObjectArrayElement(env, out, 0, key);
  jstring name = (*env)->NewStringUTF(env, p->name);
  if (name == NULL) {
    return NULL;
  }
  (*env)->SetObjectArrayElement(env, out, 1, name);
  return out;
}

JNIEXPORT jint JNICALL JNI_FN(customMethodIndex)(JNIEnv *env, jobject self) {
  (void)env;
  (void)self;
  return CALC_CUSTOM;
}
