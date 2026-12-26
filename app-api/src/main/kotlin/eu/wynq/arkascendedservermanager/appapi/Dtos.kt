package eu.wynq.arkascendedservermanager.appapi

import kotlinx.serialization.Serializable

/**
 * Transport-agnostic, serializable DTOs for desktop UI, CLI, and future WebUI/daemon clients.
 */
@Serializable
enum class PowerStateDto {
    RUNNING,
    STARTING,
    STOPPED,
    UNKNOWN,
    STOPPING,
    CRASHED,
}

@Serializable
data class ServerSummaryDto(
    val id: String,
    val profileName: String,
    val installationLocation: String,
    val map: String,
    val serverPort: Int,
    val queryPort: Int,
    val rconPort: Int,
    val slots: Int,
    val asaApi: Boolean,
    val clusterId: String? = null,
    val clusterName: String? = null,
)

@Serializable
data class ClusterSummaryDto(
    val id: String,
    val name: String,
    val serverIds: List<String> = emptyList(),
)

@Serializable
data class SettingsDto(
    val dataPath: String,
    val steamcmdPath: String,
)

@Serializable
data class OptionDescriptorDto(
    val key: String,
    val file: String,
    val section: String,
    val field: String,
    val type: String,
    val defaultValue: String? = null,
    val unsure: Boolean = false,
    val kind: String? = null,
)

@Serializable
data class OptionSchemaDto(
    val version: Int = 1,
    val options: List<OptionDescriptorDto>,
)
