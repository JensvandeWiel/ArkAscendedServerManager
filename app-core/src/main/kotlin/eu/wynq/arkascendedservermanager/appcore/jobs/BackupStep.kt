@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.core.files.ZipBackup
import kotlinx.coroutines.delay
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.name
import kotlin.uuid.ExperimentalUuidApi

private const val DEFAULT_SAVES = "SavedArks"

/** Zips the saved world of each server, with the transfer data of its cluster, and puts one back. */
internal class BackupStep(
    private val servers: JobServers,
    private val files: BackupFiles,
    private val timing: JobTiming,
    private val clock: () -> Long,
) {
    /** Returns what to say about the backups that were written. */
    suspend fun run(
        members: List<Server>,
        kept: Int,
    ): String {
        val running = members.filter(servers::isRunning)
        running.forEach { servers.rcon.execute(it, RconCommands.SAVE_WORLD) }
        if (running.isNotEmpty()) delay(timing.afterSave)

        var skipped = 0
        val written =
            members.mapNotNull { server ->
                val target = files.next(server.id.toString(), clock(), beforeRestore = false)
                val result = ZipBackup.write(mapOf(WORLD to world(server)) + transferData(server), target)
                skipped += result.skipped
                if (result.files == 0) return@mapNotNull null
                ZipBackup.prune(target.parent, kept)
                target.name
            }
        if (written.isEmpty()) throw StepFailed("There is nothing to back up yet")

        val name = written.singleOrNull() ?: "${written.size} servers"
        return if (skipped > 0) "$name, $skipped files left out" else name
    }

    /** The current world is backed up first, and is only replaced once the backup is read in full. */
    fun restore(
        server: Server,
        backup: String,
    ): String {
        val state = servers.power.getPowerState(server).value
        ensure(state == PowerState.Stopped || state == PowerState.Crashed) {
            "Stop ${server.profileName} before restoring a backup"
        }
        val found = checkNotNull(files.list(server).firstOrNull { it.id == backup }) { "The backup is gone" }
        val zip = files.path(found)
        val world = world(server)
        val restoring = world.resolveSibling("${world.name}.restoring")
        val previous = world.resolveSibling("${world.name}.previous")
        ensure(!previous.exists()) { "$previous is left from an earlier restore; check it first" }

        clear(restoring)
        val folder = if (found.shared) server.profileName else WORLD
        ensure(ZipBackup.extract(zip, folder, restoring) > 0) { "The backup holds no world" }

        val way = files.next(server.id.toString(), clock(), beforeRestore = true)
        ensure(ZipBackup.write(mapOf(WORLD to world), way).skipped == 0) {
            "The current world could not be backed up in full, so nothing was changed"
        }
        swap(world, restoring, previous)
        return zip.name
    }

    private fun swap(
        world: Path,
        restoring: Path,
        previous: Path,
    ) {
        if (world.exists()) Files.move(world, previous, StandardCopyOption.ATOMIC_MOVE)
        try {
            Files.move(restoring, world, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: IOException) {
            if (previous.exists()) Files.move(previous, world, StandardCopyOption.ATOMIC_MOVE)
            throw e
        }
        clear(previous)
    }

    private fun clear(folder: Path) {
        ensure(!folder.isDirectory() || folder.toFile().deleteRecursively()) { "Could not remove $folder" }
    }

    // A server with its own save directory keeps its world there instead.
    private fun world(server: Server): Path {
        val saved = Path.of(server.installationLocation, "ShooterGame", "Saved").normalize()
        val name =
            server.settings.administration.altSaveDirectoryName
                ?.takeIf { it.isNotBlank() } ?: DEFAULT_SAVES
        val world = saved.resolve(name).normalize()
        ensure(world.parent == saved) { "$name is not a save directory of ${server.profileName}" }
        return world
    }

    // ARK puts it under the cluster id, in some versions inside a clusters folder.
    private fun transferData(server: Server): Map<String, Path> {
        val cluster = server.cluster
        val directory = cluster?.directory ?: return emptyMap()
        return mapOf(
            "cluster-data" to Path.of(directory, cluster.gameId),
            "cluster-data-clusters" to Path.of(directory, "clusters", cluster.gameId),
        )
    }
}

private inline fun ensure(
    holds: Boolean,
    otherwise: () -> String,
) {
    if (!holds) throw StepFailed(otherwise())
}
