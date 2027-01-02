@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.update
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.UpdateStatus
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.support.sameMajorMinorPatch
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.z4kn4fein.semver.Version
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.io.File
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** What is installed in a server's folder, and what can be updated. */
class ServerInstallation(
    serverId: Uuid,
    private val model: MutableValue<ServerModel>,
    private val appScope: CoroutineScope,
    private val installCoordinator: InstallCoordinator,
    private val serverInfoService: ServerInfoService,
    private val settingsService: SettingsApi,
    private val actionPolicy: ServerActionPolicy,
) {
    private val logger = KotlinLogging.logger {}

    val installStatus: StateFlow<InstallProgressSnapshot> = installCoordinator.getProgress(serverId)

    fun canUpdateOrInstallServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = actionPolicy.canUpdateOrInstallServer(powerState, installStatus)

    fun startInstall() {
        model.value.server?.let(installCoordinator::startInstall)
    }

    suspend fun checkUpdateAvailable() {
        val server = model.value.server ?: return
        val gameUpdateStatus = gameUpdate(server)
        val apiUpdateStatus = apiUpdate(server)
        val overseerUpdateStatus = overseerUpdate(server)

        model.update { state ->
            if (state.server == null) {
                state
            } else {
                state.copy(
                    hasUpdateAvailable = gameUpdateStatus,
                    apiUpdateStatus = apiUpdateStatus,
                    overseerUpdateStatus = overseerUpdateStatus,
                )
            }
        }
    }

    private suspend fun gameUpdate(server: Server): UpdateStatus =
        serverInfoService
            .canUpdateGame(server, settingsService.settings.value?.steamcmdPath)
            .fold(
                onSuccess = { if (it) UpdateStatus.Available else UpdateStatus.UpToDate },
                onFailure = { unknown(it, "Failed to check for update for ${server.profileName} (${server.id})") },
            )

    private suspend fun apiUpdate(server: Server): UpdateStatus {
        if (!server.asaApi || model.value.apiIsInstalled != true) return UpdateStatus.Unknown
        return runCatching {
            val current = serverInfoService.getCurrentApiVersion(server) ?: return@runCatching UpdateStatus.Unknown
            val latest = serverInfoService.getLatestApiVersion().getOrThrow()
            if (current == latest) UpdateStatus.UpToDate else UpdateStatus.Available
        }.getOrElse { unknown(it, "Failed to check API update for ${server.profileName} (${server.id})") }
    }

    private fun overseerUpdate(server: Server): UpdateStatus {
        if (!server.asaApi || model.value.isOverseerInstalled != true) return UpdateStatus.Unknown
        return runCatching {
            val current = serverInfoService.getCurrentOverseerVersion(server) ?: return@runCatching UpdateStatus.Unknown
            val matches = current.sameMajorMinorPatch(Version.parse(AppBuildInfo.version))
            if (matches) UpdateStatus.UpToDate else UpdateStatus.Available
        }.getOrElse { unknown(it, "Failed to check Overseer update for ${server.profileName} (${server.id})") }
    }

    private fun unknown(
        cause: Throwable,
        message: String,
    ): UpdateStatus {
        cause.rethrowIfCancellation()
        logger.error(cause) { message }
        return UpdateStatus.Unknown
    }

    fun refreshInstallationInfo() {
        model.value.initialServer?.let { refresh(it) }
    }

    fun refreshInfo() =
        appScope.launch {
            refreshInstallationInfo()
            checkUpdateAvailable()
        }

    fun refresh(server: Server) {
        if (model.value.initialServer != server) return

        appScope.launch {
            runCatching {
                model.update { state ->
                    if (state.initialServer == server) {
                        state.copy(
                            isInstalled = null,
                            version = null,
                            apiVersion = null,
                            apiIsInstalled = null,
                            isOverseerInstalled = null,
                            overseerVersion = null,
                            hasUpdateAvailable = UpdateStatus.Unknown,
                            apiUpdateStatus = UpdateStatus.Unknown,
                            overseerUpdateStatus = UpdateStatus.Unknown,
                        )
                    } else {
                        state
                    }
                }

                val info =
                    withContext(Dispatchers.IO) {
                        serverInfoService.readInstallationInfo(server)
                    }

                model.update { state ->
                    if (state.initialServer == server) {
                        state.copy(
                            isInstalled = info.isInstalled,
                            version = info.version,
                            apiIsInstalled = info.apiIsInstalled,
                            apiVersion = info.apiVersion,
                            isOverseerInstalled = info.overseerIsInstalled,
                            overseerVersion = info.overseerVersion,
                        )
                    } else {
                        state
                    }
                }
            }.onFailure {
                it.rethrowIfCancellation()
                logger.error(it) { "Failed to refresh installation info for ${server.profileName} (${server.id})" }
            }
        }
    }

    fun openServerDir(): Result<Unit> =
        runCatching {
            val location =
                model.value.server?.installationLocation
                    ?: return Result.failure(IllegalStateException("Server not loaded"))
            Desktop.getDesktop().open(File(location))
        }
}

// runCatching around suspend calls must not swallow cancellation.
private fun Throwable.rethrowIfCancellation() {
    if (this is CancellationException) throw this
}
