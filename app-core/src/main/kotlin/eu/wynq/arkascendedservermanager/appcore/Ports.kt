@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.GameInstallPhase
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import eu.wynq.arkascendedservermanager.core.db.repositories.ClustersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.ServersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsRepository
import eu.wynq.arkascendedservermanager.core.managers.AsaApiInstallManager
import eu.wynq.arkascendedservermanager.core.managers.Idle
import eu.wynq.arkascendedservermanager.core.managers.InstallDone
import eu.wynq.arkascendedservermanager.core.managers.InstallError
import eu.wynq.arkascendedservermanager.core.managers.InstallManager
import eu.wynq.arkascendedservermanager.core.managers.InstallStatus
import eu.wynq.arkascendedservermanager.core.managers.InstallingAPI
import eu.wynq.arkascendedservermanager.core.managers.InstallingGame
import eu.wynq.arkascendedservermanager.core.managers.PowerManager
import eu.wynq.arkascendedservermanager.core.managers.PowerState
import eu.wynq.arkascendedservermanager.core.managers.Preparing
import eu.wynq.arkascendedservermanager.core.support.Constants
import eu.wynq.arkascendedservermanager.core.support.watchFileContent
import eu.wynq.steamcmd.Committing
import eu.wynq.steamcmd.Downloading
import eu.wynq.steamcmd.Preallocating
import eu.wynq.steamcmd.Reconfiguring
import eu.wynq.steamcmd.SteamCMD
import eu.wynq.steamcmd.SteamCMDInstalling
import eu.wynq.steamcmd.SteamCMDUpdating
import eu.wynq.steamcmd.Validating
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.nio.file.Path
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface ServerRepositoryPort {
    fun getServers(): Result<List<Server>>

    fun createServer(): Result<Server>

    fun importServer(path: String): Result<Server>

    fun saveServer(server: Server): Result<Unit>

    fun deleteServer(server: Server): Result<Unit>

    fun cloneServer(server: Server): Result<Server>
}

class ExposedServerRepositoryPort : ServerRepositoryPort {
    override fun getServers(): Result<List<Server>> = ServersRepository.getServers()

    override fun createServer(): Result<Server> = ServersRepository.createServer()

    override fun importServer(path: String): Result<Server> = ServersRepository.importServer(path)

    override fun saveServer(server: Server): Result<Unit> = ServersRepository.saveServer(server)

    override fun deleteServer(server: Server): Result<Unit> = ServersRepository.deleteServer(server)

    override fun cloneServer(server: Server): Result<Server> = ServersRepository.cloneServer(server)
}

interface ClusterRepositoryPort {
    fun getClusters(): Result<List<Cluster>>

    fun createCluster(): Result<Cluster>

    fun saveCluster(cluster: Cluster): Result<Unit>

    fun deleteCluster(cluster: Cluster): Result<Unit>
}

class ExposedClusterRepositoryPort : ClusterRepositoryPort {
    override fun getClusters(): Result<List<Cluster>> = ClustersRepository.getClusters()

    override fun createCluster(): Result<Cluster> = ClustersRepository.createCluster()

    override fun saveCluster(cluster: Cluster): Result<Unit> = ClustersRepository.saveCluster(cluster)

    override fun deleteCluster(cluster: Cluster): Result<Unit> = ClustersRepository.deleteCluster(cluster)
}

interface SettingsRepositoryPort {
    fun getSettings(): Result<Settings>

    fun saveSettings(settings: Settings): Result<Unit>
}

class ExposedSettingsRepositoryPort : SettingsRepositoryPort {
    override fun getSettings(): Result<Settings> = SettingsRepository.getSettings()

    override fun saveSettings(settings: Settings): Result<Unit> = SettingsRepository.saveSettings(settings)
}

interface PowerBackend {
    fun pollPowerState(
        server: Server,
        oldStateProvider: () -> PowerState,
    ): Flow<PowerState>

