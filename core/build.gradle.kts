import eu.wynq.build.WriteOverseerChecksumTask
import org.gradle.api.attributes.Usage
import org.gradle.api.tasks.Copy
import org.gradle.internal.os.OperatingSystem
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.nativeplatform.OperatingSystemFamily

plugins {
    `java-library`
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.serialization)
}

fun operatingSystemFamilyName(): String = OperatingSystem.current().familyName

val overseerRuntime =
    configurations.create("overseerRuntime") {
        isCanBeConsumed = false
        isCanBeResolved = true
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage::class.java, Usage.NATIVE_RUNTIME))
            attribute(
                OperatingSystemFamily.OPERATING_SYSTEM_ATTRIBUTE,
                objects.named(OperatingSystemFamily::class.java, operatingSystemFamilyName()),
            )
        }
    }

val generatedOverseerResourceDir = layout.buildDirectory.dir("generated/resources/overseer")
val syncOverseerResource =
    tasks.register<Copy>("syncOverseerResource") {
        from(overseerRuntime)
        into(generatedOverseerResourceDir)
        rename("overseer.exe", "Overseer.exe")
    }

val writeOverseerChecksum =
    tasks.register<WriteOverseerChecksumTask>("writeOverseerChecksum") {
        dependsOn(syncOverseerResource)
        executableFile.set(generatedOverseerResourceDir.map { it.file("Overseer.exe") })
        checksumFile.set(generatedOverseerResourceDir.map { it.file("Overseer.exe.sha256") })
    }

val hasAsaApiLib =
    OperatingSystem.current().isWindows &&
        rootProject.file("plugins/ServerAPI/out_lib/AsaApi.lib").isFile

val cmakeConfig = providers.gradleProperty("cmakeConfig").getOrElse("Release")
val generatedAasmRconResourceDir = layout.buildDirectory.dir("generated/resources/aasm-rcon-plugin")
val syncAasmRconPluginResource =
    tasks.register<Copy>("syncAasmRconPluginResource") {
        if (hasAsaApiLib) {
            dependsOn(":plugins:buildPlugin")
            from(rootProject.layout.projectDirectory.dir("plugins/build/cmake/$cmakeConfig")) {
                include("AasmRcon.dll", "PluginInfo.json")
            }
        }
        into(generatedAasmRconResourceDir)
    }

tasks.named<ProcessResources>("processResources") {
    dependsOn(writeOverseerChecksum)
    from(generatedOverseerResourceDir) {
        into("overseer")
    }
    if (hasAsaApiLib) {
        dependsOn(syncAasmRconPluginResource)
        from(generatedAasmRconResourceDir) {
            into("plugins/AasmRcon")
        }
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation(libs.kotlin.reflect)
    implementation(libs.kotlinLogging)
    implementation(libs.slf4jApi)
    implementation(libs.logbackClassic)
    implementation(libs.logbackCore)
    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)
    implementation(libs.exposed.dao)
    implementation(libs.nomenEstOmen)
    implementation(libs.h2)
    implementation(libs.flyway.core)
    implementation(libs.steamCmd)
    implementation(project(":core-native"))
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.contentNegotiation)
    implementation(libs.ktor.serialization.kotlinxJson)
    implementation(libs.semver)
    implementation(libs.exposed.json)
    implementation(libs.serialization.json)
    implementation(libs.kotlinx.coroutinesCore)
    implementation(libs.oshi)
    implementation(libs.jna.jpms)
    implementation(libs.jna.platform.jpms)
    testImplementation(libs.kotlin.test)
    api(libs.inisaur)
    api(project(":app-api"))
    add("overseerRuntime", project(":overseer"))
}
