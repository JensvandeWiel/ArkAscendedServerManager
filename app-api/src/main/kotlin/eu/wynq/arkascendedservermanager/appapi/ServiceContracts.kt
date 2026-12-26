package eu.wynq.arkascendedservermanager.appapi

/**
 * Transport-agnostic contracts implemented by headless :app-core and suitable for RPC/HTTP/WebSocket layers.
 */
interface ServerQueryApi {
    suspend fun listServers(): List<ServerSummaryDto>

    suspend fun getServer(serverId: String): ServerSummaryDto?
}

interface ClusterQueryApi {
    suspend fun listClusters(): List<ClusterSummaryDto>
}

interface SettingsApi {
    suspend fun getSettings(): SettingsDto?

    suspend fun saveSettings(settings: SettingsDto): Result<Unit>
}

interface OptionSchemaApi {
    fun getOptionSchema(): OptionSchemaDto
}
