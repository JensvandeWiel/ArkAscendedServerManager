@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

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

    val servers = serversService.servers

    fun getPowerState(server: Server): StateFlow<PowerState> = powerCoordinator.getPowerState(server)

    fun getInstallStatus(server: Server): StateFlow<InstallProgressSnapshot> = installCoordinator.getProgress(server.id)

    fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean =
        actionPolicy.canStartServer(
            server = server,
            powerState = powerState,
            installStatus = installStatus,
            isInstalled = serverInfoService.isInstalled(server),
            apiIsInstalled = serverInfoService.isApiInstalled(server),
            isOverseerInstalled = serverInfoService.isOverseerInstalled(server),
            overseerVersion = serverInfoService.getOverseerVersionString(server),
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

    fun startServer(server: Server) = powerCoordinator.startServer(server)

    fun stopServer(server: Server) = powerCoordinator.stopServer(server)

    fun killServer(server: Server) = powerCoordinator.killServer(server)

    fun cloneServer(server: Server) {
        serversService.cloneServer(server).onSuccess {
            logger.info { "Cloned server: ${server.profileName} (${server.id})" }
        }
    }

    fun onServerAddClicked() {
        val server = serversService.createServer()
        if (server != null) {
            onOpenServer(server.id)
            logger.info { "Created server and opened page: ${server.profileName} (${server.id})" }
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
