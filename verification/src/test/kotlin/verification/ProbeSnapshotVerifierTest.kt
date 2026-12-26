package eu.wynq.arkascendedservermanager.verification

import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProbeSnapshotVerifierTest {
    @Test
    fun `matches a snapshot produced from the same model values`() {
        val game =
            ShooterGameMode(
                babyMatureSpeedMultiplier = 3.5f,
                eggHatchSpeedMultiplier = 2.25f,
                matingIntervalMultiplier = 0.5f,
                destroyTamesOverLevelClamp = 450,
                perLevelStatsMultiplierDinoWild = mapOf(0 to 2.5f),
                perLevelStatsMultiplierDinoTamed = mapOf(0 to 0.2f, 1 to 2.0f, 8 to 0.17f),
            )
        val settings =
            ServerSettings(
                overrideOfficialDifficulty = 5.0f,
                allowAnyoneBabyImprintCuddle = true,
            )
        val snapshot = snapshotFor(game, settings)

        val checks = ProbeSnapshotVerifier.verify(snapshot, game, settings)

        assertTrue(checks.isNotEmpty())
        assertTrue(checks.all { it.passed }, checks.filterNot { it.passed }.joinToString { it.message ?: it.option })
    }

    @Test
    fun `reports a mismatch when the loaded value differs from the fixture`() {
        val game = ShooterGameMode(babyMatureSpeedMultiplier = 3.5f)
        val settings = ServerSettings()
        val snapshot =
            Json
                .parseToJsonElement(
                    """
                    {
                      "game_mode": {
                        "BabyMatureSpeedMultiplier": 1.0,
                        "EggHatchSpeedMultiplier": 1.0,
                        "MatingIntervalMultiplier": 1.0,
                        "MatingSpeedMultiplier": 1.0,
                        "BabyFoodConsumptionSpeedMultiplier": 1.0,
                        "BabyImprintAmountMultiplier": 1.0,
                        "BabyImprintingStatScaleMultiplier": 1.0,
                        "BabyCuddleIntervalMultiplier": 1.0,
                        "BabyCuddleGracePeriodMultiplier": 1.0,
                        "BabyCuddleLoseImprintQualitySpeedMultiplier": 1.0,
                        "LayEggIntervalMultiplier": 1.0,
                        "DestroyTamesOverLevelClamp": 0,
                        "bUseDinoLevelUpAnimations": true,
                        "TamingSpeedMultiplier": 1.0,
                        "HarvestAmountMultiplier": 1.0,
                        "HarvestHealthMultiplier": 1.0,
                        "XPMultiplier": 1.0,
                        "ItemStackSizeMultiplier": 1.0,
                        "MaxTamedDinos": 5000.0,
                        "MaxPersonalTamedDinos": 0,
                        "MaxTamedDinos_SoftTameLimit": 5000,
                        "MaxTamedDinos_SoftTameLimit_CountdownForDeletionDuration": 604800,
                        "bEnableServerDestroyTamesAboveSoftTameLimit": false,
                        "bAllowAnyoneBabyImprintCuddle": false,
                        "bDisableImprintDinoBuff": false,
                        "OverrideOfficialDifficulty": 0.0
                      },
                      "game_state": {
                        "DayCycleSpeedScale": 1.0,
                        "DayTimeSpeedScale": 1.0,
                        "NightTimeSpeedScale": 1.0,
                        "OxygenSwimSpeedStatMultiplier": 1.0,
                        "EggHatchSpeedMultiplier": 1.0
                      }
                    }
                    """.trimIndent(),
                ).jsonObject

        val checks = ProbeSnapshotVerifier.verify(snapshot, game, settings)
        val mismatch = checks.single { !it.passed }
        assertEquals("BabyMatureSpeedMultiplier", mismatch.option)
        assertTrue(checks.count { it.passed } > 0)
    }

    @Test
    fun `reports missing game_mode object`() {
        val checks =
            ProbeSnapshotVerifier.verify(
                buildJsonObject { },
                ShooterGameMode(),
                ServerSettings(),
            )
        assertFalse(checks.single().passed)
    }
}
