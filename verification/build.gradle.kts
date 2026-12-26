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
    implementation(project(":core"))
    implementation(libs.kotlin.reflect)
    implementation(libs.inisaur)
    implementation(libs.serialization.json)
    implementation(libs.kotlinx.coroutinesCore)
    testImplementation(libs.kotlin.test)
}

tasks.register<JavaExec>("generateVerificationMatrix") {
    group = "verification"
    description = "Regenerate docs/settings-verification-matrix.csv and .md from the Kotlin models."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.GenerateVerificationMatrixKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("generatePhase3Backlog") {
    group = "verification"
    description =
        "Regenerate docs/settings-verification-phase3-backlog.csv and .md from the static verification matrix."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.Phase3BacklogKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("generatePhase3Triage") {
    group = "verification"
    description =
        "Regenerate docs/settings-verification-p0-triage.csv and .md from the matrix and live discovery snapshot."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.Phase3TriageKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("generatePhase3Closures") {
    group = "verification"
    description = "Regenerate Phase 3 closure artifacts and manual-client/external-service checklists from the matrix."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.Phase3ClosuresKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("extractPhase3Evidence") {
    group = "verification"
    description =
        "Extract sanitized Phase 3 hook evidence JSON from a live probe JSONL file. Pass -PprobeLog=<probe.jsonl>."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.ExtractPhase3EvidenceKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val probeLog = providers.gradleProperty("probeLog").orElse("").get()
    val manifest = providers.gradleProperty("probeManifest").orElse("tools/verification/hooks/phase3.json").get()
    val out =
        providers
            .gradleProperty(
                "probeEvidenceOut",
            ).orElse("tools/verification/evidence/ark-102.5-phase3-hooks.json")
            .get()
    args("--probe-log", probeLog, "--manifest", manifest, "--out", out)
}

tasks.register<JavaExec>("generatePhase3Evidence") {
    group = "verification"
    description = "Regenerate docs/settings-verification-phase3-evidence.csv and .md from committed evidence artifacts."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.Phase3EvidenceKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("runPhase3V3Probes") {
    group = "verification"
    description =
        "Run controlled V3 behavior probes over RCON. Password from AASM_PROBE_PASSWORD; nonce from AASM_VERIFY_PROBE_NONCE or -PprobeNonce."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.RunPhase3V3ProbesMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val host = providers.gradleProperty("probeHost").orElse("127.0.0.1")
    val port = providers.gradleProperty("probePort").orElse("27020")
    val nonce =
        providers
            .gradleProperty(
                "probeNonce",
            ).orElse(providers.environmentVariable("AASM_VERIFY_PROBE_NONCE").orElse(""))
    val manifest = providers.gradleProperty("v3Manifest").orElse("tools/verification/v3/probes.json")
    val out = providers.gradleProperty("v3Out").orElse("tools/verification/evidence/ark-102.5-v3-probes.json")
    args(
        "--host",
        host.get(),
        "--port",
        port.get(),
        "--nonce",
        nonce.get(),
        "--manifest",
        manifest.get(),
        "--out",
        out.get(),
    )
}

tasks.register<JavaExec>("probeCommand") {
    group = "verification"
    description =
        "Run the QA verification probe over RCON. Password comes from AASM_PROBE_PASSWORD; nonce from AASM_VERIFY_PROBE_NONCE or -PprobeNonce."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.ProbeClientMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val host = providers.gradleProperty("probeHost").orElse("127.0.0.1")
    val port = providers.gradleProperty("probePort").orElse("27020")
    val nonce =
        providers
            .gradleProperty(
                "probeNonce",
            ).orElse(providers.environmentVariable("AASM_VERIFY_PROBE_NONCE").orElse(""))
    val action = providers.gradleProperty("probeAction").orElse("dump")
    val extraArgs =
        providers
            .gradleProperty("probeArgs")
            .orElse("")
            .get()
            .split(" ")
            .filter { it.isNotBlank() }
    args(
        listOf(
            "--host",
            host.get(),
            "--port",
            port.get(),
            "--nonce",
            nonce.get(),
            action.get(),
        ) + extraArgs,
    )
}

tasks.register<JavaExec>("discoveryReport") {
    group = "verification"
    description =
        "Diff reflected runtime properties against the modelled options and wiki CSV. Pass -PreflectionFile=<probe.jsonl>."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.DiscoveryReportMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val reflectionFile = providers.gradleProperty("reflectionFile").orElse("").get()
    args("--reflection", reflectionFile, "--out-dir", rootProject.projectDir.resolve("docs").absolutePath)
}

tasks.register<JavaExec>("probeVerify") {
    group = "verification"
    description =
        "Verify loaded settings of a running server with the probe. Pass -PserverDir=...; password from AASM_PROBE_PASSWORD, nonce from AASM_VERIFY_PROBE_NONCE or -PprobeNonce."
    mainClass.set("eu.wynq.arkascendedservermanager.verification.ProbeVerifyMainKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    val host = providers.gradleProperty("probeHost").orElse("127.0.0.1")
    val port = providers.gradleProperty("probePort").orElse("27020")
    val nonce =
        providers
            .gradleProperty(
                "probeNonce",
            ).orElse(providers.environmentVariable("AASM_VERIFY_PROBE_NONCE").orElse(""))
    val serverDir = providers.gradleProperty("serverDir").orElse("")
    args(
        "--host",
        host.get(),
        "--port",
        port.get(),
        "--nonce",
        nonce.get(),
        "--server-dir",
        serverDir.get(),
    )
}
