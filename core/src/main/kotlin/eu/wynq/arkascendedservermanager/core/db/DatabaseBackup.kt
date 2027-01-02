package eu.wynq.arkascendedservermanager.core.db

import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

private const val KEPT = 5
private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")

/** Copies of the database file, taken before it is opened and migrated. */
object DatabaseBackup {
    private val logger = KotlinLogging.logger {}

    fun backup(
        database: Path,
        directory: Path = database.resolveSibling("backups"),
        now: LocalDateTime = LocalDateTime.now(),
    ): Path? {
        if (!Files.exists(database)) return null
        return try {
            Files.createDirectories(directory)
            val copy = directory.resolve("${STAMP.format(now)}-${database.name}")
            Files.copy(database, copy, StandardCopyOption.REPLACE_EXISTING)
            directory
                .listDirectoryEntries("*-${database.name}")
                .sortedByDescending { it.name }
                .drop(KEPT)
                .forEach(Files::delete)
            copy
        } catch (e: IOException) {
            // Another instance holds the file. Starting goes on, and fails on its own if it has to.
            logger.warn(e) { "Could not back up the database" }
            null
        }
    }
}
