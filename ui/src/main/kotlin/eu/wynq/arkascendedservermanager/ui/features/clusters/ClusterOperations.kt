@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.changes.overriddenSettings
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterConfiguration
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterFacts
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import java.io.File
import kotlin.uuid.ExperimentalUuidApi

/** A cluster's checks and its power buttons. */
class ClusterOperations(
    private val info: ServerInfoService,
    private val power: PowerCoordinator,
    private val installs: InstallCoordinator,
    private val configuration: ClusterConfiguration,
) {
    /** Reads the disk, so not for the UI thread. */
    fun facts(
        cluster: ClusterSummaryDto,
        members: List<Server>,
    ): ClusterFacts {
        val found = members.associate { it.id to info.readInstallationInfo(it) }
        return ClusterFacts(
            folderExists = cluster.directory?.let { File(it).isDirectory } ?: true,
            outdatedScripts = found.filterValues { it.scriptOutdated }.keys,
            versions = found.mapValues { it.value.version },
            overrides =
                configuration.shared(cluster.id)?.let { current ->
                    members.associate { member -> member.id to overriddenSettings(member, current).map { it.name } }
                } ?: emptyMap(),
        )
    }

    fun startAll(members: List<Server>) {
        val eligible =
            members.filter {
                state(it) in setOf(PowerState.Stopped, PowerState.Crashed) && info.isInstalled(it)
            }
        if (eligible.isEmpty()) {
            val reason =
                when {
                    members.none { info.isInstalled(it) } -> "No installed servers in this cluster"
                    members.any { state(it) == PowerState.Unknown } ->
                        "Waiting for server status — try again in a moment"
                    else -> "No stopped servers to start"
                }
            ToastBannerManager.show(ToastBannerType.INFO, reason)
            return
        }
        eligible.forEach(power::startServer)
        ToastBannerManager.show(ToastBannerType.INFO, "Starting ${eligible.joinToString { it.profileName }}")
    }

    fun stopAll(members: List<Server>) {
        val eligible = members.filter { state(it) in setOf(PowerState.Running, PowerState.Starting) }
        if (eligible.isEmpty()) {
            val reason =
                if (members.any { state(it) == PowerState.Unknown }) {
                    "Waiting for server status — try again in a moment"
                } else {
                    "No running servers to stop"
                }
            ToastBannerManager.show(ToastBannerType.INFO, reason)
            return
        }
        eligible.forEach(power::stopServer)
        ToastBannerManager.show(ToastBannerType.INFO, "Stopping ${eligible.joinToString { it.profileName }}")
    }

    fun updateAll(members: List<Server>) {
        val eligible = members.filter { state(it) in setOf(PowerState.Stopped, PowerState.Crashed) }
        if (eligible.isEmpty()) {
            val reason =
                if (members.any { state(it) == PowerState.Unknown }) {
                    "Waiting for server status — try again in a moment"
                } else {
                    "Stop servers before updating"
                }
            ToastBannerManager.show(ToastBannerType.INFO, reason)
            return
        }
        eligible.forEach(installs::startInstall)
        ToastBannerManager.show(ToastBannerType.INFO, "Updating ${eligible.joinToString { it.profileName }}")
    }

    private fun state(server: Server) = power.getPowerState(server).value
}
