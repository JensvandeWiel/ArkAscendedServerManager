package eu.wynq.arkascendedservermanager.verification

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import serialization.IniSerializer
import java.nio.file.Files
import java.nio.file.Path

data class ProbeVerificationReport(
    val checks: List<ProbeSnapshotVerifier.Check>,
) {
    val passed: Boolean get() = checks.isNotEmpty() && checks.all { it.passed }
    val failures: List<ProbeSnapshotVerifier.Check> get() = checks.filter { !it.passed }

    fun render(): String =
        buildString {
            checks.forEach { check ->
                val status = if (check.passed) "PASS" else "FAIL"
                appendLfLine(
                    "$status ${check.option} @${check.snapshotPath}: expected=${check.expected} actual=${check.actual}",
                )
                check.message?.let { appendLfLine("     $it") }
            }
            appendLfLine("summary: ${checks.size - failures.size}/${checks.size} checks passed")
        }
}

/**
 * Loads the expected INI models from a server installation directory and compares them with a
 * probe snapshot. This is the first automated V1 ("loaded") verification path.
 */
object SettingsProbeRunner {
    fun verifyFiles(
        installationDir: Path,
        snapshot: JsonObject,
    ): ProbeVerificationReport {
        val configDir =
            installationDir
                .resolve(
                    "ShooterGame",
                ).resolve("Saved")
                .resolve("Config")
                .resolve("WindowsServer")
        val gameUserSettingsPath = configDir.resolve("GameUserSettings.ini")
        val gamePath = configDir.resolve("Game.ini")
        require(Files.isRegularFile(gameUserSettingsPath)) { "GameUserSettings.ini not found at $gameUserSettingsPath" }
        require(Files.isRegularFile(gamePath)) { "Game.ini not found at $gamePath" }
        val gus = IniSerializer.deserialize<GameUserSettings>(Files.readString(gameUserSettingsPath))
        val game = IniSerializer.deserialize<Game>(Files.readString(gamePath))
        val checks = ProbeSnapshotVerifier.verify(snapshot, game.shooterGameMode, gus.serverSettings).toMutableList()

        val startupScriptPath = installationDir.resolve("ShooterGame/Binaries/Win64/startup.bat")
        if (Files.isRegularFile(startupScriptPath)) {
            val commandLine = snapshot["command_line"]?.jsonPrimitive?.contentOrNull
            if (commandLine == null) {
                checks +=
                    ProbeSnapshotVerifier.Check(
                        option = "command_line",
                        snapshotPath = "command_line",
                        expected = "running process command line",
                        actual = null,
                        passed = false,
                        message = "snapshot has no command_line value",
                    )
            } else {
                val settings = Settings.fromStartupScriptString(Files.readString(startupScriptPath))
                checks +=
                    LaunchArgumentVerifier.verify(
                        settings = settings,
                        commandLine = commandLine,
                        activeMods = gus.serverSettings.activeMods,
                    )
            }
        }
        return ProbeVerificationReport(checks)
    }

    suspend fun verifyLive(
        config: SettingsProbeConfig,
        installationDir: Path,
        client: SettingsProbeClient = SettingsProbeClient(config),
    ): ProbeVerificationReport = verifyFiles(installationDir, client.dump())
}
