@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.jobs.JobPhase
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.uuid.ExperimentalUuidApi

private val LATE_WARNINGS = listOf(5, 1)

/** Takes servers down and up, one at a time. */
internal class PowerSteps(
    private val servers: JobServers,
    private val timing: JobTiming,
    private val report: (Scope, JobProgress) -> Unit,
) {
    suspend fun start(
        scope: Scope,
        down: List<Server>,
    ) = down.forEach { start(scope, it) }

    suspend fun stop(
        scope: Scope,
        running: List<Server>,
        warningMinutes: Int,
    ) {
        warn(scope, running, warningMinutes, "shutdown")
        running.forEach { stop(scope, it) }
    }

    suspend fun restart(
        scope: Scope,
        members: List<Server>,
        running: List<Server>,
        step: Step.Restart,
    ) {
        warn(scope, running, step.warningMinutes, "restart")
        val affected = if (step.update) members else running
        affected.forEach { server ->
            val wasRunning = server in running
            if (wasRunning) stop(scope, server)
            if (step.update) update(scope, server)
            if (wasRunning) start(scope, server)
        }
    }

    private suspend fun warn(
        scope: Scope,
        running: List<Server>,
        warningMinutes: Int,
        what: String,
    ) {
        if (warningMinutes <= 0 || running.isEmpty()) return
        val points = (listOf(warningMinutes) + LATE_WARNINGS.filter { it < warningMinutes }).distinct()
        points.forEachIndexed { index, minutes ->
            report(scope, JobProgress(JobPhase.WARNING, minutes = minutes))
            val message = RconCommands.broadcast("Server $what in $minutes min")
            running.forEach { servers.rcon.execute(it, message) }
            delay(timing.minute * (minutes - points.getOrElse(index + 1) { 0 }))
        }
    }

    private suspend fun start(
        scope: Scope,
        server: Server,
    ) {
        report(scope, JobProgress(JobPhase.STARTING, server.profileName))
        val state = servers.power.getPowerState(server)
        val wasCrashed = state.value == PowerState.Crashed
        servers.power.startServer(server)
        // A start that fails leaves a crashed server as it was, which is not worth the whole start time.
        if (wasCrashed) await(server, timing.minute, "did not start") { it != PowerState.Crashed }
        // A server that crashes while coming up ends the step, so that what watches for crashes can act again.
        await(server, timing.start, "did not come up") { it == PowerState.Running || it == PowerState.Crashed }
        if (state.value == PowerState.Crashed) throw StepFailed("${server.profileName} crashed while starting")
    }

    private suspend fun stop(
        scope: Scope,
        server: Server,
    ) {
        report(scope, JobProgress(JobPhase.STOPPING, server.profileName))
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

    private suspend fun update(
        scope: Scope,
        server: Server,
    ) {
        report(scope, JobProgress(JobPhase.UPDATING, server.profileName))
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
