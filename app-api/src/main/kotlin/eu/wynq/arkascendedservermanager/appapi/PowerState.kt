package eu.wynq.arkascendedservermanager.appapi

import kotlinx.serialization.Serializable

@Serializable
enum class PowerState {
    Running,
    Starting,
    Stopped,
    Unknown,
    Stopping,
    Crashed,
}

@Serializable
enum class UpdateStatus {
    Unknown,
    Available,
    UpToDate,
}
