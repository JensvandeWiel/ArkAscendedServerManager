@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.jobs.Backup
import eu.wynq.arkascendedservermanager.appapi.jobs.Backups
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.files.ZipBackup
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.io.path.exists
import kotlin.io.path.fileSize
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.uuid.ExperimentalUuidApi

private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
private const val STAMP_LENGTH = 15
private const val SERVERS = "servers"

/** The folder of the world in a backup of one server. */
internal const val WORLD = "world"

/** The backups on disk: one folder per server, and the shared zips earlier versions wrote per cluster. */
class BackupFiles(
    private val root: () -> Path,
) : Backups {
    fun folder(serverId: String): Path = root().resolve(SERVERS).resolve(serverId)

    fun root(id: String): Path = root().resolve(id)

    fun path(backup: Backup): Path {
        val base = root().toAbsolutePath().normalize()
        val path = base.resolve(backup.id).normalize()
        if (!path.startsWith(base)) throw IOException("${backup.id} is not a backup")
        return path
    }

    /** A name for a backup taken now that no other backup of the server has. */
    fun next(
        serverId: String,
        atMillis: Long,
        beforeRestore: Boolean,
    ): Path {
        val suffix = if (beforeRestore) ZipBackup.BEFORE_RESTORE else ""
        var time = Instant.ofEpochMilli(atMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        while (taken(serverId, STAMP.format(time))) time = time.plusSeconds(1)
        return folder(serverId).resolve("${STAMP.format(time)}$suffix.zip")
    }

    private fun taken(
        serverId: String,
        stamp: String,
    ) = zips(folder(serverId)).any { it.name.startsWith(stamp) }

    override fun list(server: Server): List<Backup> {
        val own = zips(folder(server.id.toString())).map { backup(it) }
        val earlier =
            root()
                .takeIf { it.isDirectory() }
                ?.listDirectoryEntries()
                .orEmpty()
                .filter { it.isDirectory() && it.name != SERVERS }
                .flatMap { zips(it) }
                .filter { holds(it, server.profileName) }
                .map { backup(it).copy(shared = true) }
        return (own + earlier).sortedByDescending { it.takenAtMillis }
    }

    override fun keep(
        backup: Backup,
        kept: Boolean,
    ) {
        if (backup.shared || backup.kept == kept) return
        val path = path(backup)
        val stem = path.name.removeSuffix(ZipBackup.KEPT).removeSuffix(".zip")
        val renamed = path.resolveSibling(if (kept) "$stem${ZipBackup.KEPT}" else "$stem.zip")
        if (path.exists()) Files.move(path, renamed)
    }

    override fun delete(backup: Backup) {
        if (!backup.shared) Files.deleteIfExists(path(backup))
    }

    private fun zips(folder: Path): List<Path> =
        if (folder.isDirectory()) folder.listDirectoryEntries("*.zip") else emptyList()

    private fun backup(zip: Path) =
        Backup(
            id = root().relativize(zip).invariantSeparatorsPathString,
            takenAtMillis = takenAt(zip),
            bytes = zip.fileSize(),
            kept = zip.name.endsWith(ZipBackup.KEPT),
            beforeRestore = ZipBackup.BEFORE_RESTORE in zip.name,
        )
}

// A zip that cannot be opened is not offered to restore.
private fun holds(
    zip: Path,
    profileName: String,
) = runCatching { ZipBackup.hasFolder(zip, profileName) }.getOrDefault(false)

private fun takenAt(zip: Path): Long =
    try {
        LocalDateTime
            .parse(zip.name.take(STAMP_LENGTH), STAMP)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    } catch (_: DateTimeParseException) {
        zip.getLastModifiedTime().toMillis()
    }
