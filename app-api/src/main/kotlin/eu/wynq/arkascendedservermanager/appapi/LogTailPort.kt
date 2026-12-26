package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.coroutines.flow.Flow

interface LogTailPort {
    fun tailServerLog(server: Server): Flow<String>
}
