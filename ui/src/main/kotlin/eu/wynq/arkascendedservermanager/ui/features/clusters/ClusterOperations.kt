@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterFacts
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterIssue
import eu.wynq.arkascendedservermanager.appapi.cluster.IssueKind
import eu.wynq.arkascendedservermanager.appapi.ini.allowingTransfers
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.withFreePorts
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.File
import kotlin.uuid.ExperimentalUuidApi

private val logger = KotlinLogging.logger {}

/** What is done to all of a cluster at once: its checks, their fixes and the power buttons. */
class ClusterOperations(
    private val clusters: ClustersApi,
    private val servers: ServersService,
    private val info: ServerInfoService,
    private val power: PowerCoordinator,
    private val installs: InstallCoordinator,
    private val shared: SharedOperations,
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
                shared.shared(cluster.id)?.let { current ->
                    members.associate { member -> member.id to overriddenSettings(member, current).map { it.name } }
                } ?: emptyMap(),
        )
    }

    /** False for the issues only the user can decide on. */
    fun canFix(issue: ClusterIssue) =
        issue.kind !in setOf(IssueKind.ADMIN_PASSWORD_EMPTY, IssueKind.MODS_DIFFER, IssueKind.VERSIONS_DIFFER)

    fun fix(
        cluster: ClusterSummaryDto,
        issue: ClusterIssue,
    ) {
        when (issue.kind) {
            IssueKind.TRANSFERS_BLOCKED ->
                issue.servers.forEach { server ->
                    val ini = server.gameUserSettings
                    save(
                        server.copy(
                            gameUserSettings = ini.copy(serverSettings = ini.serverSettings.allowingTransfers()),
                        ),
                    )
                }
            IssueKind.PORT_CLASH -> separatePorts(issue.servers)
            IssueKind.SETTINGS_OVERRIDDEN -> shared.useClusterValues(cluster.id, issue.servers)
            IssueKind.FOLDER_MISSING -> cluster.directory?.let { File(it).mkdirs() }
            IssueKind.SCRIPT_OUTDATED -> issue.servers.forEach(::writeScript)
            IssueKind.RCON_OFF ->
                issue.servers.forEach { server ->
                    val administration = server.settings.administration.copy(rconEnabled = true)
                    save(server.copy(settings = server.settings.copy(administration = administration)))
                }
            IssueKind.ADMIN_PASSWORD_EMPTY, IssueKind.MODS_DIFFER, IssueKind.VERSIONS_DIFFER -> Unit
        }
        clusters.loadClusters()
    }

    // The first of the servers keeps its ports, the others move.
    private fun separatePorts(clashing: List<Server>) {
        val ids = clashing.drop(1).mapTo(mutableSetOf()) { it.id }
        val taken =
            servers.servers.value.values
                .filter { it.id !in ids }
                .map { it.settings.administration }
                .toMutableList()
        clashing.drop(1).forEach { server ->
            val administration = server.settings.administration.withFreePorts(taken)
            taken += administration
            save(server.copy(settings = server.settings.copy(administration = administration)))
        }
    }

    fun setIdentity(
        cluster: ClusterSummaryDto,
        gameId: String,
        folder: String?,
    ) {
        clusters.updateCluster(cluster.id, gameId, folder).onSuccess {
            servers.loadServers()
            servers.servers.value.values
                .filter { it.cluster?.id?.toString() == cluster.id }
                .forEach(::writeScript)
        }
    }

    private fun save(server: Server) {
        servers.updateServer(server).onSuccess { writeScript(server) }
    }

    private fun writeScript(server: Server) {
        info.createStartupScript(server).onFailure {
            logger.error(it) { "Failed to create startup script for ${server.profileName} (${server.id})" }
            ToastBannerManager.show(ToastBannerType.ERROR, "${server.profileName}: ${it.message}")
        }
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
