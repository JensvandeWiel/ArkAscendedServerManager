package eu.wynq.arkascendedservermanager.verification

import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal fun snapshotFor(
    game: ShooterGameMode,
    settings: ServerSettings,
    commandLine: String? = null,
): JsonObject =
    buildJsonObject {
        if (commandLine != null) put("command_line", commandLine)
        put(
            "game_mode",
            buildJsonObject {
                put("MatingIntervalMultiplier", game.matingIntervalMultiplier)
                put("MatingSpeedMultiplier", game.matingSpeedMultiplier)
                put("EggHatchSpeedMultiplier", game.eggHatchSpeedMultiplier)
                put("BabyMatureSpeedMultiplier", game.babyMatureSpeedMultiplier)
                put("BabyFoodConsumptionSpeedMultiplier", game.babyFoodConsumptionSpeedMultiplier)
                put("BabyImprintAmountMultiplier", game.babyImprintAmountMultiplier)
                put("BabyImprintingStatScaleMultiplier", game.babyImprintingStatScaleMultiplier)
                put("BabyCuddleIntervalMultiplier", game.babyCuddleIntervalMultiplier)
                put("BabyCuddleGracePeriodMultiplier", game.babyCuddleGracePeriodMultiplier)
                put("BabyCuddleLoseImprintQualitySpeedMultiplier", game.babyCuddleLoseImprintQualitySpeedMultiplier)
                put("LayEggIntervalMultiplier", game.layEggIntervalMultiplier)
                put("DestroyTamesOverLevelClamp", game.destroyTamesOverLevelClamp)
                put("bUseDinoLevelUpAnimations", game.useDinoLevelUpAnimations)
                put("TamingSpeedMultiplier", settings.tamingSpeedMultiplier)
                put("HarvestAmountMultiplier", settings.harvestAmountMultiplier)
                put("HarvestHealthMultiplier", settings.harvestHealthMultiplier)
                put("XPMultiplier", settings.xpMultiplier)
                put("ItemStackSizeMultiplier", settings.itemStackSizeMultiplier)
                put("MaxTamedDinos", settings.maxTamedDinos.toFloat())
                put("MaxPersonalTamedDinos", settings.maxPersonalTamedDinos)
                put("MaxTamedDinos_SoftTameLimit", settings.maxTamedDinosSoftTameLimit)
                put(
                    "MaxTamedDinos_SoftTameLimit_CountdownForDeletionDuration",
                    settings.maxTamedDinosSoftTameLimitCountdownForDeletionDuration,
                )
                put("bEnableServerDestroyTamesAboveSoftTameLimit", settings.destroyTamesOverTheSoftTameLimit)
                put("bAllowAnyoneBabyImprintCuddle", settings.allowAnyoneBabyImprintCuddle)
                put("bDisableImprintDinoBuff", settings.disableImprintDinoBuff)
                put("OverrideOfficialDifficulty", settings.overrideOfficialDifficulty)
                put("PerLevelStatsMultiplier_Player", arrayJson(game.perLevelStatsMultiplierPlayer))
                put("PerLevelStatsMultiplier_DinoTamed", arrayJson(game.perLevelStatsMultiplierDinoTamed))
                put("PerLevelStatsMultiplier_DinoTamed_Add", arrayJson(game.perLevelStatsMultiplierDinoTamedAdd))
                put(
                    "PerLevelStatsMultiplier_DinoTamed_Affinity",
                    arrayJson(game.perLevelStatsMultiplierDinoTamedAffinity),
                )
                put("PerLevelStatsMultiplier_DinoWild", arrayJson(game.perLevelStatsMultiplierDinoWild))
            },
        )
        put(
            "game_state",
            buildJsonObject {
                put("DayCycleSpeedScale", settings.dayCycleSpeedScale)
                put("DayTimeSpeedScale", settings.dayTimeSpeedScale)
                put("NightTimeSpeedScale", settings.nightTimeSpeedScale)
                put("OxygenSwimSpeedStatMultiplier", settings.oxygenSwimSpeedStatMultiplier)
                put("EggHatchSpeedMultiplier", game.eggHatchSpeedMultiplier)
            },
        )
    }

private fun arrayJson(values: Map<Int, Float>?): JsonArray {
    val map = values.orEmpty()
    return buildJsonArray {
        for (index in 0 until 12) {
            add(JsonPrimitive(map[index]?.toDouble() ?: 0.0))
        }
    }
}
