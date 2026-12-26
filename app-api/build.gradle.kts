import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.serialization)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation(libs.serialization.json)
    implementation(libs.kotlin.reflect)
    implementation(libs.ktor.client.core)
    api(libs.inisaur)
    api(libs.semver)
    api(libs.kotlinx.coroutinesCore)
    testImplementation(libs.kotlin.test)
}
