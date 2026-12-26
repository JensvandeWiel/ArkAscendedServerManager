@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.core.db.models.Server
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface InstallCoordinator {
    fun getProgress(serverId: Uuid): StateFlow<InstallProgressSnapshot>

    fun startInstall(server: Server)
}

class InstallCoordinatorImpl(
    private val settingsService: SettingsApi,
    private val appScope: CoroutineScope,
    private val appVersionProvider: () -> String,
    private val backend: InstallBackend = RealInstallBackend(),
    private val eventBus: DomainEventBus = DomainEventBus(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : InstallCoordinator {
    private val logger = KotlinLogging.logger {}
    private val states = ConcurrentHashMap<Uuid, MutableStateFlow<InstallProgressSnapshot>>()
    private val installLock = Any()

    override fun getProgress(serverId: Uuid): StateFlow<InstallProgressSnapshot> =
        states.computeIfAbsent(serverId) { MutableStateFlow(InstallProgressSnapshot.Idle) }.asStateFlow()

    override fun startInstall(server: Server) {
        val state = states.computeIfAbsent(server.id) { MutableStateFlow(InstallProgressSnapshot.Idle) }
        val steamCmdPath: String
        synchronized(installLock) {
            if (state.value.isInstalling()) return
            steamCmdPath =
                settingsService.settings.value
                    ?.steamcmdPath
                    .orEmpty()
            if (!backend.hasValidSteamCmd(steamCmdPath)) {
                logger.warn { "SteamCMD path not configured for ${server.profileName} (${server.id})" }
                state.value = InstallProgressSnapshot.Failed("SteamCMD path is not configured")
                eventBus.emit(DomainEvent.InstallSteamCmdNotConfigured(server.id.toString(), server.profileName))
                return
            }
            state.value = InstallProgressSnapshot.Preparing
        }

        appScope.launch {
            try {
                backend
                    .install(server, steamCmdPath, appVersionProvider())
                    .flowOn(ioDispatcher)
                    .collect { progress ->
                        // Preserve terminal failure state instead of overwriting it with Idle.
                        state.value = progress
                        when (progress) {
                            InstallProgressSnapshot.Done -> {
                                logger.info { "Install completed for ${server.profileName} (${server.id})" }
                                eventBus.emit(DomainEvent.InstallCompleted(server.id.toString(), server.profileName))
                            }
                            is InstallProgressSnapshot.Failed -> {
                                logger.error {
                                    "Install failed for ${server.profileName} (${server.id}): ${progress.reason}"
                                }
                                eventBus.emit(
                                    DomainEvent.InstallFailed(
                                        server.id.toString(),
                                        server.profileName,
                                        progress.reason,
                                    ),
                                )
                            }
                            else -> Unit
                        }
                    }
            } catch (e: CancellationException) {
                synchronized(installLock) {
                    if (state.value.isInstalling()) {
                        state.value = InstallProgressSnapshot.Idle
                    }
                }
                throw e
            } catch (t: Throwable) {
                val reason = t.message ?: t::class.simpleName ?: "Unknown error"
                logger.error(t) { "Install flow failed for ${server.profileName} (${server.id})" }
                state.value = InstallProgressSnapshot.Failed(reason)
                eventBus.emit(DomainEvent.InstallFailed(server.id.toString(), server.profileName, reason))
            }
        }
    }
}
