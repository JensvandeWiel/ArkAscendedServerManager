package eu.wynq.arkascendedservermanager.ui.features.servers

import eu.wynq.arkascendedservermanager.appapi.model.Server

data class ServersModel(
    val importServersDialogOpen: Boolean = false,
    val newServerDialogOpen: Boolean = false,
    val serverToDelete: Server? = null,
)

/** What the list shows of a server's install. */
data class ServerStatus(
    val isInstalled: Boolean,
    val apiIsInstalled: Boolean,
    val isOverseerInstalled: Boolean,
    val overseerVersion: String?,
    val version: String?,
    val hasUpdate: Boolean = false,
)
