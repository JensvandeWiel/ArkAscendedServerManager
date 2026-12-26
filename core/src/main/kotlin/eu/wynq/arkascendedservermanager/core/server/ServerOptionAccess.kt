@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.server

import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.ini.Game
import eu.wynq.arkascendedservermanager.core.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.core.ini.MessageOfTheDay
import eu.wynq.arkascendedservermanager.core.ini.ServerSettings
import eu.wynq.arkascendedservermanager.core.ini.SessionSettings
import eu.wynq.arkascendedservermanager.core.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.core.managers.PowerState
import kotlin.reflect.KParameter
import kotlin.reflect.KProperty1
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Generic, headless read/write accessor for server options addressed by
 * `(file, section, field)`. Used by the JSON-driven desktop UI and suitable
 * for future WebUI/REST PATCH endpoints.
 */
object ServerOptionAccess {
    private val defaultServer: Server by lazy {
        Server(
            id = Uuid.NIL,
            profileName = "",
            installationLocation = "",
            asaApi = false,
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )
    }

    fun readValue(
        server: Server,
        file: String,
        section: String,
        field: String,
    ): Any? {
        val target = resolveOptionTarget(server, file, section)
        val prop =
            target::class
                .memberProperties
                .firstOrNull { it.name == field }
                ?: error("Unknown option field '$field' on $file / $section (${target::class.simpleName})")
        @Suppress("UNCHECKED_CAST")
        return (prop as KProperty1<Any, *>).get(target)
    }

    fun writeValue(
        server: Server,
        file: String,
        section: String,
        field: String,
        value: Any?,
    ): Server {
        val target = resolveOptionTarget(server, file, section)
        return applyOptionTarget(server, file, section, copyWithField(target, field, value))
    }

    fun defaultStatMap(field: String): Map<Int, Float> = defaultStatMapForField(field)

    fun defaultOptionValue(
        file: String,
        section: String,
        field: String,
    ): Any? = readValue(defaultServer, file, section, field)

    fun validateOption(
        server: Server,
        file: String,
        section: String,
        validatorName: String?,
    ): Boolean =
        if (validatorName.isNullOrBlank()) {
            true
        } else {
            val target = resolveOptionTarget(server, file, section)
            val method =
                target.javaClass.methods.firstOrNull { it.name == validatorName && it.parameterCount == 0 }
            method?.invoke(target) as? Boolean ?: true
        }
}

fun ServerOptionAccess.readBoolean(
    server: Server,
    file: String,
    section: String,
    field: String,
): Boolean = readValue(server, file, section, field) as? Boolean ?: false

fun ServerOptionAccess.readInt(
    server: Server,
    file: String,
    section: String,
    field: String,
): Int = (readValue(server, file, section, field) as? Number)?.toInt() ?: 0

fun ServerOptionAccess.readNullableInt(
    server: Server,
    file: String,
    section: String,
    field: String,
): Int? = (readValue(server, file, section, field) as? Number)?.toInt()

fun ServerOptionAccess.readString(
    server: Server,
    file: String,
    section: String,
    field: String,
): String = readValue(server, file, section, field) as? String ?: ""

fun ServerOptionAccess.readNullableString(
    server: Server,
    file: String,
    section: String,
    field: String,
): String? = readValue(server, file, section, field) as? String

@Suppress("UNCHECKED_CAST")
fun ServerOptionAccess.readStatMap(
    server: Server,
    file: String,
    section: String,
    field: String,
): Map<Int, Float>? = readValue(server, file, section, field) as? Map<Int, Float>

@Suppress("UNCHECKED_CAST")
fun ServerOptionAccess.readPowerEvents(
    server: Server,
    file: String,
    section: String,
    field: String,
): Set<PowerState> = readValue(server, file, section, field) as? Set<PowerState> ?: emptySet()

