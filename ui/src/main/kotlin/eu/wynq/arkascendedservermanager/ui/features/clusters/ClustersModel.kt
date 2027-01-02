@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import kotlin.uuid.ExperimentalUuidApi

/** The name dialog: for a new cluster when [cluster] is null. */
data class ClusterNaming(
    val cluster: ClusterSummaryDto? = null,
)

data class ClustersModel(
    val isDeleteClusterDialogOpen: ClusterSummaryDto? = null,
    val selected: String? = null,
    val page: ClusterFeature = clusterOverview,
    val naming: ClusterNaming? = null,
)
