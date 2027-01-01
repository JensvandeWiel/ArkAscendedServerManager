package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec

private val booleans = setOf("true", "false")

/** The model with [text] typed into [file]: the server takes it over when it can be read. */
internal fun ServerModel.withIni(
    file: IniFile,
    text: String,
): ServerModel {
    val current = server ?: return this
    val parsed =
        runCatching {
            val next =
                when (file) {
                    IniFile.GAME -> current.copy(game = ConfigCodec.deserializeGame(text).getOrThrow())
                    IniFile.GAME_USER_SETTINGS ->
                        current.copy(gameUserSettings = ConfigCodec.deserializeGameUserSettings(text).getOrThrow())
                }
            val written =
                if (file == IniFile.GAME) {
                    ConfigCodec.serializeGame(next.game)
                } else {
                    ConfigCodec.serializeGameUserSettings(next.gameUserSettings)
                }
            droppedValue(text, written)?.let { error(it) }
            next
        }
    val next = parsed.getOrDefault(current)
    val base: Any = if (file == IniFile.GAME) next.game else next.gameUserSettings
    val error = parsed.exceptionOrNull()?.let { "${file.fileName}: ${it.message}" }
    return copy(server = next, drafts = drafts + (file to IniDraft(text, base, error)))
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
private fun droppedValue(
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
