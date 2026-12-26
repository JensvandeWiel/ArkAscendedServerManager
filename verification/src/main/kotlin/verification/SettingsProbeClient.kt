package eu.wynq.arkascendedservermanager.verification

import annotations.IniProperty
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconClient
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.reflect.KClass
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties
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

class SettingsProbeException(
    message: String,
    val response: JsonObject? = null,
) : RuntimeException(message)

/**
 * Kotlin client for the QA-only AsaApi verification probe (`aasm.probe` RCON command).
 */
class SettingsProbeClient(
    private val config: SettingsProbeConfig,
) {
    suspend fun ping(): JsonObject = command("ping")

    suspend fun dump(): JsonObject = eventFromCommand("dump", "probe_dump")

    /** Returns the generic reflection dump (`reflection_dump` event). */
    suspend fun reflect(extraClasses: List<String> = emptyList()): JsonObject {
        extraClasses.forEach { className ->
            require(className.isNotBlank() && !className.contains(' ')) {
                "reflected class name must not contain spaces"
            }
        }
        val action = if (extraClasses.isEmpty()) "reflect" else "reflect ${extraClasses.joinToString(" ")}"
        return eventFromCommand(action, "reflection_dump")
    }

    /**
     * Invokes a data-driven hooked function. The probe plugin logs before/after
     * events for every invocation; no option-specific plugin code is involved.
     */
    suspend fun invokeHook(
        hookId: String,
        objectSpec: String,
        argument: String? = null,
    ): JsonObject {
        require(hookId.isNotBlank() && !hookId.contains(' ')) { "hookId must not contain spaces" }
        require(objectSpec.isNotBlank() && !objectSpec.contains(' ')) { "objectSpec must not contain spaces" }
        val command =
            if (argument == null) {
                "invoke $hookId $objectSpec"
            } else {
                "invoke $hookId $objectSpec $argument"
            }
        return commandRaw(command)
    }

    /** Returns the runtime class name of an object resolved by an object spec. */
    suspend fun classOf(objectSpec: String): String {
        require(objectSpec.isNotBlank() && !objectSpec.contains(' ')) { "objectSpec must not contain spaces" }
        val response = commandRaw("class $objectSpec")
        return response["class"]?.jsonPrimitive?.content
            ?: throw SettingsProbeException("probe class response missing class", response)
    }

    /** Reads one scalar runtime field on a resolved object spec. */
    suspend fun getField(
        objectSpec: String,
        field: String,
    ): JsonObject {
        require(objectSpec.isNotBlank() && !objectSpec.contains(' ')) { "objectSpec must not contain spaces" }
        require(field.isNotBlank() && !field.contains(' ')) { "field must not contain spaces" }
        return commandRaw("get $objectSpec $field")
    }

    /** Sets one scalar runtime field on a resolved object spec and returns old/new values. */
    suspend fun setField(
        objectSpec: String,
        field: String,
        value: String,
    ): JsonObject {
        require(objectSpec.isNotBlank() && !objectSpec.contains(' ')) { "objectSpec must not contain spaces" }
        require(field.isNotBlank() && !field.contains(' ')) { "field must not contain spaces" }
        require(value.isNotBlank() && !value.contains(' ')) { "field value must not contain spaces" }
        return commandRaw("set $objectSpec $field $value")
    }

    private suspend fun eventFromCommand(
        action: String,
        defaultEvent: String,
    ): JsonObject {
        val response = command(action)
        response["snapshot"]?.jsonObject?.let { return it }
        val snapshotFile =
            response["snapshot_file"]?.jsonPrimitive?.content
                ?: throw SettingsProbeException("probe $action response did not contain a snapshot", response)
        val snapshotEvent = response["snapshot_event"]?.jsonPrimitive?.content ?: defaultEvent
        val path =
            java.nio.file.Path
                .of(snapshotFile)
        if (!java.nio.file.Files
                .isRegularFile(path)
        ) {
            throw SettingsProbeException("probe snapshot file not found: $snapshotFile", response)
        }
        val json =
            java.nio.file.Files.readAllLines(path).asReversed().firstNotNullOfOrNull { line ->
                runCatching {
                    val element = Json.parseToJsonElement(line).jsonObject
                    if (element["event"]?.jsonPrimitive?.content == snapshotEvent) element else null
                }.getOrNull()
            }
        return json ?: throw SettingsProbeException(
            "probe snapshot file $snapshotFile has no '$snapshotEvent' event",
            response,
        )
    }

    private suspend fun command(action: String): JsonObject = commandRaw(action)

    private suspend fun commandRaw(action: String): JsonObject {
        require(config.password.isNotEmpty()) { "RCON password must not be empty" }
        require(config.nonce.isNotEmpty()) { "AASM_VERIFY_PROBE_NONCE must not be empty" }
        val config =
            ArkRconConfig(
                host = config.host,
                port = config.port,
                password = config.password,
                connectTimeout = config.connectTimeoutSeconds.seconds,
                readTimeout = config.readTimeoutMillis.milliseconds,
            )
        ArkRconClient(config).use { client ->
            client.connectAndAuthenticate()
            val response = client.execute("aasm.probe ${this.config.nonce} $action")
            val parsed =
                runCatching {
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
        shooterGameMode: ShooterGameMode,
        serverSettings: ServerSettings,
        gameState: JsonObject? = snapshot["game_state"]?.jsonObject,
        tolerance: Double = 1e-4,
    ): List<Check> {
        val gameMode =
            snapshot["game_mode"]?.jsonObject ?: return listOf(
                Check("game_mode", "game_mode", null, null, false, "snapshot has no game_mode object"),
            )

        val explicit = linkedMapOf<String, Pair<String, Any>>()
        val checks = mutableListOf<Check>()

        fun add(
            option: String,
            path: String,
            expected: Any,
        ) {
            if (option !in explicit) {
                explicit[option] = path to expected
            }
        }

        // Explicit mappings for fields whose snapshot key differs from the INI option name,
        // plus runtime state mirrors that are worth checking twice.
        listOf(
            "MatingIntervalMultiplier" to shooterGameMode.matingIntervalMultiplier,
            "MatingSpeedMultiplier" to shooterGameMode.matingSpeedMultiplier,
            "EggHatchSpeedMultiplier" to shooterGameMode.eggHatchSpeedMultiplier,
            "BabyMatureSpeedMultiplier" to shooterGameMode.babyMatureSpeedMultiplier,
            "BabyFoodConsumptionSpeedMultiplier" to shooterGameMode.babyFoodConsumptionSpeedMultiplier,
            "BabyImprintAmountMultiplier" to shooterGameMode.babyImprintAmountMultiplier,
            "BabyImprintingStatScaleMultiplier" to shooterGameMode.babyImprintingStatScaleMultiplier,
            "BabyCuddleIntervalMultiplier" to shooterGameMode.babyCuddleIntervalMultiplier,
            "BabyCuddleGracePeriodMultiplier" to shooterGameMode.babyCuddleGracePeriodMultiplier,
            "BabyCuddleLoseImprintQualitySpeedMultiplier" to
                shooterGameMode.babyCuddleLoseImprintQualitySpeedMultiplier,
            "LayEggIntervalMultiplier" to shooterGameMode.layEggIntervalMultiplier,
            "DestroyTamesOverLevelClamp" to shooterGameMode.destroyTamesOverLevelClamp,
            "TamingSpeedMultiplier" to serverSettings.tamingSpeedMultiplier,
            "HarvestAmountMultiplier" to serverSettings.harvestAmountMultiplier,
            "HarvestHealthMultiplier" to serverSettings.harvestHealthMultiplier,
            "XPMultiplier" to serverSettings.xpMultiplier,
            "OverrideOfficialDifficulty" to serverSettings.overrideOfficialDifficulty,
        ).forEach { (option, expected) ->
            if (gameMode.containsKey(option)) {
                add(option, "game_mode.$option", expected)
            } else if (gameState?.containsKey(option) == true) {
                add(option, "game_state.$option", expected)
            }
        }

        // Observed live on ARK 102.5: config value 0 ("disables limit" per wiki) leaves
        // AShooterGameMode.MaxPersonalTamedDinos at the engine default 250. Only compare
        // direct values when a non-zero limit is configured; the 0/disabled semantics need
        // a dedicated V2/V3 probe. See docs/settings-verification-plan.md progress notes.
        if (serverSettings.maxPersonalTamedDinos > 0 && gameMode.containsKey("MaxPersonalTamedDinos")) {
            add("MaxPersonalTamedDinos", "game_mode.MaxPersonalTamedDinos", serverSettings.maxPersonalTamedDinos)
        }

        if (gameState != null) {
            listOf(
                "DayCycleSpeedScale" to serverSettings.dayCycleSpeedScale,
                "DayTimeSpeedScale" to serverSettings.dayTimeSpeedScale,
                "NightTimeSpeedScale" to serverSettings.nightTimeSpeedScale,
                "OxygenSwimSpeedStatMultiplier" to serverSettings.oxygenSwimSpeedStatMultiplier,
            ).forEach { (option, expected) ->
                if (gameState.containsKey(option)) {
                    add(option, "game_state.$option", expected)
                }
            }
            if (gameState.containsKey("EggHatchSpeedMultiplier")) {
                checks +=
                    checkFor(
                        "EggHatchSpeedMultiplier",
                        "game_state.EggHatchSpeedMultiplier",
                        shooterGameMode.eggHatchSpeedMultiplier,
                        snapshot,
                        tolerance,
                    )
            }
        }

        // Reflection-driven coverage: every scalar/boolean INI option that the probe dump
        // currently exposes gets compared automatically without hand-maintaining a second list.
        val autoProperties = mutableListOf<Pair<String, Any>>()
        collectScalarProperties(shooterGameMode, ShooterGameMode::class, autoProperties)
        collectScalarProperties(serverSettings, ServerSettings::class, autoProperties)
        autoProperties.forEach { (option, expected) ->
            if (option in explicit) return@forEach
            if (option == "MaxPersonalTamedDinos" && (expected as? Number)?.toInt() == 0) return@forEach
            when {
                gameMode.containsKey(option) -> add(option, "game_mode.$option", expected)
                gameState?.containsKey(option) == true -> add(option, "game_state.$option", expected)
            }
        }

        explicit.forEach { (option, pathAndExpected) ->
            val (path, expected) = pathAndExpected
            checks += checkFor(option, path, expected, snapshot, tolerance)
        }

        addArrayExpectations(
            shooterGameMode.perLevelStatsMultiplierPlayer,
            "game_mode.PerLevelStatsMultiplier_Player",
            checks,
            snapshot,
            tolerance,
        )
        addArrayExpectations(
            shooterGameMode.perLevelStatsMultiplierDinoTamed,
            "game_mode.PerLevelStatsMultiplier_DinoTamed",
            checks,
            snapshot,
            tolerance,
        )
        addArrayExpectations(
            shooterGameMode.perLevelStatsMultiplierDinoTamedAdd,
            "game_mode.PerLevelStatsMultiplier_DinoTamed_Add",
            checks,
            snapshot,
            tolerance,
        )
        addArrayExpectations(
            shooterGameMode.perLevelStatsMultiplierDinoTamedAffinity,
            "game_mode.PerLevelStatsMultiplier_DinoTamed_Affinity",
            checks,
            snapshot,
            tolerance,
        )
        addArrayExpectations(
            shooterGameMode.perLevelStatsMultiplierDinoWild,
            "game_mode.PerLevelStatsMultiplier_DinoWild",
            checks,
            snapshot,
            tolerance,
        )

        return checks
    }

    private fun checkFor(
        option: String,
        path: String,
        expected: Any,
        snapshot: JsonObject,
        tolerance: Double,
    ): Check {
        val actual = resolve(snapshot, path)
        val passed = valuesEqual(expected, actual, tolerance)
        return Check(
            option = option,
            snapshotPath = path,
            expected = expected,
            actual = actual,
            passed = passed,
            message = if (passed) null else "expected $expected but snapshot has $actual",
        )
    }

    private fun collectScalarProperties(
        instance: Any,
        type: KClass<*>,
        destination: MutableList<Pair<String, Any>>,
    ) {
        for (property in type.memberProperties) {
            val ini = property.findAnnotation<IniProperty>() ?: continue
            val value = runCatching { property.getter.call(instance) }.getOrNull() ?: continue
            if (value is Boolean || value is Number || value is String) {
                destination += ini.name to value
            }
        }
    }

    private fun addArrayExpectations(
        values: Map<Int, Float>?,
        basePath: String,
        checks: MutableList<Check>,
        snapshot: JsonObject,
        tolerance: Double,
    ) {
        values?.forEach { (index, value) ->
            val path = "$basePath[$index]"
            checks += checkFor("$basePath[$index]", path, value, snapshot, tolerance)
        }
    }

    private fun resolve(
        snapshot: JsonObject,
        path: String,
    ): JsonElement? {
        val arrayIndex = Regex("\\[(\\d+)]$").find(path)
        val index = arrayIndex?.groupValues?.get(1)?.toIntOrNull()
        val cleanPath = arrayIndex?.let { path.removeRange(it.range) } ?: path
        val parts = cleanPath.split(".")
        var current: JsonElement? = snapshot
        for (part in parts) {
            current =
                when (current) {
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

    private fun optionNameFor(path: String): String =
        path
            .substringAfterLast('.')
            .substringBefore("[")

    private fun valuesEqual(
        expected: Any?,
        actual: JsonElement?,
        tolerance: Double,
    ): Boolean {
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
