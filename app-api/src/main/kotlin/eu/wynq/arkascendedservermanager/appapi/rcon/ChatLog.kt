@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.rcon

import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class ChatMessage(
    val timeMillis: Long,
    val text: String,
)

/** The chat of the running servers, recorded for as long as the manager is open and kept on disk. */
interface ChatLog {
    /** The newest messages of a server, oldest first. */
    fun messages(serverId: Uuid): StateFlow<List<ChatMessage>>

    fun clear(serverId: Uuid)

    fun shutdown()
}
