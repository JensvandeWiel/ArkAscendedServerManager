@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface ServersService {
    val servers: StateFlow<Map<Uuid, Server>>
    val error: StateFlow<String?>

    fun loadServers()

    fun createServer(new: NewServer = NewServer()): Server?

    fun getServer(serverId: Uuid): Result<Server>

    fun deleteServer(server: Server): Result<Unit>

    fun updateServer(server: Server): Result<Unit>

    fun importServer(path: String): Result<Server>

    fun cloneServer(server: Server): Result<Server>
}
