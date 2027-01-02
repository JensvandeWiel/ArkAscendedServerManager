@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlin.uuid.ExperimentalUuidApi

/** Which servers a cluster has. */
class ClusterMembers(
    private val clustersService: ClustersApi,
    private val serversService: ServersService,
) {
    fun add(
        cluster: ClusterSummaryDto,
        server: Server,
    ) {
        val found = clustersService.findCluster(cluster.id) ?: return
        val joined = server.copy(cluster = found).withoutOwnCluster()
        // A new member takes what the cluster shares.
        move(clustersService.sharedSettings(cluster.id)?.let { applyShared(joined, it) } ?: joined)
    }

    fun remove(server: Server) {
        move(server.copy(cluster = null).withoutOwnCluster())
    }

    // The launch line takes both from the cluster.
    private fun Server.withoutOwnCluster(): Server {
        val administration = settings.administration.copy(clusterId = null, clusterDirOverride = null)
        return copy(settings = settings.copy(administration = administration))
    }

    private fun move(server: Server) {
        if (serversService.updateServer(server).isSuccess) clustersService.loadClusters()
    }
}
