@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.rcon

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** RCON to the managed servers, over one lasting session for each. */
interface RconService {
    /** What [server] answers to [command]; fails when it cannot be reached. */
    suspend fun execute(
        server: Server,
        command: String,
    ): Result<String>

    fun disconnect(serverId: Uuid)

    fun shutdown()
}

/** A player the manager has seen or was told about. [playerId] is the number on their specimen implant. */
data class KnownPlayer(
    val eosId: String,
    val name: String,
    val playerId: Long? = null,
    val banned: Boolean = false,
    val lastSeenMillis: Long = 0,
    /** The implant number by server, where it is known for that one. */
    val implants: Map<String, Long> = emptyMap(),
) {
    /** The number on [serverId], or else the last one given anywhere. */
    fun playerIdOn(serverId: String?): Long? = implants[serverId] ?: playerId
}

/** What the manager remembers about players, as the servers cannot list their bans or implant numbers. */
interface PlayerDirectory {
    val players: StateFlow<List<KnownPlayer>>

    fun seen(online: List<OnlinePlayer>)

    fun setPlayerId(
        eosId: String,
        playerId: Long?,
        serverId: String? = null,
    )

    fun setBanned(
        eosId: String,
        name: String,
        banned: Boolean,
    )
}
