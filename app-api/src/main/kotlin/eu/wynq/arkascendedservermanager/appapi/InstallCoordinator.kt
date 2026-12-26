@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.coroutines.flow.StateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface InstallCoordinator {
    fun getProgress(serverId: Uuid): StateFlow<InstallProgressSnapshot>

    fun startInstall(server: Server)
}
