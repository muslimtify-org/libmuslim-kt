plugins {
    id("com.android.library")
}

android {
    namespace = "org.muslimtify.libmuslim.prayertimes"
    compileSdk = 36
    ndkVersion = "28.2.13676358"

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

// The JVM unit tests load the same shim, built for the host by the system
// CMake against the running JDK's JNI headers.
val hostJniDir = layout.buildDirectory.dir("host-jni")

val buildHostJni by tasks.registering(Exec::class) {
    val source = file("src/main/cpp")
    val output = hostJniDir.get().asFile
    inputs.dir(source)
    outputs.dir(output)
    commandLine(
        "sh", "-c",
        "cmake -S '$source' -B '$output' -DCMAKE_BUILD_TYPE=Release && cmake --build '$output'",
    )
}

tasks.withType<Test>().configureEach {
    dependsOn(buildHostJni)
    systemProperty("java.library.path", hostJniDir.get().asFile.absolutePath)
}
