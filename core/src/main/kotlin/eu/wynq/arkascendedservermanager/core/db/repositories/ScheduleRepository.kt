@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.repositories

import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterSchedule
import eu.wynq.arkascendedservermanager.core.db.models.ClustersTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object ScheduleRepository : ScheduleStore {
    override fun get(clusterId: Uuid): Result<ClusterSchedule> =
        runCatching {
            transaction {
                ClustersTable
                    .selectAll()
                    .where { ClustersTable.id eq clusterId }
                    .map {
                        ClusterSchedule(
                            saveEveryMinutes = it[ClustersTable.saveEveryMinutes],
                            backupEveryHours = it[ClustersTable.backupEveryHours],
                            backupsKept = it[ClustersTable.backupsKept],
                            lastBackupMillis = it[ClustersTable.lastBackup],
                        )
                    }.singleOrNull() ?: ClusterSchedule()
            }
        }

    override fun save(
        clusterId: Uuid,
        schedule: ClusterSchedule,
    ): Result<Unit> =
        runCatching {
            transaction {
                ClustersTable.update({ ClustersTable.id eq clusterId }) {
                    it[saveEveryMinutes] = schedule.saveEveryMinutes
                    it[backupEveryHours] = schedule.backupEveryHours
                    it[backupsKept] = schedule.backupsKept
                    it[lastBackup] = schedule.lastBackupMillis
                }
            }
        }
}
