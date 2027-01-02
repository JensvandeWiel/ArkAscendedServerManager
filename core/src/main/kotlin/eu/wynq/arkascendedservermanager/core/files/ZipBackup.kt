package eu.wynq.arkascendedservermanager.core.files

import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

/** How a backup went: [skipped] counts the files that could not be read. */
data class ZipResult(
    val files: Int,
    val skipped: Int,
)

object ZipBackup {
    const val KEPT = ".keep.zip"
    const val BEFORE_RESTORE = "-restore"
    private val logger = KotlinLogging.logger {}

    /**
     * Zips the folders in [sources] under their names into [target]. Nothing is written when there is nothing to
     * back up.
     */
    fun write(
        sources: Map<String, Path>,
        target: Path,
    ): ZipResult {
        val files =
            sources.filterValues { it.isDirectory() }.flatMap { (name, folder) ->
                Files.walk(folder).use { walk ->
                    walk
                        .filter { it.isRegularFile() }
                        .map { "$name/${folder.relativize(it).toString().replace('\\', '/')}" to it }
                        .toList()
                }
            }
        if (files.isEmpty()) return ZipResult(0, 0)
        Files.createDirectories(target.parent)
        val partial = target.resolveSibling("${target.name}.partial")
        var skipped = 0
        ZipOutputStream(Files.newOutputStream(partial)).use { zip ->
            files.forEach { (entry, file) ->
                try {
                    // Read whole first, so that a file that cannot be read leaves no half entry.
                    val bytes = Files.readAllBytes(file)
                    zip.putNextEntry(ZipEntry(entry))
                    zip.write(bytes)
                    zip.closeEntry()
                } catch (e: IOException) {
                    logger.warn(e) { "Left $file out of the backup" }
                    skipped++
                }
            }
        }
        Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING)
        return ZipResult(files.size - skipped, skipped)
    }

    /** Marked to be kept, or taken as the way back from a restore. */
    private fun isProtected(name: String) = name.endsWith(KEPT) || BEFORE_RESTORE in name

    fun hasFolder(
        zip: Path,
        folder: String,
    ): Boolean =
        ZipFile(zip.toFile()).use { file ->
            file.entries().asSequence().any { it.name.startsWith("$folder/") }
        }

    /** Writes what is under [folder] in the [zip] into [target], and returns the number of files. */
    fun extract(
        zip: Path,
        folder: String,
        target: Path,
    ): Int {
        val root = target.toAbsolutePath().normalize()
        Files.createDirectories(root)
        return ZipFile(zip.toFile()).use { file ->
            val entries = file.entries().asSequence().filter { !it.isDirectory && it.name.startsWith("$folder/") }
            entries.count { entry ->
                val into = root.resolve(entry.name.removePrefix("$folder/")).normalize()
                if (!into.startsWith(root)) throw IOException("The backup has a file outside its folder: ${entry.name}")
                Files.createDirectories(into.parent)
                file.getInputStream(entry).use { Files.copy(it, into, StandardCopyOption.REPLACE_EXISTING) }
                true
            }
        }
    }

    /** Deletes all but the newest [kept] zips, which are named so that they sort by time. */
    fun prune(
        folder: Path,
        kept: Int,
    ) {
        if (!folder.isDirectory()) return
        folder
            .listDirectoryEntries("*.zip")
            .filterNot { isProtected(it.name) }
            .sortedByDescending { it.name }
            .drop(kept.coerceAtLeast(1))
            .forEach(Files::delete)
    }
}
