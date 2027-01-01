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
 * One value that differs between the saved and the edited server. [file] is null for settings of the manager itself,
 * and [key] finds the value again to revert it. For keys that repeat, [oldCount] and [newCount] say how many entries
 * there are instead of the values.
 */
data class ServerChange(
    val file: String?,
    val name: String,
    val old: String?,
    val new: String?,
    val key: String,
    val oldCount: Int? = null,
    val newCount: Int? = null,
)

private const val MASK = "••••"
private const val CLUSTER = "cluster"
private const val GAME = "Game.ini"
private const val USER = "GameUserSettings.ini"
private val json = Json { encodeDefaults = true }
private val separateKeys = setOf("gameUserSettings", "game", CLUSTER)

fun serverChanges(
    old: Server,
    new: Server,
): List<ServerChange> = rawChanges(old, new).map { it.masked() }

/** [current] with the one value of [change] as it is in [saved]. */
fun revertChange(
    saved: Server,
    current: Server,
    change: ServerChange,
): Server =
    when (change.file) {
        GAME -> {
            val saveText = ConfigCodec.serializeGame(saved.game)
            val text = revertLines(ConfigCodec.serializeGame(current.game), saveText, change.key)
            val game = ConfigCodec.deserializeGame(text).getOrThrow()
            current.copy(game = saved.game.takeIf { ConfigCodec.serializeGame(game) == saveText } ?: game)
        }
        USER -> {
            val saveText = ConfigCodec.serializeGameUserSettings(saved.gameUserSettings)
            val text =
                revertLines(ConfigCodec.serializeGameUserSettings(current.gameUserSettings), saveText, change.key)
            val settings = ConfigCodec.deserializeGameUserSettings(text).getOrThrow()
            val unchanged = ConfigCodec.serializeGameUserSettings(settings) == saveText
            current.copy(gameUserSettings = saved.gameUserSettings.takeIf { unchanged } ?: settings)
        }
        else -> revertProfile(saved, current, change.key)
    }

private fun revertProfile(
    saved: Server,
    current: Server,
    key: String,
): Server {
    // The cluster and what the launch line says about it go together.
    if (key == CLUSTER) {
        val before = saved.settings.administration
        val administration =
            current.settings.administration.copy(
                clusterId = before.clusterId,
                clusterDirOverride = before.clusterDirOverride,
            )
        return current.copy(cluster = saved.cluster, settings = current.settings.copy(administration = administration))
    }
    val now = json.encodeToJsonElement(Server.serializer(), current) as JsonObject
    val before = json.encodeToJsonElement(Server.serializer(), saved) as JsonObject
    return json.decodeFromJsonElement(Server.serializer(), now.replacing(before, key.split('.')))
}

private fun JsonObject.replacing(
    from: JsonObject,
    path: List<String>,
): JsonObject {
    val name = path.first()
    val value = from[name] ?: JsonNull
    val next =
        if (path.size == 1) value else (getValue(name) as JsonObject).replacing(value as JsonObject, path.drop(1))
    return JsonObject(this + (name to next))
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

private fun profileValues(server: Server): Map<String, String?> =
    buildMap {
        val root = json.encodeToJsonElement(Server.serializer(), server) as JsonObject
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

private fun humanize(name: String): String =
    name
        .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
        .lowercase()
        .replaceFirstChar(Char::uppercase)
        .replace("battl eye", "BattlEye")
        .replace("rcon", "RCON", ignoreCase = true)

private fun String.isSection() = startsWith("[") && endsWith("]")

/** Each `section key` of the text with its values, in order. */
private fun iniValues(ini: String): Map<String, List<String>> {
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

/** [current] with the lines of [key] as they are in [saved]. */
private fun revertLines(
    current: String,
    saved: String,
    key: String,
): String {
    val section = key.substringBeforeLast(' ')
    val name = key.substringAfterLast(' ')
    val lines = mutableListOf<String>()
    var here = ""
    var place = -1
    current.lines().forEach { raw ->
        val line = raw.trim()
        if (line.isSection()) here = line
        if (here == section && line.startsWith("$name=")) {
            if (place < 0) place = lines.size
        } else {
            lines.add(raw)
        }
    }
    if (place < 0) {
        if (section !in lines) lines.add(section)
        place = lines.indexOf(section) + 1
    }
    lines.addAll(place, iniValues(saved)[key].orEmpty().map { "$name=$it" })
    return lines.joinToString("\n")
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
