@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlin.uuid.ExperimentalUuidApi

/** Keeps the members of a cluster on its shared settings. */
class SharedOperations(
    private val clusters: ClustersApi,
    private val servers: ServersService,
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
        if (before != after) servers.updateServer(after)
    }
}
