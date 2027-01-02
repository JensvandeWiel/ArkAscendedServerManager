package eu.wynq.arkascendedservermanager.appapi.support

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import serialization.IniSerializer

/**
 * Core facade for INI config serialization so frontends (desktop UI, future web API/CLI)
 * do not depend directly on the underlying `inisaur` library.
 */
object ConfigCodec {
    private val booleans = setOf("true", "false")

    fun serializeGame(game: Game): String = IniSerializer.serialize(game)

    fun serializeGameUserSettings(settings: GameUserSettings): String = IniSerializer.serialize(settings)

    fun deserializeGame(raw: String): Result<Game> =
        runCatching {
            IniSerializer.deserialize<Game>(raw)
        }

    fun deserializeGameUserSettings(raw: String): Result<GameUserSettings> =
        runCatching {
            IniSerializer.deserialize<GameUserSettings>(raw)
        }

    private fun entries(ini: String): List<Triple<Int, String, String>> {
        var section = ""
        return ini.lines().mapIndexedNotNull { index, raw ->
            val line = raw.trim()
            if (line.startsWith("[")) section = line
            if ('=' in line && !line.startsWith("[")) {
                Triple(index + 1, "$section ${line.substringBefore('=').trim()}", line.substringAfter('=').trim())
            } else {
                null
            }
        }
    }

    /**
     * The parser puts the default where a number or a switch cannot be read, so compare what was typed with what it
     * [written] back. Keys it does not know come back as typed.
     */
    fun droppedValue(
        typed: String,
        written: String,
    ): String? {
        val kept = entries(written).associate { (_, key, value) -> key to value }
        return entries(typed).firstNotNullOfOrNull { (line, key, value) ->
            val now = kept[key] ?: return@firstNotNullOfOrNull null
            val name = key.substringAfterLast(' ')
            when {
                value.isEmpty() -> null
                now.toDoubleOrNull() != null && value.toDoubleOrNull() == null ->
                    "line $line: $name must be a number"
                now.lowercase() in booleans && value.lowercase() !in booleans + setOf("0", "1") ->
                    "line $line: $name must be True or False"
                else -> null
            }
        }
    }
}
