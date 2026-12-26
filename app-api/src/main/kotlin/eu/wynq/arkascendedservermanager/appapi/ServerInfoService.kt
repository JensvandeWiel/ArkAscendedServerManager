package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.model.Server
import io.github.z4kn4fein.semver.Version

interface ServerInfoService {
    fun isInstalled(server: Server): Boolean

    fun isInstalledAtPath(path: String): Result<Boolean>

    fun readInstallationInfo(server: Server): ServerInstallationSnapshot

    suspend fun canUpdateGame(
        server: Server,
        steamCmdPath: String? = null,
    ): Result<Boolean>

    suspend fun getLatestApiVersion(): Result<Version>

    fun getCurrentApiVersion(server: Server): Version?

    fun getCurrentOverseerVersion(server: Server): Version?

    fun createStartupScript(server: Server): Result<Unit>

    fun isApiInstalled(server: Server): Boolean

    fun isOverseerInstalled(server: Server): Boolean

    fun getOverseerVersionString(server: Server): String?
}
