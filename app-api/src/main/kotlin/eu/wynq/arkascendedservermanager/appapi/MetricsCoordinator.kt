@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** What a running server used at one moment. [players] is null when RCON cannot say. */
data class MetricsSample(
    val timeMillis: Long,
    val cpuPercent: Double,
    val memoryBytes: Long,
    val players: Int?,
)

/** What this machine has, to read a server's use against. */
data class HostCapacity(
    val logicalProcessors: Int,
    val memoryBytes: Long,
)

interface MetricsCoordinator {
    val capacity: HostCapacity

    /**
     * The samples of [server] since it was seen running, oldest first, and empty while it is not running.
     * Asking starts watching it; nothing is kept once the manager closes.
     */
    fun history(server: Server): StateFlow<List<MetricsSample>>

    fun removeServer(serverId: Uuid)

    fun shutdown()
}
