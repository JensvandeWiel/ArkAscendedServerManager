package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.support.AppHttpClient
import eu.wynq.arkascendedservermanager.core.support.Constants
import eu.wynq.arkascendedservermanager.core.support.GithubRelease
import eu.wynq.arkascendedservermanager.core.support.getExeVersion
import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.toVersion
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.CancellationException
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipInputStream
import kotlin.io.path.Path
import kotlin.io.path.isSymbolicLink

data class AsaApiRelease(
    val version: Version,
    val displayVersion: String,
    val downloadUrl: String,
) : Comparable<AsaApiRelease> {
    override fun compareTo(other: AsaApiRelease): Int = version.compareTo(other.version)
}

object AsaApiInstallManager {
    private const val ASA_API_URL = "https://api.github.com/repos/ArkServerApi/AsaApi/releases"
    internal const val MAX_ZIP_ENTRIES: Int = 10_000
    internal const val MAX_ZIP_TOTAL_BYTES: Long = 1L * 1024L * 1024L * 1024L // 1 GiB
    private const val COPY_BUFFER_SIZE: Int = 8_192

    private fun parseAsaApiVersion(rawVersion: String): Version = normalizeAsaApiVersion(rawVersion).toVersion(false)

    private fun normalizeAsaApiVersion(rawVersion: String): String {
        val trimmed = rawVersion.trim().trimStart('v', 'V')
        val buildSeparator = trimmed.indexOf('+')
        val coreAndPrerelease = if (buildSeparator >= 0) trimmed.substring(0, buildSeparator) else trimmed
        val buildMetadata = if (buildSeparator >= 0) trimmed.substring(buildSeparator + 1) else null

        val prereleaseSeparator = coreAndPrerelease.indexOf('-')
        val core =
            if (prereleaseSeparator >=
                0
            ) {
                coreAndPrerelease.substring(0, prereleaseSeparator)
            } else {
                coreAndPrerelease
            }
        val prerelease = if (prereleaseSeparator >= 0) coreAndPrerelease.substring(prereleaseSeparator + 1) else null

        val normalizedCore =
            core
                .split('.')
                .filter { it.isNotBlank() }
                .map { segment -> segment.toIntOrNull()?.toString() ?: segment }
                .let { segments ->
                    when (segments.size) {
                        1 -> "${segments[0]}.0.0"
                        2 -> "${segments[0]}.${segments[1]}.0"
                        else -> segments.take(3).joinToString(".")
                    }
                }

        return buildString {
            append(normalizedCore)
            if (!prerelease.isNullOrBlank()) {
                append('-')
                append(prerelease)
            }
            if (!buildMetadata.isNullOrBlank()) {
                append('+')
                append(buildMetadata)
            }
        }
    }

    /**
     * Display form of an AsaApi tag. Semantic versions cannot retain leading zeros
     * numerically, but the upstream project tags releases as `2.03`; testers expect
     * to see `2.03.0`, not `2.3.0`.
     */
    internal fun displayAsaApiVersion(rawVersion: String): String {
        val parsed =
            runCatching { parseAsaApiVersion(rawVersion) }.getOrNull()
                ?: return rawVersion.trim().removePrefix("v").removePrefix("V")
        return displayAsaApiVersion(parsed)
    }

    internal fun displayAsaApiVersion(version: Version): String {
        val minor =
            if (version.major >= 2 && version.minor < 10) {
                version.minor.toString().padStart(2, '0')
            } else {
                version.minor.toString()
            }
        return buildString {
            append("${version.major}.$minor.${version.patch}")
            version.preRelease?.takeIf { it.isNotBlank() }?.let {
                append('-')
                append(it)
            }
            version.buildMetadata?.takeIf { it.isNotBlank() }?.let {
                append('+')
                append(it)
            }
        }
    }

