@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterMaintenance
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterSchedule
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.db.repositories.ScheduleStore
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ClusterMaintenanceImpl(
    appScope: CoroutineScope,
    private val jobs: Jobs,
    private val servers: () -> Collection<Server>,
    private val schedules: ScheduleStore,
    private val tick: Duration = 30.seconds,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : ClusterMaintenance {
    private val logger = KotlinLogging.logger {}
    private val saved = ConcurrentHashMap<String, Long>()
    private val attempted = ConcurrentHashMap<String, Long>()

    private val scheduler =
        appScope.launch(dispatcher) {
            while (isActive) {
                delay(tick)
                runDue()
            }
        }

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

    override fun backupNow(clusterId: String) {
        run(clusterId, listOf(backup(clusterId)))
    }

    private fun backup(clusterId: String) = Step.Backup(schedule(clusterId).backupsKept)

    // A save and a backup that are due together are one job, as a cluster does one thing at a time.
    private fun run(
        clusterId: String,
        steps: List<Step>,
    ): Boolean {
        val backsUp = steps.any { it is Step.Backup }
        return jobs.run(Scope.Cluster(clusterId), steps, quiet = !backsUp) { worked ->
            if (worked && backsUp) saveSchedule(clusterId, schedule(clusterId).copy(lastBackupMillis = clock()))
        }
    }

    internal fun runDue() {
        servers().mapNotNull { it.cluster?.id?.toString() }.distinct().forEach(::runDue)
    }

    private fun runDue(clusterId: String) {
        val schedule = schedule(clusterId)
        val now = clock()
        val lastSave = saved.getOrPut(clusterId) { now }
        val saveEvery = schedule.saveEveryMinutes.minutes.inWholeMilliseconds
        val savesNow = saveEvery > 0 && now - lastSave >= saveEvery
        val backupEvery = schedule.backupEveryHours.hours.inWholeMilliseconds
        // A backup that fails waits its turn like one that worked.
        val sinceBackup = now - maxOf(schedule.lastBackupMillis, attempted[clusterId] ?: 0)
        val backsUpNow = backupEvery > 0 && sinceBackup >= backupEvery

        val steps = listOfNotNull(Step.SaveWorld.takeIf { savesNow }, backup(clusterId).takeIf { backsUpNow })
        // What could not start, because the cluster is busy, is still due at the next tick.
        if (steps.isNotEmpty() && run(clusterId, steps)) {
            if (savesNow) saved[clusterId] = now
            if (backsUpNow) attempted[clusterId] = now
        }
    }

    override fun shutdown() {
        scheduler.cancel()
    }
}
