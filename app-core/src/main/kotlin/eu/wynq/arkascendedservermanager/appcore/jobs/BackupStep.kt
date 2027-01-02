@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.core.files.ZipBackup
import kotlinx.coroutines.delay
import java.nio.file.Path
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.uuid.ExperimentalUuidApi

private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

/** Zips the saved worlds of servers, with the transfer data of the clusters they are in. */
internal class BackupStep(
    private val servers: JobServers,
    private val timing: JobTiming,
    private val clock: () -> Long,
) {
    /** Returns what to say about the backup that was written. */
    suspend fun run(
        members: List<Server>,
        folder: Path,
        kept: Int,
    ): String {
        val running = members.filter(servers::isRunning)
        running.forEach { servers.rcon.execute(it, RconCommands.SAVE_WORLD) }
        if (running.isNotEmpty()) delay(timing.afterSave)

        val worlds =
            members.associate {
                it.profileName to Path.of(it.installationLocation, "ShooterGame", "Saved", "SavedArks")
            }
        val time = Instant.ofEpochMilli(clock()).atZone(ZoneId.systemDefault())
        val target = folder.resolve("${STAMP.format(time)}.zip")
        val result = ZipBackup.write(worlds + transferData(members), target)
        if (result.files == 0) throw StepFailed("There is nothing to back up yet")

        ZipBackup.prune(target.parent, kept)
        val name = target.fileName.toString()
        return if (result.skipped > 0) "$name, ${result.skipped} files left out" else name
    }

    // ARK puts it under the cluster id, in some versions inside a clusters folder.
    private fun transferData(members: List<Server>): Map<String, Path> {
        val clusters = members.mapNotNull { it.cluster }.distinctBy { it.id }
        return buildMap {
            clusters.forEach { cluster ->
                val directory = cluster.directory ?: return@forEach
                // A backup of several clusters keeps their data apart.
                val suffix = if (clusters.size > 1) "-${cluster.gameId}" else ""
                put("cluster-data$suffix", Path.of(directory, cluster.gameId))
                put("cluster-data-clusters$suffix", Path.of(directory, "clusters", cluster.gameId))
            }
        }
    }
}
