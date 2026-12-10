import com.vanniktech.maven.publish.AndroidSingleVariantLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    id("com.android.library")
    id("com.vanniktech.maven.publish")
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

// The publish plugin uses GROUP only for the publication. Composite builds
// (includeBuild) match dependencies on project.group, so set it to the same
// value or a source checkout would not satisfy the published coordinate.
group = providers.gradleProperty("GROUP").get()

// Group and version come from GROUP and VERSION_NAME in gradle.properties.
// Signing reads signingInMemoryKey and signingInMemoryKeyPassword, and the
// upload reads mavenCentralUsername and mavenCentralPassword, all as Gradle
// properties, which CI passes as ORG_GRADLE_PROJECT_* environment variables.
mavenPublishing {
    configure(
        AndroidSingleVariantLibrary(
            javadocJar = JavadocJar.Empty(),
            sourcesJar = SourcesJar.Sources(),
            variant = "release",
        ),
    )
    // A Central release can never be deleted, so the upload stops at a
    // deployment that a maintainer publishes by hand in the Central Portal.
    publishToMavenCentral(automaticRelease = false)
    signAllPublications()
    coordinates(artifactId = "prayertimes")

    pom {
        name.set("libmuslim prayertimes")
        description.set(
            "Kotlin bindings for libmuslim's prayertimes.h on Android: the five daily " +
                "prayer times for a date and location across 21 published calculation methods.",
        )
        url.set("https://github.com/muslimtify-org/libmuslim-kt")
        licenses {
            license {
                name.set("Apache-2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("rizukirr")
                name.set("rizuki")
                url.set("https://github.com/rizukirr")
            }
        }
        scm {
            url.set("https://github.com/muslimtify-org/libmuslim-kt")
            connection.set("scm:git:https://github.com/muslimtify-org/libmuslim-kt.git")
            developerConnection.set("scm:git:ssh://git@github.com/muslimtify-org/libmuslim-kt.git")
        }
    }
}
