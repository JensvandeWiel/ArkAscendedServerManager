package eu.wynq.arkascendedservermanager.appapi

import kotlinx.serialization.Serializable

/**
 * Transport-agnostic, serializable DTOs for desktop UI, CLI, and future WebUI/daemon clients.
 */
@Serializable
data class ClusterSummaryDto(
    val id: String,
    val name: String,
    val serverIds: List<String> = emptyList(),
    val gameId: String = id,
    val folder: String? = null,
    val directory: String? = folder,
)

@Serializable
data class SettingsDto(
    val dataPath: String,
    val steamcmdPath: String,
)
