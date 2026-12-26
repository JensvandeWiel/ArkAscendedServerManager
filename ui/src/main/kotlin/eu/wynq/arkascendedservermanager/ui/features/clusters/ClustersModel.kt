@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import kotlin.uuid.ExperimentalUuidApi

data class ClustersModel(
    val isDeleteClusterDialogOpen: ClusterSummaryDto? = null,
)
