@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerOperation
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.model.Server
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class PowerCoordinatorImpl(
    private val appScope: CoroutineScope,
    private val backend: PowerBackend = RealPowerBackend(),
    private val eventBus: DomainEventBus = DomainEventBus(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val crashRestartDelayMs: Long = 5_000L,
) : PowerCoordinator {
    private val logger = KotlinLogging.logger {}
    private val powerStates = ConcurrentHashMap<Uuid, MutableStateFlow<PowerState>>()
    private val servers = ConcurrentHashMap<Uuid, Server>()
    private val applied = ConcurrentHashMap<Uuid, MutableStateFlow<Server?>>()
    private val pollingJobs = ConcurrentHashMap<Uuid, Job>()
    private val operationMutexes = ConcurrentHashMap<Uuid, Mutex>()
    private val bindLock = Any()

    override fun getPowerState(server: Server): StateFlow<PowerState> {
        val state = powerStates.computeIfAbsent(server.id) { MutableStateFlow(PowerState.Unknown) }
        bindServer(server, state)
        return state.asStateFlow()
    }

    override fun appliedConfig(server: Server): StateFlow<Server?> {
        applied[server.id]?.let { return it.asStateFlow() }
        val created = MutableStateFlow<Server?>(null)
        val config = applied.putIfAbsent(server.id, created) ?: created
        if (config === created) {
            appScope.launch(ioDispatcher) {
                backend
                    .readAppliedConfig(server)
                    .onSuccess { config.compareAndSet(null, it) }
                    .onFailure { logger.warn(it) { "Failed to read the applied config of ${server.profileName}" } }
            }
        }
        return config.asStateFlow()
    }

    override fun startServer(server: Server) {
        executePowerOperation(server, PowerOperation.START, ::startAndRemember, PowerState.Starting)
    }

    private suspend fun startAndRemember(server: Server): Result<Unit> =
        backend.startServer(server).onSuccess {
            applied.computeIfAbsent(server.id) { MutableStateFlow(null) }.value = server
            withContext(ioDispatcher) { backend.saveAppliedConfig(server) }
                .onFailure { logger.warn(it) { "Failed to save the applied config of ${server.profileName}" } }
        }

    override fun stopServer(server: Server) {
        executePowerOperation(server, PowerOperation.STOP, backend::stopServer, PowerState.Stopping)
    }

    override fun killServer(server: Server) {
        executePowerOperation(server, PowerOperation.KILL, backend::killServer, PowerState.Stopped)
    }

    override fun removeServer(serverId: Uuid) {
        synchronized(bindLock) {
            pollingJobs.remove(serverId)?.cancel()
            servers.remove(serverId)
            powerStates.remove(serverId)
            operationMutexes.remove(serverId)
            applied.remove(serverId)
        }
    }

    override fun shutdown() {
        synchronized(bindLock) {
            pollingJobs.values.forEach(Job::cancel)
            pollingJobs.clear()
            servers.clear()
        }
    }

    private fun bindServer(
        server: Server,
        state: MutableStateFlow<PowerState>,
    ) {
        synchronized(bindLock) {
            val currentServer = servers[server.id]
            val existingJob = pollingJobs[server.id]
            if (currentServer == server && existingJob?.isActive == true) return

            existingJob?.cancel()
            servers[server.id] = server

            pollingJobs[server.id] =
                appScope.launch {
                    try {
                        backend.pollPowerState(server, oldStateProvider = { state.value }).collect { polledState ->
                            val newState = mergePolledState(state.value, polledState)
                            state.value = newState

                            if (newState == PowerState.Crashed && server.settings.administration.restartAfterCrash) {
                                logger.info {
                                    "Server ${server.profileName} crashed, restarting in ${crashRestartDelayMs}ms..."
                                }
                                delay(crashRestartDelayMs)
                                startServer(server)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (t: Throwable) {
                        logger.error(t) { "Power polling failed for ${server.profileName} (${server.id})" }
                    }
                }
        }

        appScope.launch(ioDispatcher) {
            try {
                state.value = backend.getPowerState(server, state.value)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                logger.error(t) { "Failed to read power state for ${server.profileName} (${server.id})" }
            }
        }
    }

    private fun executePowerOperation(
        server: Server,
        operation: PowerOperation,
        action: suspend (Server) -> Result<Unit>,
        successState: PowerState,
    ) {
        val state = powerStates.computeIfAbsent(server.id) { MutableStateFlow(PowerState.Unknown) }
        bindServer(server, state)

        val mutex = operationMutexes.computeIfAbsent(server.id) { Mutex() }
        appScope.launch {
            mutex.withLock {
                val result = action(server)

                if (result.isSuccess) {
                    val oldState = state.value
                    state.value = successState
                    appScope.launch(ioDispatcher) {
                        backend.sendWebhook(server, oldState, successState).onFailure { cause ->
                            logger.error(cause) {
                                "Failed to send webhook for ${server.profileName} (${server.id}): ${cause.message}"
                            }
                            eventBus.emit(
                                DomainEvent.WebhookFailed(server.id.toString(), server.profileName, cause.message),
                            )
                        }
                    }
                    return@withLock
                }

                state.value = withContext(ioDispatcher) { backend.getPowerState(server, state.value) }
                val cause = result.exceptionOrNull()
                logger.error(cause) {
                    "Power operation $operation failed for ${server.profileName} (${server.id})"
                }
                eventBus.emit(
                    DomainEvent.PowerOperationFailed(
                        serverId = server.id.toString(),
                        profileName = server.profileName,
                        operation = operation,
                        reason = cause?.message,
                    ),
                )
            }
        }
    }

    private fun mergePolledState(
        currentState: PowerState,
        polledState: PowerState,
    ): PowerState {
        if (currentState == PowerState.Stopping && polledState == PowerState.Starting) {
            return PowerState.Stopping
        }
        return polledState
    }
}
