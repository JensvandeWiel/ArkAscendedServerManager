@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.cluster.MaintenanceProgress
import eu.wynq.arkascendedservermanager.appapi.cluster.MaintenanceStep
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.ExperimentalUuidApi

private val LATE_WARNINGS = listOf(5, 1)

/** Takes the members of a cluster down and up again, one at a time. */
internal class RollingRestart(
    private val servers: MaintenanceServers,
    private val timing: MaintenanceTiming,
    private val report: (String, MaintenanceProgress) -> Unit,
) {
    suspend fun warn(
        clusterId: String,
        running: List<Server>,
        warningMinutes: Int,
    ) {
        if (warningMinutes <= 0) return
        val points = (listOf(warningMinutes) + LATE_WARNINGS.filter { it < warningMinutes }).distinct()
        points.forEachIndexed { index, minutes ->
            report(clusterId, MaintenanceProgress(MaintenanceStep.WARNING, minutes = minutes))
            val message = RconCommands.broadcast("Server restart in $minutes min")
            running.forEach { servers.rcon.execute(it, message) }
            delay(timing.minute * (minutes - points.getOrElse(index + 1) { 0 }))
        }
    }

    suspend fun restartOne(
        clusterId: String,
        server: Server,
        update: Boolean,
        wasRunning: Boolean,
    ) {
        if (wasRunning) stop(clusterId, server)
        if (update) install(clusterId, server)
        if (wasRunning) {
            report(clusterId, MaintenanceProgress(MaintenanceStep.STARTING, server.profileName))
            servers.power.startServer(server)
            await(server, timing.start, "did not come back up") { it == PowerState.Running }
        }
    }

    private suspend fun stop(
        clusterId: String,
        server: Server,
    ) {
        report(clusterId, MaintenanceProgress(MaintenanceStep.STOPPING, server.profileName))
        servers.rcon.execute(server, RconCommands.SAVE_WORLD).onFailure {
            throw StepFailed("${server.profileName} could not save its world")
        }
        servers.power.stopServer(server)
        await(server, timing.stop, "did not stop") { it == PowerState.Stopped || it == PowerState.Crashed }
    }

    private suspend fun await(
        server: Server,
        limit: Duration,
        failure: String,
        reached: (PowerState) -> Boolean,
    ) {
        withTimeoutOrNull(limit) { servers.power.getPowerState(server).first(reached) }
            ?: throw StepFailed("${server.profileName} $failure")
    }

    private suspend fun install(
        clusterId: String,
        server: Server,
    ) {
        report(clusterId, MaintenanceProgress(MaintenanceStep.UPDATING, server.profileName))
        servers.installs.startInstall(server)
        val end =
            withTimeoutOrNull(timing.update) {
                servers.installs.getProgress(server.id).first {
                    it is InstallProgressSnapshot.Done || it is InstallProgressSnapshot.Failed
                }
            }
        if (end !is InstallProgressSnapshot.Done) throw StepFailed("${server.profileName} could not be updated")
    }
}
