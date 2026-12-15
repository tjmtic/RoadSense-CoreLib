import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinSerialization)
    application
}

// The nightly public-data job: the only place in this repo that does I/O (HTTP downloads, files).
// Everything it computes comes from :core-lib, where it is pure and tested; this module fetches,
// calls the core, and writes the map files. Run it with `./gradlew :datajob:run --args="..."`.
kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(project(":core-lib"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlin.test)
}

application { mainClass.set("com.abyxcz.roadsense.datajob.MainKt") }
