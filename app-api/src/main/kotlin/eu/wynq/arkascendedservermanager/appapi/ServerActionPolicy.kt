package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.model.Server

/** Which actions a server's current state allows. */
interface ServerActionPolicy {
    fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
        isInstalled: Boolean?,
        apiIsInstalled: Boolean?,
        isOverseerInstalled: Boolean?,
        overseerVersion: String?,
        currentAppVersion: String,
    ): Boolean

    fun canStopServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean

    fun canKillServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean

    fun canUpdateOrInstallServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean
}
