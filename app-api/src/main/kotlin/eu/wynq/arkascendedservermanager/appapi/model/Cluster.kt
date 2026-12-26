@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.model

import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
data class Cluster(
    val id: Uuid,
    val name: String,
    val servers: List<Server> = emptyList(),
) {
    fun validate() = name.isNotBlank() && name.length <= 255
}
