@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import com.arkivanov.decompose.value.Value
import eu.wynq.arkascendedservermanager.appapi.HostCapacity
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.MetricsCoordinator
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi

/** The power buttons of one server, and what they say. */
class ServerPower(
    private val model: Value<ServerModel>,
    private val powerCoordinator: PowerCoordinator,
    private val actionPolicy: ServerActionPolicy,
    private val metricsCoordinator: MetricsCoordinator,
) {
    private var _serverPowerState: StateFlow<PowerState> = MutableStateFlow(PowerState.Unknown)

    val serverPowerState: StateFlow<PowerState> get() = _serverPowerState

    val capacity: HostCapacity get() = metricsCoordinator.capacity

    fun metrics(server: Server): StateFlow<List<MetricsSample>> = metricsCoordinator.history(server)

    fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean =
        actionPolicy.canStartServer(
            server = server,
            powerState = powerState,
            installStatus = installStatus,
            isInstalled = model.value.isInstalled,
            apiIsInstalled = model.value.apiIsInstalled,
            isOverseerInstalled = model.value.isOverseerInstalled,
            overseerVersion = model.value.overseerVersion,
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

    fun appliedConfig(server: Server): StateFlow<Server?> = powerCoordinator.appliedConfig(server)

    // The files on disk hold what is saved, so that is what starts.
    fun startServer() {
        model.value.initialServer?.let(powerCoordinator::startServer)
    }

    fun stopServer() {
        model.value.server?.let(powerCoordinator::stopServer)
    }

    fun killServer() {
        model.value.server?.let(powerCoordinator::killServer)
    }

    fun bind(server: Server) {
        _serverPowerState = powerCoordinator.getPowerState(server)
    }
}
