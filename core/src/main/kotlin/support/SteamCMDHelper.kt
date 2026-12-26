package eu.wynq.arkascendedservermanager.core.support

import eu.wynq.arkascendedservermanager.core.db.models.Settings
import eu.wynq.steamcmd.Error
import eu.wynq.steamcmd.Failed
import eu.wynq.steamcmd.Installer
import eu.wynq.steamcmd.SteamCMD
import java.nio.file.Path

class SteamCMDHelper(
    val settings: Settings,
) {
    fun installSteamCMD(): Result<Boolean> {
        val installer = Installer(Path.of(settings.steamcmdPath))

        return installer.install()
    }

    suspend fun updateSteamCMD(): Result<Boolean> {
        var error: IllegalStateException? = null

        SteamCMD(Path.of(settings.steamcmdPath))
            .runAsFlow(
                listOf(
                    "login anonymous",
                ),
            ).collect { status ->
                when (status) {
                    is Failed -> error = IllegalStateException("SteamCMD failed: ${status.error.message}")
                    is Error -> error = IllegalStateException("SteamCMD failed with code ${status.exitCode}")
                    else -> Unit
                }
            }
        return error?.let { Result.failure(it) } ?: Result.success(true)
    }
}
