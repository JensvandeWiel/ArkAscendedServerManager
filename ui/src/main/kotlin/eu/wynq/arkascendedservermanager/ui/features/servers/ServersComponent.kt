@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.MetricsCoordinator
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.awt.Desktop
import java.io.File
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.update as updateFlow

class ServersComponent(
    componentContext: ComponentContext,
    private val onOpenServer: (Uuid) -> Unit,
) : ComponentContext by componentContext,
    KoinComponent {
    private val logger = KotlinLogging.logger {}
    private val serversService: ServersService by inject()
    private val powerCoordinator: PowerCoordinator by inject()
    private val installCoordinator: InstallCoordinator by inject()
    private val serverInfoService: ServerInfoService by inject()
    private val actionPolicy: ServerActionPolicy by inject()
    private val _model: MutableValue<ServersModel> = MutableValue(ServersModel())
    val model: Value<ServersModel> get() = _model

    // Not read on construction: the first page is made before the services are.
    val servers get() = serversService.servers
    private val appScope: CoroutineScope by inject()
    private val settingsService: SettingsApi by inject()
    private val metricsCoordinator: MetricsCoordinator by inject()
    private val _statuses = MutableStateFlow<Map<Uuid, ServerStatus>>(emptyMap())
    val statuses: StateFlow<Map<Uuid, ServerStatus>> get() = _statuses

    /** Reads the installs from disk, then asks which have an update; Steam's latest build is cached. */
    suspend fun refreshStatuses() {
        val current = servers.value.values.toList()
        current.forEach { readStatus(it) }
        val steamCmdPath = settingsService.settings.value?.steamcmdPath
        current.filter { _statuses.value[it.id]?.isInstalled == true }.forEach { server ->
            val hasUpdate =
                withContext(Dispatchers.IO) { serverInfoService.canUpdateGame(server, steamCmdPath) }
                    .getOrDefault(false)
            _statuses.updateFlow { all ->
                all[server.id]?.let { all + (server.id to it.copy(hasUpdate = hasUpdate)) } ?: all
            }
        }
    }

    fun refresh(server: Server) {
        appScope.launch { readStatus(server) }
    }

    private suspend fun readStatus(server: Server) {
        val info = withContext(Dispatchers.IO) { serverInfoService.readInstallationInfo(server) }
        val status =
            ServerStatus(
                isInstalled = info.isInstalled,
                apiIsInstalled = info.apiIsInstalled,
                isOverseerInstalled = info.overseerIsInstalled,
                overseerVersion = info.overseerVersion,
                version = info.version,
                hasUpdate = _statuses.value[server.id]?.hasUpdate == true,
            )
        _statuses.updateFlow { it + (server.id to status) }
    }

    fun metrics(server: Server): StateFlow<List<MetricsSample>> = metricsCoordinator.history(server)

    fun canInstall(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = actionPolicy.canUpdateOrInstallServer(powerState, installStatus)

    fun install(server: Server) = installCoordinator.startInstall(server)

    fun openServerDir(server: Server) {
        runCatching { Desktop.getDesktop().open(File(server.installationLocation)) }
            .onFailure { logger.warn(it) { "Failed to open ${server.installationLocation}" } }
    }

    fun onDeleteClicked(server: Server) {
        _model.update { it.copy(serverToDelete = server) }
    }

    fun onDeleteDismissed() {
        _model.update { it.copy(serverToDelete = null) }
    }

    fun onDeleteConfirmed() {
        _model.value.serverToDelete?.let { serversService.deleteServer(it) }
        onDeleteDismissed()
    }

    fun getPowerState(server: Server): StateFlow<PowerState> = powerCoordinator.getPowerState(server)

    fun getInstallStatus(server: Server): StateFlow<InstallProgressSnapshot> = installCoordinator.getProgress(server.id)

    fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
        status: ServerStatus,
    ): Boolean =
        actionPolicy.canStartServer(
            server = server,
            powerState = powerState,
            installStatus = installStatus,
            isInstalled = status.isInstalled,
            apiIsInstalled = status.apiIsInstalled,
            isOverseerInstalled = status.isOverseerInstalled,
            overseerVersion = status.overseerVersion,
            currentAppVersion = AppBuildInfo.version,
        )

    fun canStopServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = actionPolicy.canStopServer(powerState, installStatus)

    fun canKillServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = actionPolicy.canKillServer(powerState, installStatus)

    fun isInstalledAtPath(path: String): Result<Boolean> = serverInfoService.isInstalledAtPath(path)

    fun appliedConfig(server: Server): StateFlow<Server?> = powerCoordinator.appliedConfig(server)

    fun startServer(server: Server) = powerCoordinator.startServer(server)

    fun stopServer(server: Server) = powerCoordinator.stopServer(server)

    fun killServer(server: Server) = powerCoordinator.killServer(server)

    fun cloneServer(server: Server) {
        serversService.cloneServer(server).onSuccess {
            logger.info { "Cloned server: ${server.profileName} (${server.id})" }
        }
    }

    val dataPath: String get() =
        settingsService.settings.value
            ?.dataPath
            .orEmpty()

    fun onServerAddClicked() = _model.update { it.copy(newServerDialogOpen = true) }

    fun onNewServerDialogDismissed() = _model.update { it.copy(newServerDialogOpen = false) }

    /** A folder another server uses, or that already has one in it, cannot take a new one. */
    fun isFolderTaken(folder: String): Boolean =
        servers.value.values.any { it.installationLocation.equals(folder, ignoreCase = true) } ||
            serverInfoService.isInstalledAtPath(folder).getOrDefault(false)

    fun createServer(new: NewServer) {
        onNewServerDialogDismissed()
        serversService.createServer(new)?.let { server ->
            logger.info { "Created server: ${server.profileName} (${server.id})" }
            onOpenServer(server.id)
        }
    }

    fun onServerClicked(server: Server) {
        onOpenServer(server.id)
        logger.info { "Server card clicked: ${server.profileName} (${server.id})" }
    }

    fun onImportServerClicked() {
        _model.update { it.copy(importServersDialogOpen = true) }
    }

    fun onImportServersDialogDismissed() {
        _model.update { it.copy(importServersDialogOpen = false) }
    }

    fun importServer(path: String) {
        _model.update { it.copy(importServersDialogOpen = false) }
        val server = serversService.importServer(path)
        if (server.isFailure) {
            logger.error(server.exceptionOrNull()) { "Failed to import server from path $path" }
            return
        }
        onOpenServer(server.getOrThrow().id)
    }
}
