@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterSchedule
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.db.repositories.ScheduleStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ClusterMaintenanceTest {
    private val cluster = Cluster(Uuid.random(), "c", gameId = "mine")
    private val member =
        Server(
            id = Uuid.random(),
            profileName = "a",
            installationLocation = "C:\\Ark\\a",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
            cluster = cluster,
        )

    private class Recorder : Jobs {
        val ran = mutableListOf<List<Step>>()
        override val progress = MutableStateFlow(emptyMap<Scope, JobProgress>())

        override fun run(
            scope: Scope,
            steps: List<Step>,
            finished: (Boolean) -> Unit,
        ): Boolean {
            ran += steps
            finished(true)
            return true
        }

        override fun cancel(scope: Scope) = Unit

        override fun backupFolder(scope: Scope) = ""

        override fun shutdown() = Unit
    }

    private class Schedules : ScheduleStore {
        var stored = ClusterSchedule(backupEveryHours = 1, backupsKept = 2)

        override fun get(clusterId: Uuid) = Result.success(stored)

        override fun save(
            clusterId: Uuid,
            schedule: ClusterSchedule,
        ): Result<Unit> {
            stored = schedule
            return Result.success(Unit)
        }
    }

    @Test
    fun `a due backup runs once and is remembered`() {
        val scope = CoroutineScope(Job())
        val jobs = Recorder()
        val schedules = Schedules()
        val now = 10.hours.inWholeMilliseconds
        val maintenance = ClusterMaintenanceImpl(scope, jobs, { listOf(member) }, schedules, clock = { now })

        maintenance.runDue()
        maintenance.runDue()

        assertEquals(listOf<List<Step>>(listOf(Step.Backup(kept = 2))), jobs.ran)
        assertEquals(now, schedules.stored.lastBackupMillis)
        maintenance.shutdown()
        scope.cancel()
    }
}
