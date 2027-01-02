package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import kotlinx.coroutines.flow.StateFlow

/**
 * Transport-agnostic contracts implemented by headless :app-core and suitable for RPC/HTTP/WebSocket layers.
 */
interface ClustersApi {
    /** Clusters keyed by id. */
    val clusters: StateFlow<Map<String, ClusterSummaryDto>>
    val error: StateFlow<String?>

    fun loadClusters()

    /** The full cluster, for assigning it to a server. */
    fun findCluster(clusterId: String): Cluster?

    fun createCluster(): Result<ClusterSummaryDto>

    fun renameCluster(
        clusterId: String,
        name: String,
    ): Result<Unit>

    fun deleteCluster(clusterId: String): Result<Unit>

    /** Null while the cluster shares nothing. */
    fun sharedSettings(clusterId: String): SharedSettings? = null

    fun saveSharedSettings(
        clusterId: String,
        shared: SharedSettings,
    ): Result<Unit> = Result.success(Unit)

    /** [folder] null keeps the cluster's data under the data path. */
    fun updateCluster(
        clusterId: String,
        gameId: String,
        folder: String?,
    ): Result<Unit>
}

interface SettingsApi {
    val settings: StateFlow<SettingsDto?>
    val error: StateFlow<String?>

    fun loadSettings()

    fun updateSettings(settings: SettingsDto): Result<Unit>
}

interface OptionSchemaApi {
    fun getOptionSchema(): OptionSchemaDto
}
