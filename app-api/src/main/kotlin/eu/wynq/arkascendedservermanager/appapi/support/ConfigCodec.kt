package eu.wynq.arkascendedservermanager.appapi.support

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import serialization.IniSerializer

/**
 * Core facade for INI config serialization so frontends (desktop UI, future web API/CLI)
 * do not depend directly on the underlying `inisaur` library.
 */
object ConfigCodec {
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
}
