package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec

/** Every setting [server] has a value for, whether or not it differs from anything. */
internal fun settingValues(server: Server): List<ServerChange> {
    val profile =
        profileValues(server).map { (key, value) ->
            ServerChange(null, humanize(key.substringAfterLast('.')), value, value, key = key)
        }
    val ini =
        listOf(
            USER to ConfigCodec.serializeGameUserSettings(server.gameUserSettings),
            GAME to ConfigCodec.serializeGame(server.game),
        ).flatMap { (file, text) ->
            iniValues(text).map { (key, values) ->
                val name = key.substringAfterLast(' ')
                ServerChange(file, name, values.joinToString(), values.joinToString(), key = key)
            }
        }
    return profile + ini
}
