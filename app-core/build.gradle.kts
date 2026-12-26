import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    `java-library`
    alias(libs.plugins.kotlinJvm)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    api(project(":app-api"))
    implementation(project(":core"))
    implementation(libs.steamCmd)
    implementation(libs.kotlinx.coroutinesCore)
    implementation(libs.kotlinLogging)
    implementation(libs.serialization.json)
    implementation(libs.semver)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.konsist)
}
