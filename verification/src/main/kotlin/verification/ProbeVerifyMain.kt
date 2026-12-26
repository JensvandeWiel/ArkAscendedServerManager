package eu.wynq.arkascendedservermanager.verification

import kotlinx.coroutines.runBlocking
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * Automated first-slice V1 verification:
 *
 *   AASM_PROBE_PASSWORD=... AASM_VERIFY_PROBE_NONCE=... \
 *   java ... ProbeVerifyMainKt --server-dir C:\ark --port 27020
 *
 * Reads GameUserSettings.ini / Game.ini from the server installation, requests a probe dump
 * over RCON, compares mapped values, prints a report and exits non-zero on any mismatch.
 */
fun main(args: Array<String>) {
    var host = "127.0.0.1"
    var port = 27020
    var password = System.getenv("AASM_PROBE_PASSWORD").orEmpty()
    var nonce = System.getenv("AASM_VERIFY_PROBE_NONCE").orEmpty()
    var serverDir: String? = null
    var index = 0
    while (index < args.size) {
        when (val arg = args[index]) {
            "--host" -> host = args.getOrNull(++index) ?: error("--host needs a value")
            "--port" -> port = args.getOrNull(++index)?.toIntOrNull() ?: error("--port needs an integer")
            "--password" -> password = args.getOrNull(++index) ?: error("--password needs a value")
            "--nonce" -> nonce = args.getOrNull(++index) ?: error("--nonce needs a value")
            "--server-dir" -> serverDir = args.getOrNull(++index) ?: error("--server-dir needs a value")
            else -> error("unknown argument: $arg")
        }
        index++
    }
    val installationDir = Path.of(serverDir ?: error("--server-dir is required"))
    if (nonce.isBlank()) error("--nonce or AASM_VERIFY_PROBE_NONCE is required")
    if (password.isBlank()) error("AASM_PROBE_PASSWORD or --password is required")

    val config = SettingsProbeConfig(host = host, port = port, password = password, nonce = nonce)
    val report =
        runBlocking {
            SettingsProbeRunner.verifyLive(config, installationDir)
        }
    println(report.render())
    if (!report.passed) exitProcess(1)
}
