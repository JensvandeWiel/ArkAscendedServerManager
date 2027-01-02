@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.uuid.ExperimentalUuidApi

private val logger = KotlinLogging.logger {}

/** Keeps the members of a cluster on its shared settings. */
class SharedOperations(
    private val clusters: ClustersApi,
    private val servers: ServersService,
    private val info: ServerInfoService,
) {
    fun shared(clusterId: String): SharedSettings? = clusters.sharedSettings(clusterId)

    /** Saves [new] and gives it to every member, leaving their overrides alone. */
    fun share(
        clusterId: String,
        new: SharedSettings,
    ) {
        val old = shared(clusterId)
        clusters.saveSharedSettings(clusterId, new).onSuccess {
            members(clusterId).forEach { member -> save(member, followShared(member, old, new)) }
        }
    }

    /** The members keep the values they have. */
    fun unshare(
        clusterId: String,
        ids: Set<String>,
    ) {
        val old = shared(clusterId) ?: return
        clusters.saveSharedSettings(clusterId, old.copy(keys = old.keys - ids))
    }

    fun useClusterValues(
        clusterId: String,
        members: List<Server>,
    ) {
        val current = shared(clusterId) ?: return
        members.forEach { save(it, applyShared(it, current)) }
    }

    private fun members(clusterId: String) =
        servers.servers.value.values
            .filter { it.cluster?.id?.toString() == clusterId }

    private fun save(
        before: Server,
        after: Server,
    ) {
        if (before == after) return
        servers.updateServer(after).onSuccess {
            info.createStartupScript(after).onFailure {
                logger.error(it) { "Failed to create startup script for ${after.profileName} (${after.id})" }
                ToastBannerManager.show(ToastBannerType.ERROR, "${after.profileName}: ${it.message}")
            }
        }
    }
}
