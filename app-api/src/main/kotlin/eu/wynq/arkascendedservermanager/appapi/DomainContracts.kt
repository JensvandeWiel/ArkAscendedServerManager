package eu.wynq.arkascendedservermanager.appapi

import kotlinx.serialization.Serializable

@Serializable
enum class PowerOperation {
    START,
    STOP,
    KILL,
}

@Serializable
enum class GameInstallPhase {
    STEAMCMD_INSTALLING,
    STEAMCMD_UPDATING,
    VALIDATING,
    DOWNLOADING,
    PREALLOCATING,
    COMMITTING,
    RECONFIGURING,
    OTHER,
}

@Serializable
sealed interface InstallProgressSnapshot {
    fun isInstalling(): Boolean = !(this is Idle || this is Done || this is Failed)

    @Serializable
    data object Idle : InstallProgressSnapshot

    @Serializable
    data object Preparing : InstallProgressSnapshot

    @Serializable
    data object InstallingApi : InstallProgressSnapshot

    @Serializable
    data class InstallingGame(
        val phase: GameInstallPhase,
        val progressPercent: Float? = null,
    ) : InstallProgressSnapshot

    @Serializable
    data object Done : InstallProgressSnapshot

    @Serializable
    data class Failed(
        val reason: String,
    ) : InstallProgressSnapshot
}

@Serializable
sealed interface DomainEvent {
    @Serializable
    data class PowerOperationFailed(
        val serverId: String,
        val profileName: String,
        val operation: PowerOperation,
        val reason: String?,
    ) : DomainEvent

    @Serializable
    data class WebhookFailed(
        val serverId: String,
        val profileName: String,
        val reason: String?,
    ) : DomainEvent

    @Serializable
    data class InstallCompleted(
        val serverId: String,
        val profileName: String,
    ) : DomainEvent

    @Serializable
    data class InstallFailed(
        val serverId: String,
        val profileName: String,
        val reason: String?,
    ) : DomainEvent

    @Serializable
    data class InstallSteamCmdNotConfigured(
        val serverId: String,
        val profileName: String,
    ) : DomainEvent

    @Serializable
    data class SettingsSaveFailed(
        val reason: String?,
    ) : DomainEvent

    @Serializable
    data class ServerOperationFailed(
        val operation: String,
        val serverId: String?,
        val reason: String?,
    ) : DomainEvent

    @Serializable
    data class ClusterOperationFailed(
        val operation: String,
        val clusterId: String?,
        val reason: String?,
    ) : DomainEvent
}
