package eu.wynq.arkascendedservermanager.appapi

data class ServerInstallationSnapshot(
    val isInstalled: Boolean,
    val apiIsInstalled: Boolean,
    val apiVersion: String?,
    val overseerIsInstalled: Boolean,
    val overseerVersion: String?,
    val version: String?,
)
