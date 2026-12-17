import org.gradle.api.attributes.Usage
import org.gradle.api.tasks.Copy
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.internal.os.OperatingSystem
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.nativeplatform.OperatingSystemFamily
import eu.wynq.build.WriteOverseerChecksumTask

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.serialization)
}

fun operatingSystemFamilyName(): String = OperatingSystem.current().familyName

val overseerRuntime = configurations.create("overseerRuntime") {
    isCanBeConsumed = false
    isCanBeResolved = true
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage::class.java, Usage.NATIVE_RUNTIME))
        attribute(
            OperatingSystemFamily.OPERATING_SYSTEM_ATTRIBUTE,
            objects.named(OperatingSystemFamily::class.java, operatingSystemFamilyName())
        )
    }
}

val generatedOverseerResourceDir = layout.buildDirectory.dir("generated/resources/overseer")
val syncOverseerResource = tasks.register<Copy>("syncOverseerResource") {
    from(overseerRuntime)
    into(generatedOverseerResourceDir)
    rename("overseer.exe", "Overseer.exe")
}

val writeOverseerChecksum = tasks.register<WriteOverseerChecksumTask>("writeOverseerChecksum") {
    dependsOn(syncOverseerResource)
    executableFile.set(generatedOverseerResourceDir.map { it.file("Overseer.exe") })
    checksumFile.set(generatedOverseerResourceDir.map { it.file("Overseer.exe.sha256") })
}

tasks.named<ProcessResources>("processResources") {
    dependsOn(writeOverseerChecksum)
    from(generatedOverseerResourceDir) {
        into("overseer")
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

tasks.register<JavaExec>("generateVerificationMatrix") {
    group = "verification"
    description = "Regenerate docs/settings-verification-matrix.csv and .md from the Kotlin models."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.GenerateVerificationMatrixKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("generatePhase3Backlog") {
    group = "verification"
    description = "Regenerate docs/settings-verification-phase3-backlog.csv and .md from the static verification matrix."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.Phase3BacklogKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("generatePhase3Triage") {
    group = "verification"
    description = "Regenerate docs/settings-verification-p0-triage.csv and .md from the matrix and live discovery snapshot."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.Phase3TriageKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("generatePhase3Closures") {
    group = "verification"
    description = "Regenerate Phase 3 closure artifacts and manual-client/external-service checklists from the matrix."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.Phase3ClosuresKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("extractPhase3Evidence") {
    group = "verification"
    description = "Extract sanitized Phase 3 hook evidence JSON from a live probe JSONL file. Pass -PprobeLog=<probe.jsonl>."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.ExtractPhase3EvidenceKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val probeLog = providers.gradleProperty("probeLog").orElse("").get()
    val manifest = providers.gradleProperty("probeManifest").orElse("tools/verification/hooks/phase3.json").get()
    val out = providers.gradleProperty("probeEvidenceOut").orElse("tools/verification/evidence/ark-102.5-phase3-hooks.json").get()
    args("--probe-log", probeLog, "--manifest", manifest, "--out", out)
}

tasks.register<JavaExec>("generatePhase3Evidence") {
    group = "verification"
    description = "Regenerate docs/settings-verification-phase3-evidence.csv and .md from committed evidence artifacts."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.Phase3EvidenceKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("runPhase3V3Probes") {
    group = "verification"
    description = "Run controlled V3 behavior probes over RCON. Password from AASM_PROBE_PASSWORD; nonce from AASM_VERIFY_PROBE_NONCE or -PprobeNonce."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.RunPhase3V3ProbesMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val host = providers.gradleProperty("probeHost").orElse("127.0.0.1")
    val port = providers.gradleProperty("probePort").orElse("27020")
    val nonce = providers.gradleProperty("probeNonce").orElse(providers.environmentVariable("AASM_VERIFY_PROBE_NONCE").orElse(""))
    val manifest = providers.gradleProperty("v3Manifest").orElse("tools/verification/v3/probes.json")
    val out = providers.gradleProperty("v3Out").orElse("tools/verification/evidence/ark-102.5-v3-probes.json")
    args(
        "--host", host.get(),
        "--port", port.get(),
        "--nonce", nonce.get(),
        "--manifest", manifest.get(),
        "--out", out.get(),
    )
}

tasks.register<JavaExec>("probeCommand") {
    group = "verification"
    description = "Run the QA verification probe over RCON. Password comes from AASM_PROBE_PASSWORD; nonce from AASM_VERIFY_PROBE_NONCE or -PprobeNonce."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.ProbeClientMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val host = providers.gradleProperty("probeHost").orElse("127.0.0.1")
    val port = providers.gradleProperty("probePort").orElse("27020")
    val nonce = providers.gradleProperty("probeNonce").orElse(providers.environmentVariable("AASM_VERIFY_PROBE_NONCE").orElse(""))
    val action = providers.gradleProperty("probeAction").orElse("dump")
    val extraArgs = providers.gradleProperty("probeArgs").orElse("").get()
        .split(" ")
        .filter { it.isNotBlank() }
    args(
        listOf(
            "--host", host.get(),
            "--port", port.get(),
            "--nonce", nonce.get(),
            action.get(),
        ) + extraArgs,
    )
}

tasks.register<JavaExec>("discoveryReport") {
    group = "verification"
    description = "Diff reflected runtime properties against the modelled options and wiki CSV. Pass -PreflectionFile=<probe.jsonl>."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.DiscoveryReportMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val reflectionFile = providers.gradleProperty("reflectionFile").orElse("").get()
    args("--reflection", reflectionFile, "--out-dir", rootProject.projectDir.resolve("docs").absolutePath)
}

tasks.register<JavaExec>("probeVerify") {
    group = "verification"
    description = "Verify loaded settings of a running server with the probe. Pass -PserverDir=...; password from AASM_PROBE_PASSWORD, nonce from AASM_VERIFY_PROBE_NONCE or -PprobeNonce."
    mainClass.set("eu.wynq.arkascendedservermanager.core.verification.ProbeVerifyMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val host = providers.gradleProperty("probeHost").orElse("127.0.0.1")
    val port = providers.gradleProperty("probePort").orElse("27020")
    val nonce = providers.gradleProperty("probeNonce").orElse(providers.environmentVariable("AASM_VERIFY_PROBE_NONCE").orElse(""))
    val serverDir = providers.gradleProperty("serverDir").orElse("")
    args(
        "--host", host.get(),
        "--port", port.get(),
        "--nonce", nonce.get(),
        "--server-dir", serverDir.get(),
    )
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
    implementation(libs.inisaur)
    add("overseerRuntime", project(":overseer"))
}
