package eu.wynq.arkascendedservermanager.appapi.cluster

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.model.Server

/** What a cluster does to the configuration of its members. */
interface ClusterConfiguration {
    fun shared(clusterId: String): SharedSettings?

    /** Saves [new] and gives it to every member, leaving their overrides alone. */
    fun share(
        clusterId: String,
        new: SharedSettings,
    )

    /** The members keep the values they have. */
    fun unshare(
        clusterId: String,
        ids: Set<String>,
    )

    fun addMember(
        cluster: ClusterSummaryDto,
        server: Server,
    )

    fun removeMember(server: Server)

    /** Reads the disk, so not for the UI thread. */
    fun facts(
        cluster: ClusterSummaryDto,
        members: List<Server>,
    ): ClusterFacts

    fun fix(
        cluster: ClusterSummaryDto,
        issue: ClusterIssue,
    )

    /** [folder] null keeps the cluster's data under the data path. */
    fun setIdentity(
        cluster: ClusterSummaryDto,
        gameId: String,
        folder: String?,
    )
}
