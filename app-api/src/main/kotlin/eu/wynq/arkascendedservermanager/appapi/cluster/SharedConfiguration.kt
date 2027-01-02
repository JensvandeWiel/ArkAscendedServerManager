package eu.wynq.arkascendedservermanager.appapi.cluster

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.model.Server

/**
 * The settings servers share, and what a cluster does to its members. The manager's shared settings apply to every
 * server, a cluster's go over them, and a server may override either.
 */
interface SharedConfiguration {
    /** What [scope] itself shares. */
    fun shared(scope: Scope): SharedSettings?

    /** What applies to [server]: the manager's and its cluster's together. */
    fun effective(server: Server): SharedSettings?

    /** Saves [new] and gives it to every server of the scope, leaving their overrides alone. */
    fun share(
        scope: Scope,
        new: SharedSettings,
    )

    /** The servers keep the values they have, unless a wider scope shares one. */
    fun unshare(
        scope: Scope,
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
