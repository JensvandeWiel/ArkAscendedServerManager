@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlin.uuid.ExperimentalUuidApi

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
    val now = serverJson.encodeToJsonElement(Server.serializer(), current) as JsonObject
    val before = serverJson.encodeToJsonElement(Server.serializer(), saved) as JsonObject
    return serverJson.decodeFromJsonElement(Server.serializer(), now.replacing(before, key.split('.')))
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
