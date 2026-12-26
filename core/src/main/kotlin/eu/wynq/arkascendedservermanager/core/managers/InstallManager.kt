package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsRepository
import eu.wynq.arkascendedservermanager.core.support.Constants
import eu.wynq.arkascendedservermanager.core.support.getExeVersion
import eu.wynq.arkascendedservermanager.core.support.sameMajorMinorPatch
import eu.wynq.arkascendedservermanager.corenative.CoreNative
import eu.wynq.steamcmd.Error
import eu.wynq.steamcmd.Failed
import eu.wynq.steamcmd.Installed
import eu.wynq.steamcmd.Status
import eu.wynq.steamcmd.SteamCMD
import io.github.z4kn4fein.semver.Version
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

sealed class InstallStatus {
    fun isInstalling() = !(this is Idle || this is InstallDone || this is InstallError)
}

class Idle : InstallStatus()

class Preparing : InstallStatus()

class InstallingAPI : InstallStatus()

class InstallDone : InstallStatus()

class InstallError(
    val error: String,
) : InstallStatus()

data class InstallingGame(
    val status: Status,
) : InstallStatus()

object InstallManager {
    private val LATEST_BUILD_CACHE_TTL: Duration = 5.minutes
    private val latestBuildMutex = Mutex()

    @Volatile
    private var cachedLatestBuild: CachedBuild? = null

    private data class CachedBuild(
        val buildId: String,
        val fetchedAtMillis: Long,
    )

    fun isInstalled(server: Server): Boolean = isInstalled(Path.of(server.installationLocation))

    fun isInstalled(path: Path): Boolean {
        val installationPath =
            path
                .resolve(Constants.SERVER_BINARY_PATH)
                .resolve("ArkAscendedServer.exe")
        return installationPath.toFile().exists()
    }

    fun install(
        server: Server,
        steamCMD: SteamCMD,
        currentAppVersion: String,
        validate: Boolean = true,
    ): Flow<InstallStatus> =
        flow {
            var failed = false

            installServer(server, steamCMD, validate).collect { status ->
                when (status) {
                    is Failed -> {
                        emit(InstallError(status.error.message))
                        failed = true
                    }

                    is Error -> {
                        emit(InstallError("SteamCMD exited with code: ${status.exitCode}"))
                        failed = true
                    }

                    is Installed -> {
                        getAndStoreServerVersion(server)
                    }

                    else -> {
                        emit(InstallingGame(status))
                    }
                }

                if (failed) return@collect
            }

            if (failed) return@flow

            if (server.asaApi) {
                emit(InstallingAPI())
                try {
                    installAPI(server)
                } catch (e: Exception) {
                    emit(InstallError("API Installation failed: ${e.message}"))
                    return@flow
                }
            }

            copyOverseerExecutable(server, currentAppVersion).onFailure {
                emit(InstallError("Failed to install overseer executable: ${it.message}"))
                return@flow
            }

            createStartupScript(server).onFailure {
                emit(InstallError("Failed to create startup script: ${it.message}"))
                return@flow
            }
            emit(InstallDone())
        }

    private suspend fun installAPI(server: Server) {
        val latest = AsaApiInstallManager.getLatestRelease().getOrThrow()
        val currentVersion = AsaApiInstallManager.getApiVersion(server)
        if (currentVersion == latest.version) return
        AsaApiInstallManager.install(server, latest).getOrThrow()
    }

    fun getServerVersionFromExecutable(server: Server): String? {
        val serverExecutable =
            Path
                .of(server.installationLocation, Constants.SERVER_BINARY_PATH, Constants.SERVER_EXECUTABLE_NAME)
                .toFile()
        if (!serverExecutable.exists()) return null

        return CoreNative.getAsaVersion(serverExecutable.toPath())
    }

    fun getServerVersion(server: Server): String? {
        val versionFile = Path.of(server.installationLocation, Constants.SERVER_VERSION_PATH).toFile()
        if (versionFile.exists()) {
            return versionFile.readText()
        }

        val version = getServerVersionFromExecutable(server) ?: return null
        storeServerVersion(server, version)

        return version
    }

    fun createStartupScript(server: Server): Result<Unit> {
        val content = server.makeStartupScriptString()

        val scriptPath = Path.of(server.installationLocation, Constants.STARTUP_SCRIPT_PATH).normalize()
        if (!scriptPath.parent.toFile().exists()) {
            scriptPath.parent.toFile().mkdirs()
        }

        scriptPath.toFile().let {
            it.writeText(content)
            it.setExecutable(true)
        }

        return Result.success(Unit)
    }

