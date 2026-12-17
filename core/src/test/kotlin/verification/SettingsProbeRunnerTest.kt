package eu.wynq.arkascendedservermanager.core.verification

import eu.wynq.arkascendedservermanager.core.ini.Game
import eu.wynq.arkascendedservermanager.core.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.core.ini.ServerSettings
import eu.wynq.arkascendedservermanager.core.ini.ShooterGameMode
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
            val game = Game(
                shooterGameMode = ShooterGameMode(
                    babyMatureSpeedMultiplier = 3.5f,
                    eggHatchSpeedMultiplier = 2.25f,
                    destroyTamesOverLevelClamp = 450,
                    perLevelStatsMultiplierDinoWild = mapOf(0 to 2.5f),
                ),
            )
            val gus = GameUserSettings(
                serverSettings = ServerSettings(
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
            val checks = ProbeSnapshotVerifier.verify(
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
}
