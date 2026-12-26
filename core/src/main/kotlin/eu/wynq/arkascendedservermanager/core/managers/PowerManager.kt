package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconClient
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconConfig
import eu.wynq.arkascendedservermanager.core.support.Constants
import eu.wynq.arkascendedservermanager.core.support.sameMajorMinorPatch
import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.z4kn4fein.semver.Version
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import oshi.ffm.SystemInfo
import oshi.software.os.OSProcess
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

enum class PowerState {
    Running,
    Starting,
    Stopped,
    Unknown,
    Stopping,
    Crashed,
}

enum class UpdateStatus {
    Unknown,
    Available,
    UpToDate,
}

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
object PowerManager {
    private val logger = KotlinLogging.logger {}

    suspend fun sendWebhook(
        server: Server,
        oldState: PowerState,
        newState: PowerState,
    ): Result<Unit> {
        if (oldState == newState) return Result.success(Unit)
        return WebhookManager.sendPowerStateChange(server, oldState, newState)
    }

    suspend fun getPowerState(
        server: Server,
        oldState: PowerState = PowerState.Unknown,
        interval: Duration = 10.seconds,
    ): PowerState =
        withContext(Dispatchers.IO) {
            val process =
                getProcess(server).getOrElse {
                    return@withContext PowerState.Unknown
                } ?: if (server.asaApi) {
                    getProcess(server, getWrapper = false).getOrElse {
                        return@withContext PowerState.Unknown
                    }
                } else {
                    null
                }

            if (process == null) {
                if (oldState == PowerState.Running || oldState == PowerState.Starting) {
                    if (checkCrash(server, interval)) {
                        return@withContext PowerState.Crashed
                    }
                }
                if (oldState == PowerState.Crashed) return@withContext PowerState.Crashed
                return@withContext PowerState.Stopped
            }

            if (isAvailable(server)) {
                PowerState.Running
            } else {
                if (oldState == PowerState.Stopping) PowerState.Stopping else PowerState.Starting
            }
        }

    private fun checkCrash(
        server: Server,
        interval: Duration,
    ): Boolean {
        val crashDir = Path.of(server.installationLocation, "ShooterGame", "Saved", "Crashes")
        if (!Files.exists(crashDir) || !Files.isDirectory(crashDir)) return false
        val now = System.currentTimeMillis()
        val threshold = now - interval.inWholeMilliseconds
        return Files.list(crashDir).use { stream ->
            stream.filter { Files.isDirectory(it) }.anyMatch { path ->
                try {
                    val attrs = Files.readAttributes(path, BasicFileAttributes::class.java)
                    attrs.creationTime().toMillis() >= threshold
                } catch (_: Exception) {
                    false
                }
            }
        }
    }

    fun pollPowerState(
        server: Server,
        interval: Duration = 15.seconds,
        oldStateProvider: () -> PowerState = { PowerState.Unknown },
    ): Flow<PowerState> =
        flow {
            var lastState = oldStateProvider()

            coroutineScope {
                while (true) {
                    val previousState = lastState
                    val state = getPowerState(server, previousState, interval)
                    launch(Dispatchers.IO) {
                        sendWebhook(server, previousState, state).onFailure {
                            logger.error(
                                it,
                            ) { "Failed to send webhook for ${server.profileName} (${server.id}): ${it.message}" }
                        }
                    }

                    emit(state)
                    lastState = state
                    delay(interval)
                }
            }
        }

    private fun getServerRconClient(server: Server): ArkRconClient =
        ArkRconClient(
            ArkRconConfig(
                "127.0.0.1",
                server.settings.administration.rconPort,
                server.settings.administration.adminPassword,
            ),
        )

    private suspend fun isAvailable(server: Server): Boolean =
        withContext(Dispatchers.IO) {
            val client = getServerRconClient(server)

            client.use {
                try {
                    it.connectAndAuthenticate()
                    val response = it.execute("ListPlayers")
                    return@withContext response.output.isNotEmpty()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    return@withContext false
                }
            }
        }

