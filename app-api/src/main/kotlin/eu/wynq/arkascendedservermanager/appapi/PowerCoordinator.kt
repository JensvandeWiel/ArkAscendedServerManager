@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface PowerCoordinator {
    fun getPowerState(server: Server): StateFlow<PowerState>

    /** The configuration the server was last started with; null when that is not known. */
    fun appliedConfig(server: Server): StateFlow<Server?> = MutableStateFlow(null)

    fun startServer(server: Server)

    fun stopServer(server: Server)

    fun killServer(server: Server)

    fun removeServer(serverId: Uuid)

    fun shutdown()
}
