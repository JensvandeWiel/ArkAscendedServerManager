@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import kotlin.uuid.ExperimentalUuidApi

data class ClustersModel(
    val isDeleteClusterDialogOpen: Cluster? = null,
)
