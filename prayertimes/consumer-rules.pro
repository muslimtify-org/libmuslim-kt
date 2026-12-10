# JNI resolves native methods by class and method name, so neither may be
# renamed in an app that shrinks with R8.
-keepclasseswithmembernames class org.muslimtify.libmuslim.prayertimes.Native {
    native <methods>;
}
