package eu.wynq.arkascendedservermanager.appapi

import kotlinx.coroutines.flow.StateFlow

/**
 * Transport-agnostic contracts implemented by headless :app-core and suitable for RPC/HTTP/WebSocket layers.
 */
interface ServerQueryApi {
    suspend fun listServers(): List<ServerSummaryDto>

    suspend fun getServer(serverId: String): ServerSummaryDto?
}

interface ClustersApi {
    /** Clusters keyed by id. */
    val clusters: StateFlow<Map<String, ClusterSummaryDto>>
    val error: StateFlow<String?>

    fun loadClusters()

    fun createCluster(): Result<ClusterSummaryDto>

    fun renameCluster(
        clusterId: String,
        name: String,
    ): Result<Unit>

    fun deleteCluster(clusterId: String): Result<Unit>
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
