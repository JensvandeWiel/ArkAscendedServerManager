package eu.wynq.arkascendedservermanager.ui.helpers

import eu.wynq.arkascendedservermanager.core.managers.PowerState
import eu.wynq.arkascendedservermanager.core.managers.UpdateStatus

object PowerStatePresentation {
    fun powerStateColorArgb(powerState: PowerState): Long =
        when (powerState) {
            PowerState.Running -> 0xFF4CAF50
            PowerState.Starting -> 0xFFFFEB3B
            PowerState.Stopping -> 0xFFFFC107
            PowerState.Stopped -> 0xFF607D8B
            PowerState.Crashed -> 0xFFF44336
            PowerState.Unknown -> 0xFF888888
        }

    fun updateButtonText(
        isInstalled: Boolean?,
        gameUpdateStatus: UpdateStatus?,
        apiUpdateStatus: UpdateStatus?,
        overseerUpdateStatus: UpdateStatus?,
        apiIsInstalled: Boolean?,
        isAsaApiEnabled: Boolean,
        installLabel: String,
        updateLabel: String,
        validateLabel: String,
    ): String =
        when {
            isInstalled != true -> installLabel
            !isAsaApiEnabled ->
                when (gameUpdateStatus) {
                    UpdateStatus.Available -> updateLabel
                    else -> validateLabel
                }
            apiIsInstalled != true -> installLabel
            gameUpdateStatus == UpdateStatus.Available ||
                apiUpdateStatus == UpdateStatus.Available ||
                overseerUpdateStatus == UpdateStatus.Available -> updateLabel
            else -> validateLabel
        }
}
