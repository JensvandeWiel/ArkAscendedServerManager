@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterMaintenance
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterSchedule
import eu.wynq.arkascendedservermanager.appapi.cluster.MaintenanceProgress
import eu.wynq.arkascendedservermanager.appapi.cluster.MaintenanceStep
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.core.db.repositories.ScheduleRepository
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface ScheduleRepositoryPort {
    fun get(clusterId: Uuid): Result<ClusterSchedule>

    fun save(
        clusterId: Uuid,
        schedule: ClusterSchedule,
    ): Result<Unit>
}

class ExposedScheduleRepositoryPort : ScheduleRepositoryPort {
    override fun get(clusterId: Uuid): Result<ClusterSchedule> = ScheduleRepository.get(clusterId)

    override fun save(
        clusterId: Uuid,
        schedule: ClusterSchedule,
    ): Result<Unit> = ScheduleRepository.save(clusterId, schedule)
}

/** How long things may take, and how often the schedules are looked at. */
data class MaintenanceTiming(
    val stop: Duration = 5.minutes,
    val start: Duration = 15.minutes,
    val update: Duration = 2.hours,
    val afterSave: Duration = 10.seconds,
    val tick: Duration = 30.seconds,
    val minute: Duration = 1.minutes,
)

internal class StepFailed(
    message: String,
) : Exception(message)

/** The servers a maintenance run reaches for. */
data class MaintenanceServers(
    val all: () -> Collection<Server>,
    val power: PowerCoordinator,
    val installs: InstallCoordinator,
    val rcon: RconService,
) {
    fun members(clusterId: String) = all().filter { it.cluster?.id?.toString() == clusterId }

    fun isRunning(server: Server) = power.getPowerState(server).value == PowerState.Running
}

class ClusterMaintenanceImpl(
    private val appScope: CoroutineScope,
    private val servers: MaintenanceServers,
    private val schedules: ScheduleRepositoryPort,
    private val backupRoot: () -> Path,
    private val timing: MaintenanceTiming = MaintenanceTiming(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : ClusterMaintenance {
    private val logger = KotlinLogging.logger {}
    private val state = MutableStateFlow<Map<String, MaintenanceProgress>>(emptyMap())
    override val progress: StateFlow<Map<String, MaintenanceProgress>> = state.asStateFlow()
    private val jobs = ConcurrentHashMap<String, Job>()
    private val saved = ConcurrentHashMap<String, Long>()
    private val attempted = ConcurrentHashMap<String, Long>()

    private val scheduler =
        appScope.launch(dispatcher) {
            while (isActive) {
                delay(timing.tick)
                runDue()
            }
        }

    private val rolling = RollingRestart(servers, timing, ::report)
    private val backups = ClusterBackup(servers, timing, clock)

    override fun schedule(clusterId: String): ClusterSchedule =
        schedules
            .get(Uuid.parse(clusterId))
            .onFailure { logger.warn(it) { "Could not read the schedule of cluster $clusterId" } }
            .getOrDefault(ClusterSchedule())

    override fun saveSchedule(
        clusterId: String,
        schedule: ClusterSchedule,
    ) {
        schedules.save(Uuid.parse(clusterId), schedule).onFailure {
            logger.error(it) { "Could not save the schedule of cluster $clusterId" }
        }
    }

    override fun restart(
        clusterId: String,
        update: Boolean,
        warningMinutes: Int,
    ) = run(clusterId) {
        val members = servers.members(clusterId)
        val running = members.filter(servers::isRunning)
        if (running.isNotEmpty()) rolling.warn(clusterId, running, warningMinutes)
        // Stopped servers are updated too, and stay stopped.
        val affected = if (update) members else running
        affected.forEach { rolling.restartOne(clusterId, it, update, wasRunning = it in running) }
        report(clusterId, MaintenanceProgress(MaintenanceStep.DONE))
    }

    override fun backupNow(clusterId: String) =
        run(clusterId) {
            report(clusterId, MaintenanceProgress(MaintenanceStep.BACKING_UP))
            val schedule = schedule(clusterId)
            val written = backups.run(clusterId, Path.of(backupFolder(clusterId)), schedule)
            saveSchedule(clusterId, schedule.copy(lastBackupMillis = clock()))
            val note = if (written.skipped > 0) "${written.name}, ${written.skipped} files left out" else written.name
            report(clusterId, MaintenanceProgress(MaintenanceStep.DONE, detail = note))
        }

    override fun cancel(clusterId: String) {
        jobs[clusterId]?.cancel()
    }

    // One thing at a time for a cluster.
    private fun run(
        clusterId: String,
        work: suspend () -> Unit,
    ) {
        if (jobs[clusterId]?.isActive == true) return
        jobs[clusterId] =
            appScope.launch(dispatcher) {
                try {
                    work()
                } catch (e: CancellationException) {
                    report(clusterId, MaintenanceProgress(MaintenanceStep.CANCELLED))
                    throw e
                } catch (e: StepFailed) {
                    report(clusterId, MaintenanceProgress(MaintenanceStep.FAILED, detail = e.message.orEmpty()))
                } catch (e: IOException) {
                    failed(clusterId, e)
                } catch (e: IllegalStateException) {
                    failed(clusterId, e)
                }
            }
    }

    private fun failed(
        clusterId: String,
        cause: Exception,
    ) {
        logger.error(cause) { "Maintenance of cluster $clusterId failed" }
        report(clusterId, MaintenanceProgress(MaintenanceStep.FAILED, detail = cause.message.orEmpty()))
    }

    private fun report(
        clusterId: String,
        progress: MaintenanceProgress,
    ) = state.update { it + (clusterId to progress) }

    override fun backupFolder(clusterId: String): String = backupRoot().resolve(clusterId).toString()

    internal suspend fun runDue() {
        val clusters = servers.all().mapNotNull { it.cluster?.id?.toString() }.distinct()
        clusters.forEach { clusterId ->
            val schedule = schedule(clusterId)
            val now = clock()
            if (schedule.saveEveryMinutes > 0) {
                val last = saved.getOrPut(clusterId) { now }
                if (now - last >= schedule.saveEveryMinutes.minutes.inWholeMilliseconds) {
                    saved[clusterId] = now
                    servers.members(clusterId).filter(servers::isRunning).forEach {
                        servers.rcon.execute(it, RconCommands.SAVE_WORLD)
                    }
                }
            }
            val every = schedule.backupEveryHours.hours.inWholeMilliseconds
            // A backup that fails waits its turn like one that worked.
            val since = now - maxOf(schedule.lastBackupMillis, attempted[clusterId] ?: 0)
            if (every > 0 && since >= every) {
                attempted[clusterId] = now
                backupNow(clusterId)
            }
        }
    }

    override fun shutdown() {
        scheduler.cancel()
        jobs.values.forEach { it.cancel() }
    }
}
