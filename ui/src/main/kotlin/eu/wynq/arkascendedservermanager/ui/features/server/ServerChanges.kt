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

/**
 * One value that differs between the saved and the edited server. [file] is null for settings of the manager itself.
 * For keys that repeat, [oldCount] and [newCount] say how many entries there are instead of the values.
 */
data class ServerChange(
    val file: String?,
    val name: String,
    val old: String?,
    val new: String?,
    val oldCount: Int? = null,
    val newCount: Int? = null,
)

private const val MASK = "••••"
private val json = Json { encodeDefaults = true }
private val separateKeys = setOf("gameUserSettings", "game", "cluster")

fun serverChanges(
    old: Server,
    new: Server,
): List<ServerChange> = rawChanges(old, new).map { it.masked() }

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
            "GameUserSettings.ini",
            ConfigCodec.serializeGameUserSettings(old.gameUserSettings),
            ConfigCodec.serializeGameUserSettings(new.gameUserSettings),
        ) +
        iniChanges("Game.ini", ConfigCodec.serializeGame(old.game), ConfigCodec.serializeGame(new.game))

private fun profileChanges(
    old: Server,
    new: Server,
): List<ServerChange> {
    val before = profileValues(old)
    val after = profileValues(new)
    return (before.keys + after.keys)
        .filter { before[it] != after[it] }
        .map { ServerChange(file = null, name = it, old = before[it], new = after[it]) }
}

private fun profileValues(server: Server): Map<String, String?> =
    buildMap {
        val root = json.encodeToJsonElement(Server.serializer(), server) as JsonObject
        root.filterKeys { it !in separateKeys }.forEach { (key, value) -> flatten(key, value) }
        put("Cluster", server.cluster?.name)
    }

private fun MutableMap<String, String?>.flatten(
    key: String,
    value: JsonElement,
) {
    when (value) {
        is JsonObject -> value.forEach { (child, element) -> flatten(child, element) }
        is JsonArray ->
            put(humanize(key), value.joinToString(", ") { (it as? JsonPrimitive)?.content ?: it.toString() })
        JsonNull -> put(humanize(key), null)
        is JsonPrimitive -> put(humanize(key), value.content)
    }
}

private fun humanize(name: String): String =
    name
        .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
        .lowercase()
        .replaceFirstChar(Char::uppercase)

private fun iniValues(ini: String): Map<String, List<String>> {
    var section = ""
    val values = LinkedHashMap<String, MutableList<String>>()
    ini.lineSequence().map(String::trim).forEach { line ->
        if (line.startsWith("[") && line.endsWith("]")) {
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
                ServerChange(file, name, null, null, oldCount = was.size, newCount = now.size)
            } else {
                ServerChange(file, name, was.firstOrNull(), now.firstOrNull())
            }
        }
}