    suspend fun getLatestRelease(): Result<AsaApiRelease> =
        runCatching {
            val request = AppHttpClient.client.get(ASA_API_URL)
            if (request.status != HttpStatusCode.OK) {
                throw IllegalStateException("Failed to fetch releases: ${request.status}")
            }

            val releases: Array<GithubRelease> = request.body()

            val latestPair =
                releases
                    .mapNotNull { release ->
                        val parsed = runCatching { parseAsaApiVersion(release.tagName) }.getOrNull()
                        parsed?.let { release to it }
                    }.maxByOrNull { it.second }
                    ?: throw IllegalStateException("No releases found")
            val (latest, latestVersion) = latestPair

            val expectedAssetName = "AsaApi_${latest.tagName.trim('v', 'V')}.zip"
            val apiAsset =
                latest.assets.firstOrNull {
                    it.name.equals(expectedAssetName, ignoreCase = true) &&
                        (
                            it.contentType == "application/x-zip-compressed" ||
                                it.contentType == "application/zip" ||
                                it.name.endsWith(".zip", ignoreCase = true)
                        )
                } ?: throw IllegalStateException("No suitable asset found for latest release")

            AsaApiRelease(
                version = latestVersion,
                displayVersion = displayAsaApiVersion(latest.tagName),
                downloadUrl = apiAsset.browserDownloadUrl,
            )
        }.onFailure {
            if (it is CancellationException) throw it
        }

    /**
     * Safely extracts a ZIP stream into [installPath], defending against zip-slip
     * traversal, symlink writes, and zip bombs via entry count and total byte limits.
     */
    internal fun extractZipSafely(
        inputStream: InputStream,
        installPath: Path,
        maxEntries: Int = MAX_ZIP_ENTRIES,
        maxTotalBytes: Long = MAX_ZIP_TOTAL_BYTES,
    ) {
        val normalizedRoot = installPath.toAbsolutePath().normalize()
        // createDirectories rejects an existing symlinked directory, which users may set up on purpose.
        if (!Files.isDirectory(normalizedRoot)) Files.createDirectories(normalizedRoot)
        val stagingRoot = Files.createTempDirectory(normalizedRoot.parent ?: normalizedRoot, ".asaapi-stage-")
        try {
            extractToStaging(inputStream, normalizedRoot, stagingRoot, maxEntries, maxTotalBytes)
            copyStagedIntoInstall(stagingRoot, normalizedRoot)
        } finally {
            stagingRoot.toFile().deleteRecursively()
        }
    }