    suspend fun getPowerState(
        server: Server,
        oldState: PowerState,
    ): PowerState

    suspend fun startServer(server: Server): Result<Unit>

    suspend fun stopServer(server: Server): Result<Unit>

    suspend fun killServer(server: Server): Result<Unit>

    suspend fun sendWebhook(
        server: Server,
        oldState: PowerState,
        newState: PowerState,
    ): Result<Unit>
}

class RealPowerBackend : PowerBackend {
    override fun pollPowerState(
        server: Server,
        oldStateProvider: () -> PowerState,
    ): Flow<PowerState> = PowerManager.pollPowerState(server, oldStateProvider = oldStateProvider)

    override suspend fun getPowerState(
        server: Server,
        oldState: PowerState,
    ): PowerState = PowerManager.getPowerState(server, oldState)

    override suspend fun startServer(server: Server): Result<Unit> = PowerManager.startServer(server)

    override suspend fun stopServer(server: Server): Result<Unit> = PowerManager.stopServer(server)

    override suspend fun killServer(server: Server): Result<Unit> = PowerManager.killServer(server)

    override suspend fun sendWebhook(
        server: Server,
        oldState: PowerState,
        newState: PowerState,
    ): Result<Unit> = PowerManager.sendWebhook(server, oldState, newState)
}

interface InstallBackend {
    fun hasValidSteamCmd(steamCmdPath: String): Boolean

    fun install(
        server: Server,
        steamCmdPath: String,
        currentAppVersion: String,
    ): Flow<InstallProgressSnapshot>
}

class RealInstallBackend : InstallBackend {
    override fun hasValidSteamCmd(steamCmdPath: String): Boolean =
        steamCmdPath.isNotBlank() && runCatching { SteamCMD(Path.of(steamCmdPath)) }.isSuccess

    override fun install(
        server: Server,
        steamCmdPath: String,
        currentAppVersion: String,
    ): Flow<InstallProgressSnapshot> {
        val steamCmd = SteamCMD(Path.of(steamCmdPath))
        return InstallManager.install(server, steamCmd, currentAppVersion).map { status ->
            status.toSnapshot()
        }
    }
}

fun InstallStatus.toSnapshot(): InstallProgressSnapshot =
    when (this) {
        is Idle -> InstallProgressSnapshot.Idle
        is Preparing -> InstallProgressSnapshot.Preparing
        is InstallingAPI -> InstallProgressSnapshot.InstallingApi
        is InstallDone -> InstallProgressSnapshot.Done
        is InstallError -> InstallProgressSnapshot.Failed(error)
        is InstallingGame ->
            when (val s = status) {
                is SteamCMDInstalling -> InstallProgressSnapshot.InstallingGame(GameInstallPhase.STEAMCMD_INSTALLING)
                is SteamCMDUpdating ->
                    InstallProgressSnapshot.InstallingGame(
                        GameInstallPhase.STEAMCMD_UPDATING,
                        s.progress,
                    )
                is Validating -> InstallProgressSnapshot.InstallingGame(GameInstallPhase.VALIDATING, s.progress)
                is Downloading -> InstallProgressSnapshot.InstallingGame(GameInstallPhase.DOWNLOADING, s.progress)
                is Preallocating -> InstallProgressSnapshot.InstallingGame(GameInstallPhase.PREALLOCATING, s.progress)
                is Committing -> InstallProgressSnapshot.InstallingGame(GameInstallPhase.COMMITTING, s.progress)
                is Reconfiguring -> InstallProgressSnapshot.InstallingGame(GameInstallPhase.RECONFIGURING, s.progress)
                else -> InstallProgressSnapshot.InstallingGame(GameInstallPhase.OTHER)
            }
    }

interface LogTailPort {
    fun tailServerLog(server: Server): Flow<String>
}

class FileLogTailPort : LogTailPort {
    override fun tailServerLog(server: Server): Flow<String> =
        watchFileContent(File(server.installationLocation, Constants.OVERSEER_SERVER_LOG_PATH))
}

