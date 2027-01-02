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
        val kept = schedule(clusterId).backupsKept
        jobs.run(Scope.Cluster(clusterId), listOf(Step.Backup(kept))) { worked ->
            if (worked) saveSchedule(clusterId, schedule(clusterId).copy(lastBackupMillis = clock()))
        }
    }

    internal fun runDue() {
        val clusters = servers().mapNotNull { it.cluster?.id?.toString() }.distinct()
        clusters.forEach { clusterId ->
            val schedule = schedule(clusterId)
            val now = clock()
            if (schedule.saveEveryMinutes > 0) {
                val last = saved.getOrPut(clusterId) { now }
                if (now - last >= schedule.saveEveryMinutes.minutes.inWholeMilliseconds) {
                    saved[clusterId] = now
                    jobs.run(Scope.Cluster(clusterId), listOf(Step.SaveWorld))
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
    }
}