    private fun extractToStaging(
        inputStream: InputStream,
        normalizedRoot: Path,
        stagingRoot: Path,
        maxEntries: Int,
        maxTotalBytes: Long,
    ) {
        var entryCount = 0
        var totalBytesWritten = 0L
        val buffer = ByteArray(COPY_BUFFER_SIZE)

        ZipInputStream(inputStream).use { zipStream ->
            var entry = zipStream.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > maxEntries) {
                    throw SecurityException("Zip archive exceeds maximum allowed entry count ($maxEntries)")
                }

                val destinationPath = normalizedRoot.resolve(entry.name).normalize()
                if (!destinationPath.startsWith(normalizedRoot)) {
                    throw SecurityException("Zip entry is outside of the installation directory: ${entry.name}")
                }
                ensureNoSymlinkComponents(normalizedRoot, destinationPath, entry.name)

                val stagedPath = stagingRoot.resolve(normalizedRoot.relativize(destinationPath)).normalize()
                val stagedFile = stagedPath.toFile()
                if (entry.isDirectory) {
                    stagedFile.mkdirs()
                } else {
                    totalBytesWritten =
                        copyZipEntryWithLimit(
                            zipStream = zipStream,
                            targetFile = stagedFile,
                            buffer = buffer,
                            currentTotalBytes = totalBytesWritten,
                            maxTotalBytes = maxTotalBytes,
                        )
                }
                zipStream.closeEntry()
                entry = zipStream.nextEntry
            }
        }
    }

    private fun copyStagedIntoInstall(
        stagingRoot: Path,
        normalizedRoot: Path,
    ) {
        Files.walk(stagingRoot).use { stream ->
            stream.forEach { source ->
                if (source == stagingRoot) return@forEach
                val relative = stagingRoot.relativize(source)
                val target = normalizedRoot.resolve(relative).normalize()
                if (!target.startsWith(normalizedRoot)) {
                    throw SecurityException("Staged entry escaped installation directory: $relative")
                }
                ensureNoSymlinkComponents(normalizedRoot, target, relative.toString())
                if (Files.isDirectory(source)) {
                    Files.createDirectories(target)
                } else {
                    target.parent?.takeUnless { Files.isDirectory(it) }?.let { Files.createDirectories(it) }
                    Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING)
                }
            }
        }
    }

    private fun ensureNoSymlinkComponents(
        normalizedRoot: Path,
        targetPath: Path,
        entryName: String,
    ) {
        var current = normalizedRoot
        for (segment in normalizedRoot.relativize(targetPath)) {
            current = current.resolve(segment)
            if (current.isSymbolicLink()) {
                throw SecurityException("Zip entry traverses a symbolic link, which is not allowed: $entryName")
            }
        }
    }

    private fun copyZipEntryWithLimit(
        zipStream: ZipInputStream,
        targetFile: File,
        buffer: ByteArray,
        currentTotalBytes: Long,
        maxTotalBytes: Long,
    ): Long {
        var totalBytesWritten = currentTotalBytes
        targetFile.parentFile?.mkdirs()
        targetFile.outputStream().use { fos ->
            while (true) {
                val read = zipStream.read(buffer)
                if (read <= 0) break
                totalBytesWritten += read.toLong()
                if (totalBytesWritten > maxTotalBytes) {
                    throw SecurityException(
                        "Zip archive exceeds maximum allowed decompressed size ($maxTotalBytes bytes)",
                    )
                }
                fos.write(buffer, 0, read)
            }
        }
        return totalBytesWritten
    }

    suspend fun install(
        server: Server,
        release: AsaApiRelease,
    ): Result<Unit> =
        runCatching {
            val installPath = Path(server.installationLocation, Constants.SERVER_BINARY_PATH)
            AppHttpClient.client.prepareGet(release.downloadUrl).execute { httpResponse ->
                if (httpResponse.status.value !in 200..299) {
                    error("Failed to download: ${httpResponse.status}")
                }
                val channel = httpResponse.bodyAsChannel()
                channel.toInputStream().use { inputStream ->
                    extractZipSafely(inputStream, installPath)
                }
            }

            val versionFile = Path(server.installationLocation, Constants.ASA_API_VERSION_PATH).toFile()
            versionFile.parentFile?.mkdirs()
            versionFile.writeText(release.displayVersion)
        }.onFailure {
            if (it is CancellationException) throw it
        }

    fun getApiVersion(server: Server): Version? {
        val versionFile = Path(server.installationLocation, Constants.ASA_API_VERSION_PATH).toFile()
        if (versionFile.exists()) {
            return runCatching { parseAsaApiVersion(versionFile.readText()) }.getOrNull()
        }
        return null
    }

    fun getApiVersionAsString(server: Server): String? {
        val version = getApiVersion(server) ?: return null
        return displayAsaApiVersion(version)
    }

    fun isInstalled(server: Server): Boolean {
        val versionFile = Path(server.installationLocation, Constants.ASA_API_VERSION_PATH).toFile()
        return versionFile.exists()
    }

    fun isOverseerInstalled(server: Server): Boolean {
        val overseerFile =
            Path(server.installationLocation, Constants.SERVER_BINARY_PATH, Constants.OVERSEER_EXECUTABLE_NAME).toFile()
        return overseerFile.exists()
    }

    fun getOverseerVersion(server: Server): Version? {
        val overseerFile =
            Path(server.installationLocation, Constants.SERVER_BINARY_PATH, Constants.OVERSEER_EXECUTABLE_NAME).toFile()
        if (!overseerFile.exists()) return null

        return getExeVersion(overseerFile.toPath().toString())
    }

    fun getOverseerVersionAsString(server: Server): String? {
        val version = getOverseerVersion(server) ?: return null
        return "${version.major}.${version.minor}.${version.patch}"
    }
}
