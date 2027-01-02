@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.jobs.JobPhase
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi

/** How long things may take. */
data class JobTiming(
    val stop: Duration = 5.minutes,
    val start: Duration = 15.minutes,
    val update: Duration = 2.hours,
    val afterSave: Duration = 10.seconds,
    val minute: Duration = 1.minutes,
)

/** The servers a job reaches for. */
data class JobServers(
    val all: () -> Collection<Server>,
    val power: PowerCoordinator,
    val installs: InstallCoordinator,
    val rcon: RconService,
) {
    fun of(scope: Scope): List<Server> =
        when (scope) {
            Scope.Manager -> all().toList()
            is Scope.Cluster -> all().filter { it.cluster?.id?.toString() == scope.id }
            is Scope.Server -> all().filter { it.id.toString() == scope.id }
            is Scope.Group -> all().filter { it.id.toString() in scope.servers }
        }

    fun isRunning(server: Server) = power.getPowerState(server).value == PowerState.Running
}

internal class StepFailed(
    message: String,
) : Exception(message)

class JobRunner(
    private val appScope: CoroutineScope,
    private val servers: JobServers,
    private val backupRoot: () -> Path,
    timing: JobTiming = JobTiming(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    clock: () -> Long = System::currentTimeMillis,
) : Jobs {
    private val logger = KotlinLogging.logger {}
    private val state = MutableStateFlow<Map<Scope, JobProgress>>(emptyMap())
    override val progress: StateFlow<Map<Scope, JobProgress>> = state.asStateFlow()
    private val jobs = ConcurrentHashMap<Scope, Job>()
    private val power = PowerSteps(servers, timing) { scope, progress -> report(scope, progress) }
    private val files = BackupFiles(backupRoot)
    private val backups = BackupStep(servers, files, timing, clock)

    // Synchronized, so that two callers cannot both find the scope free.
    @Synchronized
    override fun run(
        scope: Scope,
        steps: List<Step>,
        quiet: Boolean,
        finished: (Boolean) -> Unit,
    ): Boolean {
        if (jobs[scope]?.isActive == true) return false
        jobs[scope] =
            appScope.launch(dispatcher) {
                var end: JobProgress? = null
                try {
                    var detail = ""
                    steps.forEach { detail = run(scope, it).ifEmpty { detail } }
                    end = JobProgress(JobPhase.DONE, detail = detail)
                } catch (e: CancellationException) {
                    end = JobProgress(JobPhase.CANCELLED)
                    throw e
                } catch (e: StepFailed) {
                    end = JobProgress(JobPhase.FAILED, detail = e.message.orEmpty())
                } catch (e: IOException) {
                    end = failed(scope, e)
                } catch (e: IllegalStateException) {
                    end = failed(scope, e)
                } finally {
                    // Whatever the caller keeps is up to date by the time the progress says it is over.
                    finished(end?.phase == JobPhase.DONE)
                    end?.let { report(scope, it, quiet) }
                }
            }
        return true
    }

    /** Returns what is worth saying about the step once the job is done. */
    private suspend fun run(
        scope: Scope,
        step: Step,
    ): String {
        val members = servers.of(scope)
        val running = members.filter(servers::isRunning)
        var said = ""
        when (step) {
            Step.Start -> power.start(scope, members - running.toSet())
            is Step.Stop -> power.stop(scope, running, step.warningMinutes)
            is Step.Restart -> power.restart(scope, members, running, step)
            is Step.Wait -> delay(step.seconds.seconds)
            Step.SaveWorld -> running.forEach { servers.rcon.execute(it, RconCommands.SAVE_WORLD) }
            is Step.Broadcast -> running.forEach { servers.rcon.execute(it, RconCommands.broadcast(step.message)) }
            is Step.Backup -> {
                report(scope, JobProgress(JobPhase.BACKING_UP))
                said = backups.run(members, step.kept)
            }
            is Step.Restore -> {
                report(scope, JobProgress(JobPhase.RESTORING))
                val server = members.singleOrNull() ?: throw StepFailed("The server is gone")
                said = backups.restore(server, step.backup)
            }
        }
        return said
    }

    override fun cancel(scope: Scope) {
        jobs[scope]?.cancel()
    }

    override fun backupFolder(scope: Scope): String {
        val folder = if (scope is Scope.Server) files.folder(scope.id) else files.root("servers")
        return folder.toString()
    }

    private fun failed(
        scope: Scope,
        cause: Exception,
    ): JobProgress {
        logger.error(cause) { "The job for ${scope.id} failed" }
        return JobProgress(JobPhase.FAILED, detail = cause.message.orEmpty())
    }

    private fun report(
        scope: Scope,
        progress: JobProgress,
        quiet: Boolean = false,
    ) {
        if (!quiet) state.update { it + (scope to progress) }
    }

    override fun shutdown() {
        jobs.values.forEach { it.cancel() }
    }
}
