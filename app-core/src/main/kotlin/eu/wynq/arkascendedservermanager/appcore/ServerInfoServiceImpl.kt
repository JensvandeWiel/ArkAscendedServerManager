package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServerInstallationSnapshot
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.managers.AsaApiInstallManager
import eu.wynq.arkascendedservermanager.core.managers.InstallManager
import kotlinx.coroutines.flow.map
import java.nio.file.Path

class ServerInfoServiceImpl : ServerInfoService {
    override fun isInstalled(server: Server): Boolean = InstallManager.isInstalled(server)

    override fun isInstalledAtPath(path: String): Result<Boolean> =
        runCatching { InstallManager.isInstalled(Path.of(path.trim()).normalize()) }

    override fun readInstallationInfo(server: Server): ServerInstallationSnapshot =
        ServerInstallationSnapshot(
            isInstalled = InstallManager.isInstalled(server),
            version = InstallManager.getServerVersion(server),
            scriptOutdated = InstallManager.isStartupScriptOutdated(server),
            apiVersion = if (server.asaApi) AsaApiInstallManager.getApiVersionAsString(server) else null,
            apiIsInstalled = if (server.asaApi) AsaApiInstallManager.isInstalled(server) else false,
            overseerIsInstalled = if (server.asaApi) AsaApiInstallManager.isOverseerInstalled(server) else false,
            overseerVersion = if (server.asaApi) AsaApiInstallManager.getOverseerVersionAsString(server) else null,
        )

    override suspend fun canUpdateGame(
        server: Server,
        steamCmdPath: String?,
    ): Result<Boolean> = InstallManager.canUpdate(server, steamCmdPath)

    override suspend fun getLatestApiVersion(): Result<io.github.z4kn4fein.semver.Version> =
        AsaApiInstallManager.getLatestRelease().map { it.version }

    override fun getCurrentApiVersion(server: Server): io.github.z4kn4fein.semver.Version? =
        AsaApiInstallManager.getApiVersion(server)

    override fun getCurrentOverseerVersion(server: Server): io.github.z4kn4fein.semver.Version? =
        AsaApiInstallManager.getOverseerVersion(server)

    override fun createStartupScript(server: Server): Result<Unit> = InstallManager.createStartupScript(server)

    override fun isApiInstalled(server: Server): Boolean = AsaApiInstallManager.isInstalled(server)

    override fun isOverseerInstalled(server: Server): Boolean = AsaApiInstallManager.isOverseerInstalled(server)

    override fun getOverseerVersionString(server: Server): String? =
        AsaApiInstallManager.getOverseerVersionAsString(server)
}
