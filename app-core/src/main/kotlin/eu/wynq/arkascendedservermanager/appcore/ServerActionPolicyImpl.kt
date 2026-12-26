package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.managers.Idle
import eu.wynq.arkascendedservermanager.core.managers.InstallDone
import eu.wynq.arkascendedservermanager.core.managers.InstallError
import eu.wynq.arkascendedservermanager.core.managers.InstallStatus
import eu.wynq.arkascendedservermanager.core.managers.InstallingGame
import eu.wynq.arkascendedservermanager.core.managers.PowerManager
import eu.wynq.arkascendedservermanager.core.managers.Preparing

class ServerActionPolicyImpl : ServerActionPolicy {
    override fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
        isInstalled: Boolean?,
        apiIsInstalled: Boolean?,
        isOverseerInstalled: Boolean?,
        overseerVersion: String?,
        currentAppVersion: String,
    ): Boolean =
        PowerManager.canStartServer(
            server = server,
            powerState = powerState,
            installStatus = installStatus.toLegacyStatus(),
            isInstalled = isInstalled,
            apiIsInstalled = apiIsInstalled,
            isOverseerInstalled = isOverseerInstalled,
            overseerVersion = overseerVersion,
            currentAppVersion = currentAppVersion,
        )

    override fun canStopServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = PowerManager.canStopServer(powerState, installStatus.toLegacyStatus())

    override fun canKillServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = PowerManager.canKillServer(powerState, installStatus.toLegacyStatus())

    override fun canUpdateOrInstallServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = PowerManager.canUpdateOrInstallServer(powerState, installStatus.toLegacyStatus())

    private fun InstallProgressSnapshot.toLegacyStatus(): InstallStatus =
        when (this) {
            InstallProgressSnapshot.Idle -> Idle()
            InstallProgressSnapshot.Done -> InstallDone()
            is InstallProgressSnapshot.Failed -> InstallError(reason)
            InstallProgressSnapshot.Preparing,
            InstallProgressSnapshot.InstallingApi,
            is InstallProgressSnapshot.InstallingGame,
            -> Preparing()
        }
}
