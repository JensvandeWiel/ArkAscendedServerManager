package eu.wynq.arkascendedservermanager.ui.helpers

import eu.wynq.arkascendedservermanager.core.managers.PowerState
import eu.wynq.arkascendedservermanager.core.managers.UpdateStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class PowerStatePresentationTest {
    @Test
    fun `update button text follows install and update state`() {
        assertEquals(
            "Install",
            PowerStatePresentation.updateButtonText(
                isInstalled = false,
                gameUpdateStatus = UpdateStatus.Available,
                apiUpdateStatus = UpdateStatus.Available,
                overseerUpdateStatus = UpdateStatus.Available,
                apiIsInstalled = true,
                isAsaApiEnabled = true,
                installLabel = "Install",
                updateLabel = "Update",
                validateLabel = "Validate",
            ),
        )
        assertEquals(
            "Install",
            PowerStatePresentation.updateButtonText(
                isInstalled = true,
                gameUpdateStatus = UpdateStatus.UpToDate,
                apiUpdateStatus = UpdateStatus.UpToDate,
                overseerUpdateStatus = UpdateStatus.UpToDate,
                apiIsInstalled = false,
                isAsaApiEnabled = true,
                installLabel = "Install",
                updateLabel = "Update",
                validateLabel = "Validate",
            ),
        )
        assertEquals(
            "Update",
            PowerStatePresentation.updateButtonText(
                isInstalled = true,
                gameUpdateStatus = UpdateStatus.Available,
                apiUpdateStatus = UpdateStatus.UpToDate,
                overseerUpdateStatus = UpdateStatus.UpToDate,
                apiIsInstalled = null,
                isAsaApiEnabled = false,
                installLabel = "Install",
                updateLabel = "Update",
                validateLabel = "Validate",
            ),
        )
        assertEquals(
            "Validate",
            PowerStatePresentation.updateButtonText(
                isInstalled = true,
                gameUpdateStatus = UpdateStatus.UpToDate,
                apiUpdateStatus = UpdateStatus.UpToDate,
                overseerUpdateStatus = UpdateStatus.UpToDate,
                apiIsInstalled = null,
                isAsaApiEnabled = false,
                installLabel = "Install",
                updateLabel = "Update",
                validateLabel = "Validate",
            ),
        )
        listOf(
            Triple(UpdateStatus.Available, UpdateStatus.UpToDate, UpdateStatus.UpToDate),
            Triple(UpdateStatus.UpToDate, UpdateStatus.Available, UpdateStatus.UpToDate),
            Triple(UpdateStatus.UpToDate, UpdateStatus.UpToDate, UpdateStatus.Available),
        ).forEach { (game, api, overseer) ->
            assertEquals(
                "Update",
                PowerStatePresentation.updateButtonText(
                    isInstalled = true,
                    gameUpdateStatus = game,
                    apiUpdateStatus = api,
                    overseerUpdateStatus = overseer,
                    apiIsInstalled = true,
                    isAsaApiEnabled = true,
                    installLabel = "Install",
                    updateLabel = "Update",
                    validateLabel = "Validate",
                ),
            )
        }
        assertEquals(
            "Validate",
            PowerStatePresentation.updateButtonText(
                isInstalled = true,
                gameUpdateStatus = UpdateStatus.Unknown,
                apiUpdateStatus = UpdateStatus.Unknown,
                overseerUpdateStatus = UpdateStatus.Unknown,
                apiIsInstalled = true,
                isAsaApiEnabled = true,
                installLabel = "Install",
                updateLabel = "Update",
                validateLabel = "Validate",
            ),
        )
    }

    @Test
    fun `power state colors are stable`() {
        assertEquals(0xFF4CAF50L, PowerStatePresentation.powerStateColorArgb(PowerState.Running))
        assertEquals(0xFFFFEB3BL, PowerStatePresentation.powerStateColorArgb(PowerState.Starting))
        assertEquals(0xFFFFC107L, PowerStatePresentation.powerStateColorArgb(PowerState.Stopping))
        assertEquals(0xFF607D8BL, PowerStatePresentation.powerStateColorArgb(PowerState.Stopped))
        assertEquals(0xFFF44336L, PowerStatePresentation.powerStateColorArgb(PowerState.Crashed))
        assertEquals(0xFF888888L, PowerStatePresentation.powerStateColorArgb(PowerState.Unknown))
    }
}
