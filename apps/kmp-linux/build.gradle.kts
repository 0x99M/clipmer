import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose)
}

// Mirrors linux/package.json so the two builds can be compared like for like.
version = "3.4.2"

// ─── Build profile ──────────────────────────────────────────────────────────────
//
// The whole point of this module is that it can be run and installed next to the
// shipping Electron app without touching it. Everything that could collide is
// keyed off this one value: the config directory, the single-instance lock, the
// toggle FIFO, the desktop-wide hotkey binding name, the autostart entry and the
// package name.
//
// `dev` is the DEFAULT, deliberately. The failure we cannot accept is a stray
// run writing over ~/.config/clipmer/clipmer-data.json, so touching production
// paths has to be the thing you opt into, never the thing you forget to opt out
// of. See platform/Profile.kt for what each value actually resolves to.
val clipmerProfile: String = (findProperty("clipmer.profile") as String?) ?: "dev"

require(clipmerProfile in setOf("dev", "prod")) {
    "clipmer.profile must be 'dev' or 'prod', got '$clipmerProfile'"
}

val isProd = clipmerProfile == "prod"

/**
 * The launcher name, which jpackage takes from --name. It is also what the GNOME
 * paste helper checks: it walks /proc/<pid>/exe and requires the basename to be
 * exactly "clipmer", so a build called anything else cannot use auto-paste.
 *
 * Both profiles therefore use `clipmer`. They are kept apart by the install
 * prefix, which jpackage takes from --linux-package-name instead — so the dev
 * build lands as /opt/clipmer-dev/bin/clipmer and can never be confused with the
 * Electron build's /opt/Clipmer/clipmer.
 */
val launcherName = "clipmer"

/** The dpkg/rpm package name, which also decides the install prefix. */
val debPackageName = if (isProd) "clipmer" else "clipmer-dev"

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.coroutines.core)
            implementation(libs.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.coroutines.swing)
            implementation(libs.nativetray)
            implementation(libs.bouncycastle)
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

// ─── Packaging JDK ──────────────────────────────────────────────────────────────
//
// jpackage is what builds the .deb/.rpm, and it is NOT in every JDK. The
// JetBrains Runtime that ships with Android Studio — the only thing on this
// machine that can run Gradle — has no jpackage at all, because it is a runtime
// for running IntelliJ rather than a full JDK.
//
// So the compile/run JDK and the packaging JDK are allowed to differ. Gradle
// stays on whatever JAVA_HOME it was launched with; jpackage gets pointed at a
// JDK that actually has it.
val packagingJdk: String? =
    (findProperty("clipmer.jpackageHome") as String?)
        ?: System.getenv("CLIPMER_JPACKAGE_HOME")
        ?: listOf(
            "${System.getProperty("user.home")}/.jdks/openjdk-26.0.2.1",
        ).firstOrNull { File(it, "bin/jpackage").canExecute() }

compose.desktop {
    application {
        mainClass = "app.clipmer.MainKt"

        // Left unset when nothing with jpackage was found, so `run` and the tests
        // still work on a machine that cannot package.
        packagingJdk?.let { javaHome = it }

        // Passed to the packaged launcher so an installed build knows which
        // profile it is without the user having to set an env var.
        jvmArgs += listOf("-Dclipmer.profile=$clipmerProfile")

        // Headless-adjacent AWT bits still get initialised by Skia/Swing interop,
        // and the tray library talks D-Bus. Neither wants the headless flag.
        jvmArgs += listOf("-Djava.awt.headless=false")

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm)

            // Each profile is its own package, so installing one never replaces
            // another. Only `prod` claims the name `clipmer`.
            packageName = launcherName
            packageVersion = project.version.toString()
            description = if (isProd) {
                "Clipmer — clipboard manager"
            } else {
                "Clipmer (KMP dev build) — clipboard manager"
            }
            vendor = "Clipmer"
            copyright = "Clipmer"
            licenseFile.set(rootProject.file("../../LICENSE"))

            // Only what the app actually reaches for. jlink strips the rest, which
            // is most of the reason the artifact is a fraction of Electron's.
            modules(
                "java.base",
                "java.desktop",
                "java.logging",
                "java.management",
                "java.naming",
                "java.prefs",
                "jdk.crypto.ec",
                "jdk.unsupported",
            )

            linux {
                // Diverges from packageName above on purpose: launcher `clipmer`
                // (so the paste helper accepts it), package `clipmer-dev` (so
                // dpkg and /opt keep it separate from the real `clipmer`).
                packageName = debPackageName
                debMaintainer = "support@clipmer.app"
                appCategory = "Utility"
                menuGroup = "Utility"
                iconFile.set(project.file("src/jvmMain/resources/icon.png"))
                appRelease = "1"
            }
        }
    }
}

// Lets `./gradlew jvmTest -Pclipmer.compatDoc=<path>` point the production-data
// compatibility test at a real clipmer-data.json. Gradle does not forward -D to
// the test JVM, and the path has to be an input so changing it re-runs the task.
tasks.withType<Test>().configureEach {
    (findProperty("clipmer.compatDoc") as String?)?.let { systemProperty("clipmer.compatDoc", it) }
}

tasks.register("profileInfo") {
    group = "clipmer"
    description = "Print what this build profile touches, and whether auto-paste can work."
    doLast {
        val home = System.getProperty("user.home")
        val stateName = if (isProd) "clipmer" else "clipmer-dev"
        println("profile          : $clipmerProfile")
        println("config dir       : $home/.config/$stateName")
        println("launcher binary  : $launcherName")
        println("installs to      : /opt/$debPackageName/bin/$launcherName")
        println("package name     : $debPackageName")
        println("gsettings binding: $stateName-toggle")
        println("autostart entry  : $stateName.desktop")
        println("auto-paste       : usable once installed (launcher basename is 'clipmer')")
        println("gradle JDK       : ${System.getProperty("java.home")}")
        println("jpackage JDK     : ${packagingJdk ?: "NONE FOUND — packaging will fail"}")
        if (isProd) {
            println()
            println("WARNING: prod profile writes the SAME paths as the shipping Electron app.")
        }
    }
}
