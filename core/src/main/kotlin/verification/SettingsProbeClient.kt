package eu.wynq.arkascendedservermanager.core.verification

import eu.wynq.arkascendedservermanager.core.rcon.ArkRconClient
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class SettingsProbeConfig(
    val host: String = "127.0.0.1",
    val port: Int = 27020,
    val password: String,
    val nonce: String,
    val connectTimeoutSeconds: Long = 10,
    val readTimeoutMillis: Long = 5_000,
)

class SettingsProbeException(message: String, val response: JsonObject? = null) : RuntimeException(message)

/**
 * Kotlin client for the QA-only AsaApi verification probe (`aasm.probe` RCON command).
 */
class SettingsProbeClient(
    private val config: SettingsProbeConfig,
) {
    suspend fun ping(): JsonObject = command("ping")

    suspend fun dump(): JsonObject {
        val response = command("dump")
        return response["snapshot"]?.jsonObject
            ?: throw SettingsProbeException("probe dump response did not contain a snapshot", response)
    }

    private suspend fun command(action: String): JsonObject {
        require(config.password.isNotEmpty()) { "RCON password must not be empty" }
        require(config.nonce.isNotEmpty()) { "AASM_VERIFY_PROBE_NONCE must not be empty" }
        val config = ArkRconConfig(
            host = config.host,
            port = config.port,
            password = config.password,
            connectTimeout = config.connectTimeoutSeconds.seconds,
            readTimeout = config.readTimeoutMillis.milliseconds,
        )
        ArkRconClient(config).use { client ->
            client.connectAndAuthenticate()
            val response = client.execute("aasm.probe ${this.config.nonce} $action")
            val parsed = runCatching {
                Json.parseToJsonElement(response.output).jsonObject
            }.getOrElse { error ->
                throw SettingsProbeException("probe returned non-JSON response: ${response.output}", null)
            }
            if (parsed["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                val reason = parsed["error"]?.jsonPrimitive?.content ?: "probe rejected command"
                throw SettingsProbeException(reason, parsed)
            }
            return parsed
        }
    }
}

/**
 * Compares a probe snapshot with the expected values parsed from the AASM fixture models.
 * Initially covers the fields the probe exposes; the mapping expands with the plugin dump.
 */
object ProbeSnapshotVerifier {
    data class Check(
        val option: String,
        val snapshotPath: String,
        val expected: Any?,
        val actual: Any?,
        val passed: Boolean,
        val message: String? = null,
    )

    fun verify(
        snapshot: JsonObject,
        shooterGameMode: eu.wynq.arkascendedservermanager.core.ini.ShooterGameMode,
        serverSettings: eu.wynq.arkascendedservermanager.core.ini.ServerSettings,
        gameState: JsonObject? = snapshot["game_state"]?.jsonObject,
        tolerance: Double = 1e-4,
    ): List<Check> {
        val gameMode = snapshot["game_mode"]?.jsonObject ?: return listOf(
            Check("game_mode", "game_mode", null, null, false, "snapshot has no game_mode object")
        )
        val expectations = buildList {
            addAll(
                listOf(
                    "game_mode.MatingIntervalMultiplier" to (shooterGameMode.matingIntervalMultiplier as Any),
                    "game_mode.MatingSpeedMultiplier" to shooterGameMode.matingSpeedMultiplier,
                    "game_mode.EggHatchSpeedMultiplier" to shooterGameMode.eggHatchSpeedMultiplier,
                    "game_mode.BabyMatureSpeedMultiplier" to shooterGameMode.babyMatureSpeedMultiplier,
                    "game_mode.BabyFoodConsumptionSpeedMultiplier" to shooterGameMode.babyFoodConsumptionSpeedMultiplier,
                    "game_mode.BabyImprintAmountMultiplier" to shooterGameMode.babyImprintAmountMultiplier,
                    "game_mode.BabyImprintingStatScaleMultiplier" to shooterGameMode.babyImprintingStatScaleMultiplier,
                    "game_mode.BabyCuddleIntervalMultiplier" to shooterGameMode.babyCuddleIntervalMultiplier,
                    "game_mode.BabyCuddleGracePeriodMultiplier" to shooterGameMode.babyCuddleGracePeriodMultiplier,
                    "game_mode.BabyCuddleLoseImprintQualitySpeedMultiplier" to shooterGameMode.babyCuddleLoseImprintQualitySpeedMultiplier,
                    "game_mode.LayEggIntervalMultiplier" to shooterGameMode.layEggIntervalMultiplier,
                    "game_mode.DestroyTamesOverLevelClamp" to shooterGameMode.destroyTamesOverLevelClamp,
                    "game_mode.bUseDinoLevelUpAnimations" to shooterGameMode.useDinoLevelUpAnimations,
                    "game_mode.TamingSpeedMultiplier" to serverSettings.tamingSpeedMultiplier,
                    "game_mode.HarvestAmountMultiplier" to serverSettings.harvestAmountMultiplier,
                    "game_mode.HarvestHealthMultiplier" to serverSettings.harvestHealthMultiplier,
                    "game_mode.XPMultiplier" to serverSettings.xpMultiplier,
                    "game_mode.ItemStackSizeMultiplier" to serverSettings.itemStackSizeMultiplier,
                    "game_mode.MaxTamedDinos" to serverSettings.maxTamedDinos,
                    "game_mode.MaxTamedDinos_SoftTameLimit" to serverSettings.maxTamedDinosSoftTameLimit,
                    "game_mode.MaxTamedDinos_SoftTameLimit_CountdownForDeletionDuration" to
                        serverSettings.maxTamedDinosSoftTameLimitCountdownForDeletionDuration,
                    "game_mode.bEnableServerDestroyTamesAboveSoftTameLimit" to
                        serverSettings.destroyTamesOverTheSoftTameLimit,
                    "game_mode.bAllowAnyoneBabyImprintCuddle" to serverSettings.allowAnyoneBabyImprintCuddle,
                    "game_mode.bDisableImprintDinoBuff" to serverSettings.disableImprintDinoBuff,
                    "game_mode.OverrideOfficialDifficulty" to serverSettings.overrideOfficialDifficulty,
                )
            )
            // Observed live on ARK 102.5: config value 0 ("disables limit" per wiki) leaves
            // AShooterGameMode.MaxPersonalTamedDinos at the engine default 250. Only compare
            // direct values when a non-zero limit is configured; the 0/disabled semantics need
            // a dedicated V2/V3 probe. See docs/settings-verification-plan.md progress notes.
            if (serverSettings.maxPersonalTamedDinos > 0) {
                add("game_mode.MaxPersonalTamedDinos" to serverSettings.maxPersonalTamedDinos)
            }
            if (gameState != null) {
                addAll(
                    listOf(
                        "game_state.DayCycleSpeedScale" to serverSettings.dayCycleSpeedScale,
                        "game_state.DayTimeSpeedScale" to serverSettings.dayTimeSpeedScale,
                        "game_state.NightTimeSpeedScale" to serverSettings.nightTimeSpeedScale,
                        "game_state.OxygenSwimSpeedStatMultiplier" to serverSettings.oxygenSwimSpeedStatMultiplier,
                        "game_state.EggHatchSpeedMultiplier" to shooterGameMode.eggHatchSpeedMultiplier,
                    )
                )
            }
            addArrayExpectations(shooterGameMode.perLevelStatsMultiplierPlayer, "game_mode.PerLevelStatsMultiplier_Player")
            addArrayExpectations(shooterGameMode.perLevelStatsMultiplierDinoTamed, "game_mode.PerLevelStatsMultiplier_DinoTamed")
            addArrayExpectations(shooterGameMode.perLevelStatsMultiplierDinoTamedAdd, "game_mode.PerLevelStatsMultiplier_DinoTamed_Add")
            addArrayExpectations(shooterGameMode.perLevelStatsMultiplierDinoTamedAffinity, "game_mode.PerLevelStatsMultiplier_DinoTamed_Affinity")
            addArrayExpectations(shooterGameMode.perLevelStatsMultiplierDinoWild, "game_mode.PerLevelStatsMultiplier_DinoWild")
        }

        return expectations.map { (path, expected) ->
            val actual = resolve(snapshot, path)
            val passed = valuesEqual(expected, actual, tolerance)
            Check(
                option = optionNameFor(path),
                snapshotPath = path,
                expected = expected,
                actual = actual,
                passed = passed,
                message = if (passed) null else "expected $expected but snapshot has $actual",
            )
        }
    }

    private fun MutableList<Pair<String, Any>>.addArrayExpectations(
        values: Map<Int, Float>?,
        basePath: String,
    ) {
        values?.forEach { (index, value) ->
            add("$basePath[$index]" to value)
        }
    }

    private fun resolve(snapshot: JsonObject, path: String): JsonElement? {
        val arrayIndex = Regex("\\[(\\d+)]$").find(path)
        val index = arrayIndex?.groupValues?.get(1)?.toIntOrNull()
        val cleanPath = arrayIndex?.let { path.removeRange(it.range) } ?: path
        val parts = cleanPath.split(".")
        var current: JsonElement? = snapshot
        for (part in parts) {
            current = when (current) {
                is JsonObject -> current[part]
                else -> return null
            }
        }
        if (index != null) {
            val array = (current as? JsonArray) ?: return null
            return array.getOrNull(index)
        }
        return current
    }

    private fun optionNameFor(path: String): String = path.substringAfterLast('.')
        .substringBefore("[")

    private fun valuesEqual(expected: Any?, actual: JsonElement?, tolerance: Double): Boolean {
        if (actual == null) return false
        return when (expected) {
            is Boolean -> actual.jsonPrimitive.booleanOrNull == expected
            is Number -> {
                val actualNumber = runCatching { actual.jsonPrimitive.content.toDouble() }.getOrNull() ?: return false
                kotlin.math.abs(actualNumber - expected.toDouble()) <= tolerance
            }
            is String -> actual.jsonPrimitive.content == expected
            else -> actual.toString() == expected.toString()
        }
    }
}