data class ServerInstallationSnapshot(
    val isInstalled: Boolean,
    val apiIsInstalled: Boolean,
    val apiVersion: String?,
    val overseerIsInstalled: Boolean,
    val overseerVersion: String?,
    val version: String?,
)

class ServerInfoService {
    fun isInstalled(server: Server): Boolean = InstallManager.isInstalled(server)

    fun isInstalledAtPath(path: String): Result<Boolean> =
        runCatching { InstallManager.isInstalled(Path.of(path.trim()).normalize()) }

    fun readInstallationInfo(server: Server): ServerInstallationSnapshot =
        ServerInstallationSnapshot(
            isInstalled = InstallManager.isInstalled(server),
            version = InstallManager.getServerVersion(server),
            apiVersion = if (server.asaApi) AsaApiInstallManager.getApiVersionAsString(server) else null,
            apiIsInstalled = if (server.asaApi) AsaApiInstallManager.isInstalled(server) else false,
            overseerIsInstalled = if (server.asaApi) AsaApiInstallManager.isOverseerInstalled(server) else false,
            overseerVersion = if (server.asaApi) AsaApiInstallManager.getOverseerVersionAsString(server) else null,
        )

    suspend fun canUpdateGame(
        server: Server,
        steamCmdPath: String? = null,
    ): Result<Boolean> = InstallManager.canUpdate(server, steamCmdPath)

    suspend fun getLatestApiVersion(): Result<io.github.z4kn4fein.semver.Version> =
        AsaApiInstallManager.getLatestRelease().map { it.version }

    fun getCurrentApiVersion(server: Server): io.github.z4kn4fein.semver.Version? =
        AsaApiInstallManager.getApiVersion(server)

    fun getCurrentOverseerVersion(server: Server): io.github.z4kn4fein.semver.Version? =
        AsaApiInstallManager.getOverseerVersion(server)

    fun createStartupScript(server: Server): Result<Unit> = InstallManager.createStartupScript(server)

    fun isApiInstalled(server: Server): Boolean = AsaApiInstallManager.isInstalled(server)

    fun isOverseerInstalled(server: Server): Boolean = AsaApiInstallManager.isOverseerInstalled(server)

    fun getOverseerVersionString(server: Server): String? = AsaApiInstallManager.getOverseerVersionAsString(server)

    fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
        isInstalled: Boolean?,
        apiIsInstalled: Boolean?,
        isOverseerInstalled: Boolean?,
        overseerVersion: String?,
        currentAppVersion: String,
    ): Boolean =
        PowerManager.canStartServer(
            server = server,
            powerState = powerState,
            installStatus = installStatus.toLegacyStatus(),
            isInstalled = isInstalled,
            apiIsInstalled = apiIsInstalled,
            isOverseerInstalled = isOverseerInstalled,
            overseerVersion = overseerVersion,
            currentAppVersion = currentAppVersion,
        )

    fun canStopServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = PowerManager.canStopServer(powerState, installStatus.toLegacyStatus())

    fun canKillServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = PowerManager.canKillServer(powerState, installStatus.toLegacyStatus())

    fun canUpdateOrInstallServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = PowerManager.canUpdateOrInstallServer(powerState, installStatus.toLegacyStatus())

    private fun InstallProgressSnapshot.toLegacyStatus(): InstallStatus =
        when (this) {
            InstallProgressSnapshot.Idle -> Idle()
            InstallProgressSnapshot.Done -> InstallDone()
            is InstallProgressSnapshot.Failed -> InstallError(reason)
            InstallProgressSnapshot.Preparing,
            InstallProgressSnapshot.InstallingApi,
            is InstallProgressSnapshot.InstallingGame,
            -> Preparing()
        }
}

object AppScopeDefaults {
    fun serverKey(serverId: Uuid): String = serverId.toString()
}
