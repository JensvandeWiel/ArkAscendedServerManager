@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.changes.applyShared
import eu.wynq.arkascendedservermanager.appapi.changes.followShared
import eu.wynq.arkascendedservermanager.appapi.changes.overriddenSettings
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterConfiguration
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterFacts
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterIssue
import eu.wynq.arkascendedservermanager.appapi.cluster.IssueKind
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.ini.allowingTransfers
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.withFreePorts
import java.io.File
import kotlin.uuid.ExperimentalUuidApi

class ClusterConfigurationImpl(
    private val clusters: ClustersApi,
    private val servers: ServersService,
    private val info: ServerInfoService,
) : ClusterConfiguration {
    override fun shared(clusterId: String): SharedSettings? = clusters.sharedSettings(clusterId)

    override fun share(
        clusterId: String,
        new: SharedSettings,
    ) {
        val old = shared(clusterId)
        clusters.saveSharedSettings(clusterId, new).onSuccess {
            members(clusterId).forEach { servers.save(it, followShared(it, old, new)) }
        }
    }

    override fun unshare(
        clusterId: String,
        ids: Set<String>,
    ) {
        val old = shared(clusterId) ?: return
        clusters.saveSharedSettings(clusterId, old.copy(keys = old.keys - ids))
    }

    override fun addMember(
        cluster: ClusterSummaryDto,
        server: Server,
    ) {
        val found = clusters.findCluster(cluster.id) ?: return
        val joined = server.copy(cluster = found).withoutOwnCluster()
        // A new member takes what the cluster shares.
        servers.move(shared(cluster.id)?.let { applyShared(joined, it) } ?: joined, clusters)
    }

    override fun removeMember(server: Server) = servers.move(server.copy(cluster = null).withoutOwnCluster(), clusters)

    override fun facts(
        cluster: ClusterSummaryDto,
        members: List<Server>,
    ): ClusterFacts {
        val found = members.associate { it.id to info.readInstallationInfo(it) }
        val current = shared(cluster.id)
        return ClusterFacts(
            folderExists = cluster.directory?.let { File(it).isDirectory } ?: true,
            outdatedScripts = found.filterValues { it.scriptOutdated }.keys,
            versions = found.mapValues { it.value.version },
            overrides =
                current
                    ?.let {
                        members.associate { member ->
                            member.id to
                                overriddenSettings(member, it).map { c -> c.name }
                        }
                    }.orEmpty(),
        )
    }

    override fun fix(
        cluster: ClusterSummaryDto,
        issue: ClusterIssue,
    ) {
        when (issue.kind) {
            IssueKind.TRANSFERS_BLOCKED -> issue.servers.forEach { servers.allowTransfers(it) }
            IssueKind.PORT_CLASH -> servers.separatePorts(issue.servers)
            IssueKind.SETTINGS_OVERRIDDEN -> useClusterValues(cluster.id, issue.servers)
            IssueKind.FOLDER_MISSING -> cluster.directory?.let { File(it).mkdirs() }
            // Saving writes the launch script.
            IssueKind.SCRIPT_OUTDATED -> issue.servers.forEach { servers.updateServer(it) }
            IssueKind.RCON_OFF -> issue.servers.forEach { servers.change(it) { copy(rconEnabled = true) } }
            IssueKind.ADMIN_PASSWORD_EMPTY, IssueKind.MODS_DIFFER, IssueKind.VERSIONS_DIFFER -> Unit
        }
        clusters.loadClusters()
    }

    override fun setIdentity(
        cluster: ClusterSummaryDto,
        gameId: String,
        folder: String?,
    ) {
        clusters.updateCluster(cluster.id, gameId, folder).onSuccess {
            servers.loadServers()
            members(cluster.id).forEach { servers.updateServer(it) }
        }
    }

    private fun members(clusterId: String) =
        servers.servers.value.values
            .filter { it.cluster?.id?.toString() == clusterId }

    // The launch line takes both from the cluster.
    private fun Server.withoutOwnCluster(): Server {
        val administration = settings.administration.copy(clusterId = null, clusterDirOverride = null)
        return copy(settings = settings.copy(administration = administration))
    }

    private fun useClusterValues(
        clusterId: String,
        members: List<Server>,
    ) {
        val current = shared(clusterId) ?: return
        members.forEach { servers.save(it, applyShared(it, current)) }
    }
}

private fun ServersService.save(
    before: Server,
    after: Server,
) {
    if (before != after) updateServer(after)
}

private fun ServersService.change(
    server: Server,
    change: Administration.() -> Administration,
) {
    updateServer(server.copy(settings = server.settings.copy(administration = server.settings.administration.change())))
}

private fun ServersService.allowTransfers(server: Server) {
    val ini = server.gameUserSettings
    val settings = ini.serverSettings.allowingTransfers()
    updateServer(server.copy(gameUserSettings = ini.copy(serverSettings = settings)))
}

// The first of the servers keeps its ports, the others move.
private fun ServersService.separatePorts(clashing: List<Server>) {
    val moving = clashing.drop(1)
    val taken =
        servers.value.values
            .filter { server -> moving.none { it.id == server.id } }
            .map { it.settings.administration }
            .toMutableList()
    moving.forEach { server ->
        val administration = server.settings.administration.withFreePorts(taken)
        taken += administration
        updateServer(server.copy(settings = server.settings.copy(administration = administration)))
    }
}

private fun ServersService.move(
    server: Server,
    clusters: ClustersApi,
) {
    if (updateServer(server).isSuccess) clusters.loadClusters()
}
