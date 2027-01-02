@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.validation.errors
import eu.wynq.arkascendedservermanager.appapi.validation.issues
import eu.wynq.arkascendedservermanager.core.db.repositories.ServerStore
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ServersServiceImpl(
    private val repository: ServerStore,
    private val eventBus: DomainEventBus = DomainEventBus(),
    private val onServerDeleted: (Uuid) -> Unit = {},
    loadOnInit: Boolean = true,
    private val prepare: (Server) -> Server = { it },
    private val onCloned: (from: Uuid, to: Uuid) -> Unit = { _, _ -> },
) : ServersService {
    private val logger = KotlinLogging.logger {}
    private val _servers = MutableStateFlow<Map<Uuid, Server>>(emptyMap())
    override val servers: StateFlow<Map<Uuid, Server>> = _servers.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    init {
        if (loadOnInit) {
            loadServers()
        }
    }

    override fun loadServers() {
        repository
            .getServers()
            .onSuccess { list ->
                _servers.value = list.associateBy { it.id }
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to load servers" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ServerOperationFailed("load", null, cause.message))
            }
    }

    override fun createServer(new: NewServer): Server? =
        repository.createServer(new).mapCatching(::prepared).fold(
            onSuccess = { created ->
                _servers.value = _servers.value + (created.id to created)
                _error.value = null
                created
            },
            onFailure = { cause ->
                logger.error(cause) { "Failed to create server" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ServerOperationFailed("create", null, cause.message))
                null
            },
        )

    private fun prepared(created: Server): Server {
        val ready = prepare(created)
        if (ready != created) repository.saveServer(ready).getOrThrow()
        return ready
    }

    override fun importServer(path: String): Result<Server> =
        repository
            .importServer(path)
            .onSuccess { imported ->
                _servers.value = _servers.value + (imported.id to imported)
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to import server from path $path" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ServerOperationFailed("import", null, cause.message))
            }

    override fun getServer(serverId: Uuid): Result<Server> {
        servers.value[serverId]?.let { return Result.success(it) }
        logger.warn { "Server not found: $serverId" }
        return Result.failure(NoSuchElementException("Server not found: $serverId"))
    }

    override fun deleteServer(server: Server): Result<Unit> =
        repository
            .deleteServer(server)
            .onSuccess {
                _servers.value = _servers.value - server.id
                _error.value = null
                onServerDeleted(server.id)
            }.onFailure { cause ->
                logger.error(cause) { "Failed to delete server ${server.profileName} (${server.id})" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ServerOperationFailed("delete", server.id.toString(), cause.message))
            }

    override fun updateServer(server: Server): Result<Unit> =
        checkNothingBroke(server)
            .mapCatching { repository.saveServer(server).getOrThrow() }
            .onSuccess {
                _servers.value = _servers.value + (server.id to server)
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to save server ${server.profileName} (${server.id})" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ServerOperationFailed("update", server.id.toString(), cause.message))
            }

    // A server that was already broken on disk can still be renamed or moved, but nothing may break it further.
    private fun checkNothingBroke(server: Server): Result<Unit> {
        val before =
            servers.value[server.id]
                ?.issues()
                ?.errors
                .orEmpty()
        val broken = server.issues().errors - before.toSet()
        if (broken.isEmpty()) return Result.success(Unit)
        val names = broken.joinToString { it.property.name }
        return Result.failure(IllegalArgumentException("${server.profileName} has invalid values for $names"))
    }

    override fun cloneServer(server: Server): Result<Server> =
        repository
            .cloneServer(server)
            .onSuccess { cloned ->
                onCloned(server.id, cloned.id)
                _servers.value = _servers.value + (cloned.id to cloned)
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to clone server ${server.profileName} (${server.id})" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ServerOperationFailed("clone", server.id.toString(), cause.message))
            }
}
