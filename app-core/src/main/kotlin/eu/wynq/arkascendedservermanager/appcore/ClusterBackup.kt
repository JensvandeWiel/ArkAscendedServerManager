@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterSchedule
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.core.files.ZipBackup
import kotlinx.coroutines.delay
import java.nio.file.Path
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.uuid.ExperimentalUuidApi

private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

internal data class ZipTarget(
    val name: String,
    val skipped: Int,
)

/** Zips the saved worlds of a cluster's members with the data they share. */
internal class ClusterBackup(
    private val servers: MaintenanceServers,
    private val timing: MaintenanceTiming,
    private val clock: () -> Long,
) {
    suspend fun run(
        clusterId: String,
        folder: Path,
        schedule: ClusterSchedule,
    ): ZipTarget {
        val members = servers.members(clusterId)
        val running = members.filter(servers::isRunning)
        running.forEach { servers.rcon.execute(it, RconCommands.SAVE_WORLD) }
        if (running.isNotEmpty()) delay(timing.afterSave)

        val cluster = members.firstNotNullOfOrNull { it.cluster }
        val worlds =
            members.associate {
                it.profileName to Path.of(it.installationLocation, "ShooterGame", "Saved", "SavedArks")
            }
        // ARK puts the transfer data under the cluster id, in some versions inside a clusters folder.
        val shared =
            cluster?.directory?.let { directory ->
                mapOf(
                    "cluster-data" to Path.of(directory, cluster.gameId),
                    "cluster-data-clusters" to Path.of(directory, "clusters", cluster.gameId),
                )
            }
        val time = Instant.ofEpochMilli(clock()).atZone(ZoneId.systemDefault())
        val target = folder.resolve("${STAMP.format(time)}.zip")
        val result = ZipBackup.write(worlds + shared.orEmpty(), target)
        if (result.files == 0) throw StepFailed("There is nothing to back up yet")

        ZipBackup.prune(target.parent, schedule.backupsKept)
        val name = target.fileName.toString()
        return ZipTarget(name, result.skipped)
    }
}
