@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.uuid.ExperimentalUuidApi

private val logger = KotlinLogging.logger {}

/** Which servers a cluster has. */
class ClusterMembers(
    private val clustersService: ClustersApi,
    private val serversService: ServersService,
    private val serverInfoService: ServerInfoService,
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
        if (serversService.updateServer(server).isFailure) return
        clustersService.loadClusters()
        serverInfoService.createStartupScript(server).onFailure {
            logger.error(it) { "Failed to create startup script for ${server.profileName} (${server.id})" }
            ToastBannerManager.show(ToastBannerType.ERROR, "${server.profileName}: ${it.message}")
        }
    }
}