    private fun getProcess(
        server: Server,
        getWrapper: Boolean = true,
    ): Result<OSProcess?> =
        try {
            val systemInfo = SystemInfo()
            val pathToCheck =
                Path
                    .of(
                        server.installationLocation,
                        Constants.SERVER_BINARY_PATH,
                        if (server.asaApi &&
                            getWrapper
                        ) {
                            Constants.OVERSEER_EXECUTABLE_NAME
                        } else {
                            Constants.SERVER_EXECUTABLE_NAME
                        },
                    ).toString()
            val processes = systemInfo.operatingSystem.processes
            val process =
                processes.find {
                    it.path.equals(
                        pathToCheck,
                        ignoreCase = true,
                    )
                }
            Result.success(process)
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun startServer(server: Server): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val startupScriptPath = Path.of(server.installationLocation, Constants.STARTUP_SCRIPT_PATH)
                val processBuilder = ProcessBuilder(startupScriptPath.toString())
                processBuilder.directory(
                    Path.of(server.installationLocation, Constants.SERVER_BINARY_PATH).toFile(),
                )
                processBuilder.start()
                Unit
            }
        }

    suspend fun stopServer(server: Server): Result<Unit> =
        runCatching {
            getServerRconClient(server).use {
                it.connectAndAuthenticate()
                it.execute("DoExit")
            }
            Unit
        }.onFailure {
            if (it is CancellationException) throw it
        }

    fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallStatus,
        isInstalled: Boolean?,
        apiIsInstalled: Boolean?,
        isOverseerInstalled: Boolean?,
        overseerVersion: String?,
        currentAppVersion: String,
    ): Boolean {
        if (installStatus.isInstalling()) return false
        if (powerState != PowerState.Stopped && powerState != PowerState.Crashed) return false
        if (isInstalled != true) return false

        if (server.asaApi) {
            if (apiIsInstalled != true) return false
            if (isOverseerInstalled != true) return false
            if (overseerVersion.isNullOrBlank()) return false

            val overseerVer = runCatching { Version.parse(overseerVersion) }.getOrNull() ?: return false
            val appVer = runCatching { Version.parse(currentAppVersion) }.getOrNull() ?: return false
            if (!overseerVer.sameMajorMinorPatch(appVer)) return false
        }

        return true
    }

    fun canStopServer(
        powerState: PowerState,
        installStatus: InstallStatus,
    ): Boolean = !installStatus.isInstalling() && powerState == PowerState.Running

    fun canKillServer(
        powerState: PowerState,
        installStatus: InstallStatus,
    ): Boolean =
        !installStatus.isInstalling() &&
            (powerState == PowerState.Running || powerState == PowerState.Starting || powerState == PowerState.Stopping)

    internal fun buildKillCommand(pid: Int): List<String> = listOf("taskkill", "/PID", pid.toString(), "/T", "/F")

    suspend fun killServer(server: Server): Result<Unit> =
        withContext(Dispatchers.IO) {
            val process =
                getProcess(server).getOrElse {
                    return@withContext Result.failure(IllegalStateException("Failed to get process", it))
                } ?: if (server.asaApi) {
                    getProcess(server, getWrapper = false).getOrElse {
                        return@withContext Result.failure(IllegalStateException("Failed to get process", it))
                    }
                } else {
                    null
                } ?: return@withContext Result.failure(IllegalStateException("Server process not found"))

            runCatching {
                val killProcess = ProcessBuilder(buildKillCommand(process.processID)).start()
                val finished = killProcess.waitFor(TASKKILL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                if (!finished) {
                    killProcess.destroyForcibly()
                    error("taskkill timed out for PID ${process.processID}")
                }
                val exitCode = killProcess.exitValue()
                check(exitCode == 0) { "taskkill exited with code $exitCode for PID ${process.processID}" }
            }
        }

    fun canUpdateOrInstallServer(
        powerState: PowerState,
        installStatus: InstallStatus,
    ): Boolean = !installStatus.isInstalling() && (powerState == PowerState.Stopped || powerState == PowerState.Crashed)

    private const val TASKKILL_TIMEOUT_SECONDS: Long = 10L
}