    internal fun installBinaryWithChecksum(
        binaryStream: InputStream,
        expectedChecksumHex: String,
        targetPath: Path,
    ) {
        val installDirectory =
            targetPath.toAbsolutePath().normalize().parent
                ?: throw IllegalArgumentException("Target path has no parent directory: $targetPath")
        Files.createDirectories(installDirectory)
        val tempPath = installDirectory.resolve("${targetPath.fileName}.tmp")

        binaryStream.use { input ->
            Files.copy(input, tempPath, StandardCopyOption.REPLACE_EXISTING)
        }

        val expectedChecksum = expectedChecksumHex.trim().lowercase()
        val actualChecksum = sha256Hex(tempPath)
        if (actualChecksum != expectedChecksum) {
            Files.deleteIfExists(tempPath)
            error("Checksum mismatch for ${targetPath.fileName}")
        }

        try {
            Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    fun copyOverseerExecutable(
        server: Server,
        currentAppVersion: String,
    ): Result<Unit> =
        runCatching {
            val installDirectory = Path.of(server.installationLocation, Constants.SERVER_BINARY_PATH)
            Files.createDirectories(installDirectory)

            val targetPath = installDirectory.resolve(Constants.OVERSEER_EXECUTABLE_NAME)

            val currentVersion = getExeVersion(targetPath.toString())
            if (currentVersion != null) {
                val expectedParsedVersion = Version.parse(currentAppVersion)
                if (currentVersion.sameMajorMinorPatch(expectedParsedVersion)) {
                    return@runCatching // Already up to date
                }
            }

            val resourcePath = Constants.OVERSEER_RESOURCE_PATH
            val checksumResourcePath = Constants.OVERSEER_CHECKSUM_RESOURCE_PATH

            val resourceStream =
                InstallManager::class.java.classLoader.getResourceAsStream(resourcePath)
                    ?: error("Missing resource: $resourcePath")

            val expectedChecksum =
                InstallManager::class.java.classLoader
                    .getResourceAsStream(checksumResourcePath)
                    ?.use { input -> input.readBytes().toString(StandardCharsets.UTF_8) }
                    ?: error("Missing resource: $checksumResourcePath")

            installBinaryWithChecksum(resourceStream, expectedChecksum, targetPath)
        }

    internal fun sha256Hex(path: Path): String {
        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(path).use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun getAndStoreServerVersion(server: Server) {
        val version = getServerVersionFromExecutable(server) ?: return
        storeServerVersion(server, version)
    }

    fun storeServerVersion(
        server: Server,
        version: String,
    ) {
        val versionFile = Path.of(server.installationLocation, Constants.SERVER_VERSION_PATH).toFile()
        versionFile.parentFile?.mkdirs()
        versionFile.writeText(version)
    }

    private fun installServer(
        server: Server,
        steamCMD: SteamCMD,
        validate: Boolean = true,
    ): Flow<Status> =
        steamCMD.runAsFlow(
            listOf(
                "force_install_dir \\\"${server.installationLocation.replace("\\", "/")}\\\"",
                "login anonymous",
                "app_update ${Constants.ARK_APP_ID}${if (validate) " validate" else ""}",
            ),
        )

    fun getCurrentBuild(server: Server): Result<String?> =
        runCatching {
            val manifestFile = Path.of(server.installationLocation, Constants.STEAM_APP_MANIFEST_PATH).toFile()
            if (!manifestFile.exists()) return@runCatching null

            val manifest = manifestFile.readText()
            val parsedManifest =
                eu.wynq.steamcmd.VdfParser
                    .parse(manifest)

            return@runCatching ((parsedManifest["AppState"] as? Map<*, *>)?.get("buildid") as? String)
        }

    suspend fun getLatestBuild(
        steamCmdPath: String? = null,
        forceRefresh: Boolean = false,
        nowMillis: () -> Long = System::currentTimeMillis,
        fetcher: suspend (String) -> Result<String> = { path ->
            SteamCMD(Path.of(path)).getLatestBuildId(Constants.ARK_APP_ID)
        },
    ): Result<String> =
        latestBuildMutex.withLock {
            val now = nowMillis()
            val existing = cachedLatestBuild
            if (!forceRefresh &&
                existing != null &&
                now - existing.fetchedAtMillis < LATEST_BUILD_CACHE_TTL.inWholeMilliseconds
            ) {
                return@withLock Result.success(existing.buildId)
            }

            val resolvedPath =
                steamCmdPath?.takeIf { it.isNotBlank() }
                    ?: SettingsRepository
                        .getSettings()
                        .getOrNull()
                        ?.steamcmdPath
                        ?.takeIf { it.isNotBlank() }
                    ?: return@withLock Result.failure(
                        IllegalStateException("SteamCMD path is not configured"),
                    )

            fetcher(resolvedPath).onSuccess { buildId ->
                cachedLatestBuild = CachedBuild(buildId = buildId, fetchedAtMillis = now)
            }
        }

    internal fun clearLatestBuildCache() {
        cachedLatestBuild = null
    }

    suspend fun canUpdate(
        server: Server,
        steamCmdPath: String? = null,
    ): Result<Boolean> =
        runCatching {
            val currentBuild = getCurrentBuild(server).getOrThrow()
            val latestBuild = getLatestBuild(steamCmdPath = steamCmdPath).getOrThrow()
            if (currentBuild == null) return@runCatching false
            currentBuild != latestBuild
        }.onFailure {
            if (it is CancellationException) throw it
        }
}
