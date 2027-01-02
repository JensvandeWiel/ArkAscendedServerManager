package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.rcon.KnownPlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.core.db.repositories.PlayersRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface PlayerRepositoryPort {
    fun getPlayers(): Result<List<KnownPlayer>>

    fun save(players: List<KnownPlayer>): Result<Unit>
}

class ExposedPlayerRepositoryPort : PlayerRepositoryPort {
    override fun getPlayers(): Result<List<KnownPlayer>> = PlayersRepository.getPlayers()

    override fun save(players: List<KnownPlayer>): Result<Unit> = PlayersRepository.save(players)
}

// Being seen again is only worth a write once in a while.
private const val SEEN_EVERY_MILLIS = 60_000L

class PlayerDirectoryImpl(
    private val repository: PlayerRepositoryPort,
    private val clock: () -> Long = System::currentTimeMillis,
) : PlayerDirectory {
    private val logger = KotlinLogging.logger {}
    private val state =
        MutableStateFlow(
            repository
                .getPlayers()
                .onFailure { logger.error(it) { "Could not read the known players" } }
                .getOrDefault(emptyList()),
        )
    override val players: StateFlow<List<KnownPlayer>> = state.asStateFlow()

    @Synchronized
    override fun seen(online: List<OnlinePlayer>) {
        val now = clock()
        val known = state.value.associateBy { it.eosId }
        store(
            online.mapNotNull { player ->
                val old = known[player.eosId]
                val stale = old == null || old.name != player.name || now - old.lastSeenMillis >= SEEN_EVERY_MILLIS
                (old ?: KnownPlayer(player.eosId, player.name))
                    .copy(name = player.name, lastSeenMillis = now)
                    .takeIf { stale }
            },
        )
    }

    @Synchronized
    override fun setPlayerId(
        eosId: String,
        playerId: Long?,
        serverId: String?,
    ) {
        val player = find(eosId) ?: KnownPlayer(eosId, eosId)
        val implants =
            if (serverId != null && playerId != null) player.implants + (serverId to playerId) else player.implants
        store(listOf(player.copy(playerId = playerId, implants = implants)))
    }

    @Synchronized
    override fun setBanned(
        eosId: String,
        name: String,
        banned: Boolean,
    ) {
        val player = find(eosId) ?: KnownPlayer(eosId, name)
        store(listOf(player.copy(banned = banned)))
    }

    private fun find(eosId: String) = state.value.firstOrNull { it.eosId == eosId }

    private fun store(changed: List<KnownPlayer>) {
        if (changed.isEmpty()) return
        repository.save(changed).onFailure {
            logger.error(it) { "Could not save the known players" }
            return
        }
        val ids = changed.mapTo(mutableSetOf()) { it.eosId }
        state.value = state.value.filterNot { it.eosId in ids } + changed
    }
}
