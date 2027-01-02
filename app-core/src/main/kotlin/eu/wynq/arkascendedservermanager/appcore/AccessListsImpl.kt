@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.access.effectiveIds
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.core.db.repositories.AccessRepository
import eu.wynq.arkascendedservermanager.core.files.AccessFiles
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi

interface AccessRepositoryPort {
    fun getEntries(): Result<List<AccessEntry>>

    fun put(entry: AccessEntry): Result<Unit>

    fun remove(
        kind: AccessKind,
        eosId: String,
        clusterId: String?,
    ): Result<Unit>
}

class ExposedAccessRepositoryPort : AccessRepositoryPort {
    override fun getEntries(): Result<List<AccessEntry>> = AccessRepository.getEntries()

    override fun put(entry: AccessEntry): Result<Unit> = AccessRepository.put(entry)

    override fun remove(
        kind: AccessKind,
        eosId: String,
        clusterId: String?,
    ): Result<Unit> = AccessRepository.remove(kind, eosId, clusterId)
}

/**
 * Brings the lists to the servers: at once after a change, and every [interval] so that a server that starts later,
 * or joins a cluster, gets them too.
 */
class AccessListsImpl(
    appScope: CoroutineScope,
    private val repository: AccessRepositoryPort,
    private val rcon: RconService,
    private val servers: () -> Collection<Server>,
    private val isRunning: (Server) -> Boolean,
    private val interval: Duration = 15.seconds,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : AccessLists {
    private val logger = KotlinLogging.logger {}
    private val state =
        MutableStateFlow(
            repository
                .getEntries()
                .onFailure { logger.error(it) { "Could not read the access lists" } }
                .getOrDefault(emptyList()),
        )
    override val entries: StateFlow<List<AccessEntry>> = state.asStateFlow()
    private val changed = Channel<Unit>(Channel.CONFLATED)

    private val job =
        appScope.launch(dispatcher) {
            while (isActive) {
                servers().forEach { sync(it) }
                withTimeoutOrNull(interval) { changed.receive() }
            }
        }

    override fun put(entry: AccessEntry) {
        val stamped = entry.copy(updatedAtMillis = clock())
        repository.put(stamped).onSuccess { publish { it.filterNot(stamped::replaces) + stamped } }.onFailure {
            logger.error(it) { "Could not save the access list entry" }
        }
    }

    override fun remove(
        kind: AccessKind,
        eosId: String,
        clusterId: String?,
    ) {
        repository
            .remove(kind, eosId, clusterId)
            .onSuccess {
                publish { list ->
                    list.filterNot { it.kind == kind && it.eosId == eosId && it.clusterId == clusterId }
                }
            }.onFailure { logger.error(it) { "Could not remove the access list entry" } }
    }

    private fun publish(change: (List<AccessEntry>) -> List<AccessEntry>) {
        state.value = change(state.value)
        changed.trySend(Unit)
    }

    override fun shutdown() = job.cancel()

    internal suspend fun sync(server: Server) {
        val installation = Path.of(server.installationLocation)
        if (!Files.isDirectory(installation)) return
        try {
            AccessKind.entries.forEach { sync(server, installation, it) }
        } catch (e: IOException) {
            logger.warn(e) { "Could not write the lists of ${server.profileName}" }
        }
    }

    private suspend fun sync(
        server: Server,
        installation: Path,
        kind: AccessKind,
    ) {
        val wanted = effectiveIds(state.value, kind, server.cluster?.id?.toString())
        val before = AccessFiles.managed(installation, kind)
        val commands = commands(kind, wanted - before, before - wanted)
        // Only a running server takes a ban, so what it has not heard is tried again later.
        val heard = kind != AccessKind.BAN || send(server, commands)
        if (heard) AccessFiles.write(installation, kind, wanted)
        if (kind == AccessKind.JOIN_WHEN_FULL) send(server, commands)
    }

    private fun commands(
        kind: AccessKind,
        added: Set<String>,
        removed: Set<String>,
    ): List<String> =
        when (kind) {
            AccessKind.BAN -> added.map(PlayerCommands::ban) + removed.map(PlayerCommands::unban)
            AccessKind.JOIN_WHEN_FULL ->
                added.map(PlayerCommands::allowToJoin) + removed.map(PlayerCommands::disallowToJoin)
            // The server reads these files itself.
            AccessKind.ADMIN, AccessKind.WHITELIST -> emptyList()
        }

    /** True when there is nothing to tell, or the running server took all of it. */
    private suspend fun send(
        server: Server,
        commands: List<String>,
    ): Boolean {
        val reachable = server.settings.administration.rconEnabled && isRunning(server)
        return commands.isEmpty() || (reachable && commands.all { rcon.execute(server, it).isSuccess })
    }
}

private fun AccessEntry.replaces(other: AccessEntry) =
    kind == other.kind && eosId == other.eosId && clusterId == other.clusterId
