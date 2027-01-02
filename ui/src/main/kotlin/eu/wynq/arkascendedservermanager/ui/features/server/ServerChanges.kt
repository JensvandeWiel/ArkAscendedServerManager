@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.uuid.ExperimentalUuidApi

private const val MASK = "••••"
internal const val CLUSTER = "cluster"
internal const val GAME = "Game.ini"
internal const val USER = "GameUserSettings.ini"
internal val serverJson = Json { encodeDefaults = true }
private val separateKeys = setOf("gameUserSettings", "game", CLUSTER)

fun serverChanges(
    old: Server,
    new: Server,
): List<ServerChange> = rawChanges(old, new).map { it.masked() }

/** Settings only the manager reads, which a running server never needs a restart for. */
private val managerOnly =
    listOf(
        "profileName",
        "settings.administration.restartAfterCrash",
        "settings.administration.sendServerUpdates",
        CLUSTER,
    )

/** Client graphics sections that ARK writes into the file by itself. */
private val arkOwnedSections =
    listOf(
        "[ScalabilityGroups]",
        "[/Script/Engine.GameUserSettings]",
        "[/Script/ShooterGame.ShooterGameUserSettings]",
    )

/** What is saved but not yet what the server was started with. */
fun restartChanges(
    applied: Server,
    saved: Server,
): List<ServerChange> =
    serverChanges(applied, saved).filterNot { change ->
        val ignored = if (change.file == null) managerOnly else arkOwnedSections
        ignored.any { change.key.startsWith(it) }
    }

/** That a password changed is worth showing; what it is, is not. */
private fun ServerChange.masked(): ServerChange =
    if (name.contains("password", ignoreCase = true)) {
        copy(old = old?.let { MASK }, new = new?.let { MASK })
    } else {
        this
    }

private fun rawChanges(
    old: Server,
    new: Server,
): List<ServerChange> =
    profileChanges(old, new) +
        iniChanges(
            USER,
            ConfigCodec.serializeGameUserSettings(old.gameUserSettings),
            ConfigCodec.serializeGameUserSettings(new.gameUserSettings),
        ) +
        iniChanges(GAME, ConfigCodec.serializeGame(old.game), ConfigCodec.serializeGame(new.game))

private fun profileChanges(
    old: Server,
    new: Server,
): List<ServerChange> {
    val before = profileValues(old)
    val after = profileValues(new)
    return (before.keys + after.keys)
        .filter { before[it] != after[it] }
        .map { ServerChange(null, humanize(it.substringAfterLast('.')), before[it], after[it], key = it) }
}

internal fun profileValues(server: Server): Map<String, String?> =
    buildMap {
        val root = serverJson.encodeToJsonElement(Server.serializer(), server) as JsonObject
        root.filterKeys { it !in separateKeys }.forEach { (key, value) -> flatten(key, value) }
        put(CLUSTER, server.cluster?.name)
    }

private fun MutableMap<String, String?>.flatten(
    path: String,
    value: JsonElement,
) {
    when (value) {
        is JsonObject -> value.forEach { (child, element) -> flatten("$path.$child", element) }
        is JsonArray -> put(path, value.joinToString(", ") { (it as? JsonPrimitive)?.content ?: it.toString() })
        JsonNull -> put(path, null)
        is JsonPrimitive -> put(path, value.content)
    }
}

internal fun humanize(name: String): String =
    name
        .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
        .lowercase()
        .replaceFirstChar(Char::uppercase)
        .replace("battl eye", "BattlEye")
        .replace("rcon", "RCON", ignoreCase = true)

internal fun String.isSection() = startsWith("[") && endsWith("]")

/** Each `section key` of the text with its values, in order. */
internal fun iniValues(ini: String): Map<String, List<String>> {
    var section = ""
    val values = LinkedHashMap<String, MutableList<String>>()
    ini.lineSequence().map(String::trim).forEach { line ->
        if (line.isSection()) {
            section = line
        } else if ('=' in line) {
            values
                .getOrPut("$section ${line.substringBefore('=')}") { mutableListOf() }
                .add(line.substringAfter('='))
        }
    }
    return values
}

private fun iniChanges(
    file: String,
    old: String,
    new: String,
): List<ServerChange> {
    val before = iniValues(old)
    val after = iniValues(new)
    return (before.keys + after.keys)
        .filter { before[it] != after[it] }
        .map { key ->
            val was = before[key].orEmpty()
            val now = after[key].orEmpty()
            val name = key.substringAfterLast(' ')
            if (was.size > 1 || now.size > 1) {
                ServerChange(file, name, null, null, key, oldCount = was.size, newCount = now.size)
            } else {
                ServerChange(file, name, was.firstOrNull(), now.firstOrNull(), key)
            }
        }
}
