package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.compositionLocalOf

/** A setting the server's cluster shares. [useCluster] puts the cluster's value back. */
data class ClusterMark(
    val overridden: Boolean,
    val useCluster: () -> Unit,
)

/** The marks of the shared settings, by the label of their row. */
val LocalClusterMarks = compositionLocalOf<Map<String, ClusterMark>> { emptyMap() }
