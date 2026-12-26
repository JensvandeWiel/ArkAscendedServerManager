package eu.wynq.arkascendedservermanager.verification

import kotlinx.coroutines.runBlocking
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Runs controlled V3 behavior probes over the QA probe RCON connection.
 *
 * Reads a manifest of baseline/mutation/invoke cases, invokes return-value hooks,
 * restores all mutated fields, evaluates expected-vs-observed behavior and writes a
 * sanitized JSON artifact.
 */
fun main(args: Array<String>) {
    var host = "127.0.0.1"
    var port = 27020
    var password = System.getenv("AASM_PROBE_PASSWORD").orEmpty()
    var nonce = System.getenv("AASM_VERIFY_PROBE_NONCE").orEmpty()
    var manifest = "tools/verification/v3/probes.json"
    var out = "tools/verification/evidence/ark-102.5-v3-probes.json"
    var arkVersion = "102.5"
    var asaApiVersion = "2.11"
    var collectedAt = "2026-12-17"
    var index = 0
    while (index < args.size) {
        when (val arg = args[index]) {
            "--host" -> host = args.getOrNull(++index) ?: error("--host needs a value")
            "--port" -> port = args.getOrNull(++index)?.toIntOrNull() ?: error("--port needs an integer")
            "--password" -> password = args.getOrNull(++index) ?: error("--password needs a value")
            "--nonce" -> nonce = args.getOrNull(++index) ?: error("--nonce needs a value")
            "--manifest" -> manifest = args.getOrNull(++index) ?: error("--manifest needs a value")
            "--out" -> out = args.getOrNull(++index) ?: error("--out needs a value")
            "--ark-version" -> arkVersion = args.getOrNull(++index) ?: error("--ark-version needs a value")
            "--asa-api-version" -> asaApiVersion = args.getOrNull(++index) ?: error("--asa-api-version needs a value")
            "--collected-at" -> collectedAt = args.getOrNull(++index) ?: error("--collected-at needs a value")
            else -> error("unknown argument: $arg")
        }
        index++
    }
    if (nonce.isBlank()) error("--nonce or AASM_VERIFY_PROBE_NONCE is required")
    if (password.isBlank()) error("AASM_PROBE_PASSWORD or --password is required")

    val manifestPath = Path.of(manifest)
    require(Files.isRegularFile(manifestPath)) { "V3 probe manifest not found: $manifestPath" }
    val cases = V3ProbeManifest.parse(manifestPath)
    val client = SettingsProbeClient(SettingsProbeConfig(host = host, port = port, password = password, nonce = nonce))
    val results = runBlocking { Phase3V3Runner(client).run(cases) }
    val artifact =
        V3ProbeReport.render(
            results = results,
            arkVersion = arkVersion,
            asaApiVersion = asaApiVersion,
            collectedAt = collectedAt,
            manifestPath = manifest.replace('\\', '/'),
        )
    val outPath = Path.of(out)
    outPath.toAbsolutePath().parent?.let { Files.createDirectories(it) }
    Files.writeString(outPath, artifact, StandardCharsets.UTF_8)
    results.forEach { result ->
        val detail =
            when (result.verdict) {
                "pass" -> "baseline=${result.baselineReturn} mutated=${result.mutatedReturn} ratio=${result.ratio}"
                "fail" -> "baseline=${result.baselineReturn} mutated=${result.mutatedReturn} ratio=${result.ratio}"
                else -> result.error.orEmpty()
            }
        println("${result.verdict.uppercase()} ${result.case.id} (${result.case.family}): $detail")
    }
    println(
        "V3 probes: ${results.count { it.verdict == "pass" }}/${results.size} pass, " +
            "${results.count { it.verdict == "fail" }} fail, " +
            "${results.count { it.verdict == "inconclusive" }} inconclusive -> $outPath",
    )
    if (results.any { it.verdict != "pass" || !it.restored }) {
        kotlin.system.exitProcess(1)
    }
}
