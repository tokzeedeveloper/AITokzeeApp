// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.jetbrains.kotlin.android) apply false
    alias(libs.plugins.google.gms.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.firebase.perf) apply false
    alias(libs.plugins.org.jetbrains.kotlin.kapt) apply false
    id("com.google.firebase.appdistribution") version "5.0.0" apply false
    id("com.diffplug.spotless") version "6.19.0" apply false
    id("com.bugsnag.gradle") version "0.+" apply false
}

subprojects {
    apply(plugin = "com.diffplug.spotless")
    configure<com.diffplug.gradle.spotless.SpotlessExtension> {
        kotlin {
            target("**/*.kt")
            ktfmt("0.51").googleStyle()
        }

        kotlinGradle {
            target("*.gradle.kts")
            ktfmt("0.51").googleStyle()
        }
    }
}