private fun defaultStatMapForField(field: String): Map<Int, Float> =
    when (field) {
        "playerBaseStatMultipliers" -> ShooterGameMode.createPlayerBaseStatMultipliersDefault()
        "perLevelStatsMultiplierPlayer" -> ShooterGameMode.createPerLevelStatsMultiplierPlayerDefault()
        "perLevelStatsMultiplierDinoTamed" -> ShooterGameMode.createPerLevelStatsMultiplierDinoTamedDefault()
        "perLevelStatsMultiplierDinoTamedAdd" -> ShooterGameMode.createPerLevelStatsMultiplierDinoTamedAddDefault()
        "perLevelStatsMultiplierDinoTamedAffinity" ->
            ShooterGameMode.createPerLevelStatsMultiplierDinoTamedAffinityDefault()
        "perLevelStatsMultiplierDinoWild" -> ShooterGameMode.createPerLevelStatsMultiplierDinoWildDefault()
        else -> error("No default stat map for field '$field'")
    }

private fun resolveOptionTarget(
    server: Server,
    file: String,
    section: String,
): Any =
    when (file to section) {
        "GameUserSettings.ini" to "ServerSettings" -> server.gameUserSettings.serverSettings
        "GameUserSettings.ini" to "SessionSettings" -> server.gameUserSettings.sessionSettings
        "GameUserSettings.ini" to "MessageOfTheDay" -> server.gameUserSettings.messageOfTheDay
        "Game.ini" to "ShooterGameMode",
        "Game.ini" to "/Script/ShooterGame.ShooterGameMode",
        -> server.game.shooterGameMode
        "LaunchArgs" to "Administration",
        "Settings" to "Administration",
        -> server.settings.administration
        "LaunchArgs" to "Options",
        "Settings" to "Options",
        -> server.settings.options
        else -> error("Unsupported option target: $file / $section")
    }

private fun applyOptionTarget(
    server: Server,
    file: String,
    section: String,
    updated: Any,
): Server =
    when (file to section) {
        "GameUserSettings.ini" to "ServerSettings" ->
            server.copy(gameUserSettings = server.gameUserSettings.copy(serverSettings = updated as ServerSettings))
        "GameUserSettings.ini" to "SessionSettings" ->
            server.copy(gameUserSettings = server.gameUserSettings.copy(sessionSettings = updated as SessionSettings))
        "GameUserSettings.ini" to "MessageOfTheDay" ->
            server.copy(gameUserSettings = server.gameUserSettings.copy(messageOfTheDay = updated as MessageOfTheDay))
        "Game.ini" to "ShooterGameMode",
        "Game.ini" to "/Script/ShooterGame.ShooterGameMode",
        -> server.copy(game = server.game.copy(shooterGameMode = updated as ShooterGameMode))
        "LaunchArgs" to "Administration",
        "Settings" to "Administration",
        -> server.copy(settings = server.settings.copy(administration = updated as Administration))
        "LaunchArgs" to "Options",
        "Settings" to "Options",
        -> server.copy(settings = server.settings.copy(options = updated as Options))
        else -> error("Unsupported option target: $file / $section")
    }

private fun copyWithField(
    target: Any,
    field: String,
    value: Any?,
): Any {
    val kClass = target::class
    val ctor = kClass.primaryConstructor ?: error("Missing primary constructor on ${kClass.simpleName}")
    val propsByName = kClass.memberProperties.associateBy { it.name }
    val args = mutableMapOf<KParameter, Any?>()
    var matched = false
    ctor.parameters.forEach { param ->
        val name = param.name
        if (name == field) {
            args[param] = value
            matched = true
        } else if (name != null) {
            @Suppress("UNCHECKED_CAST")
            val prop = propsByName[name] as? KProperty1<Any, *>
            if (prop != null) {
                args[param] = prop.get(target)
            }
        }
    }
    check(matched) { "Unknown option field '$field' on ${kClass.simpleName}" }
    return ctor.callBy(args)
}
