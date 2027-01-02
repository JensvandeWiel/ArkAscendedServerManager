package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec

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
            ConfigCodec.droppedValue(text, written)?.let { error(it) }
            next
        }
    val next = parsed.getOrDefault(current)
    val base: Any = if (file == IniFile.GAME) next.game else next.gameUserSettings
    val error = parsed.exceptionOrNull()?.let { "${file.fileName}: ${it.message}" }
    return copy(server = next, drafts = drafts + (file to IniDraft(text, base, error)))
}
