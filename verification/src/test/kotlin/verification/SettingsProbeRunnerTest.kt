package eu.wynq.arkascendedservermanager.verification

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import serialization.IniSerializer
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsProbeRunnerTest {
    @Test
    fun `verifies INI files in an installation directory against a snapshot`() {
        val temp = Files.createTempDirectory("aasm-probe-runner")
        try {
            val configDir = temp.resolve("ShooterGame/Saved/Config/WindowsServer")
            Files.createDirectories(configDir)
            val game =
                Game(
                    shooterGameMode =
                        ShooterGameMode(
                            babyMatureSpeedMultiplier = 3.5f,
                            eggHatchSpeedMultiplier = 2.25f,
                            destroyTamesOverLevelClamp = 450,
                            perLevelStatsMultiplierDinoWild = mapOf(0 to 2.5f),
                        ),
                )
            val gus =
                GameUserSettings(
                    serverSettings =
                        ServerSettings(
                            overrideOfficialDifficulty = 5.0f,
                            maxTamedDinos = 3500,
                            allowAnyoneBabyImprintCuddle = true,
                        ),
                )
            Files.writeString(configDir.resolve("Game.ini"), IniSerializer.serialize(game))
            Files.writeString(configDir.resolve("GameUserSettings.ini"), IniSerializer.serialize(gus))

            val snapshot = snapshotFor(game.shooterGameMode, gus.serverSettings)
            val report = SettingsProbeRunner.verifyFiles(temp, snapshot)
            assertTrue(report.passed, report.failures.joinToString { it.message ?: it.option })

            val badSnapshot = Json.parseToJsonElement(snapshot.toString()).jsonObject
            val checks =
                ProbeSnapshotVerifier.verify(
                    badSnapshot,
                    game.shooterGameMode.copy(babyMatureSpeedMultiplier = 1.0f),
                    gus.serverSettings,
                )
            assertFalse(checks.all { it.passed })
            assertTrue(checks.any { !it.passed && it.option == "BabyMatureSpeedMultiplier" })
        } finally {
            temp.toFile().deleteRecursively()
        }
    }

    @Test
    fun `verifies launch options from startup script and process command line`() {
        val temp = Files.createTempDirectory("aasm-probe-runner-launch")
        try {
            val configDir = temp.resolve("ShooterGame/Saved/Config/WindowsServer")
            val binaryDir = temp.resolve("ShooterGame/Binaries/Win64")
            Files.createDirectories(configDir)
            Files.createDirectories(binaryDir)
            val game = Game()
            val gus = GameUserSettings()
            Files.writeString(configDir.resolve("Game.ini"), IniSerializer.serialize(game))
            Files.writeString(configDir.resolve("GameUserSettings.ini"), IniSerializer.serialize(gus))

            val settings =
                Settings(
                    administration = Administration(adminPassword = "secret-value", activeEvent = "Easter"),
                    options = Options(serverGameLog = true),
                )
            val arguments = settings.toStartupScriptArguments() + "-mods="
            Files.writeString(
                binaryDir.resolve("startup.bat"),
                "start \"Test\" \"C:\\Ark\\ShooterGame\\Binaries\\Win64\\Overseer.exe\" " +
                    arguments.joinToString(" "),
            )
            val actualCommandLine =
                "C:\\Ark\\ShooterGame\\Binaries\\Win64\\AsaApiLoader.exe " +
                    arguments.joinToString(" ").replace("ServerAdminPassword=secret-value", "ServerAdminPassword=***")
            val snapshot = snapshotFor(game.shooterGameMode, gus.serverSettings, actualCommandLine)

            val report = SettingsProbeRunner.verifyFiles(temp, snapshot)
            assertTrue(report.passed, report.failures.joinToString { it.message ?: it.option })
            assertTrue(
                report.checks.any { it.option == "ActiveEvent" && it.snapshotPath == "command_line.-ActiveEvent" },
            )
            assertTrue(report.checks.any { it.option == "ActiveMods" })
            assertFalse(report.render().contains("secret-value"))
        } finally {
            temp.toFile().deleteRecursively()
        }
    }
}
