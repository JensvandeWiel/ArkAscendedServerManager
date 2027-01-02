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
    /** What `-clusterid` is set to; servers transfer to each other when it is the same. */
    val gameId: String = id.toString(),
    /** The folder chosen for this cluster; null uses the manager's data path. */
    val folder: String? = null,
    /** Where the cluster's data is kept: [folder], or the data path. */
    val directory: String? = folder,
) {
    fun validate() = name.isNotBlank() && name.length <= 255
}

private const val MAX_GAME_ID_LENGTH = 255

/** An id goes on the launch line unquoted, between other arguments. */
fun isValidGameClusterId(id: String) =
    id.isNotBlank() && id.length <= MAX_GAME_ID_LENGTH && id.none { it.isWhitespace() || it == '"' || it == '?' }
