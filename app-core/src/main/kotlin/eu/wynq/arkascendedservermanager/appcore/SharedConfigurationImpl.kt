@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.changes.applyShared
import eu.wynq.arkascendedservermanager.appapi.changes.followShared
import eu.wynq.arkascendedservermanager.appapi.changes.layered
import eu.wynq.arkascendedservermanager.appapi.changes.overriddenSettings
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterFacts
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterIssue
import eu.wynq.arkascendedservermanager.appapi.cluster.IssueKind
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedConfiguration
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.ini.allowingTransfers
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.withFreePorts
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsStore
import java.io.File
import kotlin.uuid.ExperimentalUuidApi

class SharedConfigurationImpl(
    private val clusters: ClustersApi,
    private val servers: ServersService,
    private val info: ServerInfoService,
    private val manager: SettingsStore,
) : SharedConfiguration {
    override fun shared(scope: Scope): SharedSettings? =
        when (scope) {
            Scope.Manager -> manager.getShared().getOrNull()
            is Scope.Cluster -> clusters.sharedSettings(scope.id)
            is Scope.Server, is Scope.Group -> null
        }

    override fun effective(server: Server): SharedSettings? =
        layered(shared(Scope.Manager), server.cluster?.let { shared(Scope.Cluster(it.id.toString())) })

    override fun share(
        scope: Scope,
        new: SharedSettings,
    ) {
        if (scope is Scope.Server || scope is Scope.Group) return
        val members = servers.members(scope)
        val before = members.associate { it.id to effective(it) }
        val saved =
            when (scope) {
                Scope.Manager -> manager.saveShared(new)
                is Scope.Cluster -> clusters.saveSharedSettings(scope.id, new)
                is Scope.Server, is Scope.Group -> return
            }
        saved.onSuccess {
            members.forEach { member ->
                val now = effective(member) ?: return@forEach
                servers.save(member, followShared(member, before[member.id], now))
            }
        }
    }

    override fun unshare(
        scope: Scope,
        ids: Set<String>,
    ) {
        val old = shared(scope) ?: return
        share(scope, old.copy(keys = old.keys - ids))
    }

    override fun addMember(
        cluster: ClusterSummaryDto,
        server: Server,
    ) {
        val found = clusters.findCluster(cluster.id) ?: return
        val joined = server.copy(cluster = found).withoutOwnCluster()
        // A new member takes what the cluster shares.
        val own = shared(Scope.Cluster(cluster.id))
        servers.move(own?.let { applyShared(joined, it) } ?: joined, clusters)
    }

    override fun removeMember(server: Server) {
        val left = server.copy(cluster = null).withoutOwnCluster()
        // What only the cluster shared stays as it is; the manager's settings apply again.
        val now = effective(left)
        servers.move(now?.let { followShared(left, effective(server), it) } ?: left, clusters)
    }

    override fun facts(
        cluster: ClusterSummaryDto,
        members: List<Server>,
    ): ClusterFacts {
        val found = members.associate { it.id to info.readInstallationInfo(it) }
        return ClusterFacts(
            folderExists = cluster.directory?.let { File(it).isDirectory } ?: true,
            outdatedScripts = found.filterValues { it.scriptOutdated }.keys,
            versions = found.mapValues { it.value.version },
            overrides =
                members.associate { member ->
                    val applies = effective(member)
                    member.id to applies?.let { overriddenSettings(member, it) }.orEmpty().map { it.name }
                },
        )
    }

    override fun fix(
        cluster: ClusterSummaryDto,
        issue: ClusterIssue,
    ) {
        when (issue.kind) {
            IssueKind.TRANSFERS_BLOCKED -> issue.servers.forEach { servers.allowTransfers(it) }
            IssueKind.PORT_CLASH -> servers.separatePorts(issue.servers)
            IssueKind.SETTINGS_OVERRIDDEN -> useSharedValues(issue.servers)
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
            servers.members(Scope.Cluster(cluster.id)).forEach { servers.updateServer(it) }
        }
    }

    // The launch line takes both from the cluster.
    private fun Server.withoutOwnCluster(): Server {
        val administration = settings.administration.copy(clusterId = null, clusterDirOverride = null)
        return copy(settings = settings.copy(administration = administration))
    }

    private fun useSharedValues(members: List<Server>) {
        members.forEach { member -> effective(member)?.let { servers.save(member, applyShared(member, it)) } }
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

private fun ServersService.members(scope: Scope): List<Server> {
    val all = servers.value.values
    return when (scope) {
        Scope.Manager -> all.toList()
        is Scope.Cluster -> all.filter { it.cluster?.id?.toString() == scope.id }
        is Scope.Server -> all.filter { it.id.toString() == scope.id }
        is Scope.Group -> all.filter { it.id.toString() in scope.servers }
    }
}
