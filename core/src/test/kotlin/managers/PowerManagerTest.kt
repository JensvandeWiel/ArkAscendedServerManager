package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.ini.Game
import eu.wynq.arkascendedservermanager.core.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.core.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class PowerManagerTest {

    private fun server(asaApi: Boolean = false) = Server(
        id = Uuid.parse("123e4567-e89b-12d3-a456-426614174000"),
        profileName = "Power Test Server",
        installationLocation = "C:\\Ark",
        asaApi = asaApi,
        settings = Settings(),
        gameUserSettings = GameUserSettings(),
        game = Game(),
    )

    @Test
    fun `install status reports whether an install is in progress`() {
        assertFalse(Idle().isInstalling())
        assertFalse(InstallDone().isInstalling())
        assertFalse(InstallError("boom").isInstalling())
        assertTrue(Preparing().isInstalling())
        assertTrue(InstallingAPI().isInstalling())
    }

    @Test
    fun `standard server can start only when stopped or crashed and installed`() {
        val running = server()
        assertTrue(PowerManager.canStartServer(running, PowerState.Stopped, Idle(), true, null, null, null, "0.8.1"))
        assertTrue(PowerManager.canStartServer(running, PowerState.Crashed, InstallDone(), true, null, null, null, "0.8.1"))
        assertFalse(PowerManager.canStartServer(running, PowerState.Running, Idle(), true, null, null, null, "0.8.1"))
        assertFalse(PowerManager.canStartServer(running, PowerState.Starting, Idle(), true, null, null, null, "0.8.1"))
        assertFalse(PowerManager.canStartServer(running, PowerState.Stopped, Preparing(), true, null, null, null, "0.8.1"))
        assertFalse(PowerManager.canStartServer(running, PowerState.Stopped, Idle(), false, null, null, null, "0.8.1"))
        assertFalse(PowerManager.canStartServer(running, PowerState.Stopped, Idle(), null, null, null, null, "0.8.1"))
    }

    @Test
    fun `asa api server requires matching api and overseer versions`() {
        val asa = server(asaApi = true)
        assertTrue(
            PowerManager.canStartServer(
                asa, PowerState.Stopped, Idle(), true,
                apiIsInstalled = true, isOverseerInstalled = true,
                overseerVersion = "0.8.1-rc2", currentAppVersion = "0.8.1",
            )
        )
        assertFalse(
            PowerManager.canStartServer(
                asa, PowerState.Stopped, Idle(), true,
                apiIsInstalled = false, isOverseerInstalled = true,
                overseerVersion = "0.8.1", currentAppVersion = "0.8.1",
            )
        )
        assertFalse(
            PowerManager.canStartServer(
                asa, PowerState.Stopped, Idle(), true,
                apiIsInstalled = true, isOverseerInstalled = false,
                overseerVersion = "0.8.1", currentAppVersion = "0.8.1",
            )
        )
        assertFalse(
            PowerManager.canStartServer(
                asa, PowerState.Stopped, Idle(), true,
                apiIsInstalled = true, isOverseerInstalled = true,
                overseerVersion = "0.8.0", currentAppVersion = "0.8.1",
            )
        )
        assertFalse(
            PowerManager.canStartServer(
                asa, PowerState.Stopped, Idle(), true,
                apiIsInstalled = true, isOverseerInstalled = true,
                overseerVersion = null, currentAppVersion = "0.8.1",
            )
        )
        assertFalse(
            PowerManager.canStartServer(
                asa, PowerState.Stopped, Idle(), true,
                apiIsInstalled = true, isOverseerInstalled = true,
                overseerVersion = "not-a-version", currentAppVersion = "0.8.1",
            )
        )
        assertFalse(
            PowerManager.canStartServer(
                asa, PowerState.Stopped, Idle(), true,
                apiIsInstalled = true, isOverseerInstalled = true,
                overseerVersion = "0.8.1", currentAppVersion = "not-a-version",
            )
        )
    }

    @Test
    fun `stop kill and update availability follow power state`() {
        assertTrue(PowerManager.canStopServer(PowerState.Running, Idle()))
        assertFalse(PowerManager.canStopServer(PowerState.Starting, Idle()))
        assertFalse(PowerManager.canStopServer(PowerState.Running, Preparing()))

        listOf(PowerState.Running, PowerState.Starting, PowerState.Stopping).forEach { state ->
            assertTrue(PowerManager.canKillServer(state, Idle()))
        }
        listOf(PowerState.Stopped, PowerState.Crashed, PowerState.Unknown).forEach { state ->
            assertFalse(PowerManager.canKillServer(state, Idle()))
        }
        assertFalse(PowerManager.canKillServer(PowerState.Running, InstallingAPI()))

        listOf(PowerState.Stopped, PowerState.Crashed).forEach { state ->
            assertTrue(PowerManager.canUpdateOrInstallServer(state, Idle()))
        }
        listOf(PowerState.Running, PowerState.Starting, PowerState.Stopping, PowerState.Unknown).forEach { state ->
            assertFalse(PowerManager.canUpdateOrInstallServer(state, Idle()))
        }
        assertFalse(PowerManager.canUpdateOrInstallServer(PowerState.Stopped, Preparing()))
    }

    @Test
    fun `update button text follows install and update state`() {
        assertEquals(
            "Install",
            PowerManager.getUpdateButtonText(
                isInstalled = false, gameUpdateStatus = UpdateStatus.Available,
                apiUpdateStatus = UpdateStatus.Available, overseerUpdateStatus = UpdateStatus.Available,
                apiIsInstalled = true, isAsaApiEnabled = true,
                installLabel = "Install", updateLabel = "Update", validateLabel = "Validate",
            ),
        )
        assertEquals(
            "Install",
            PowerManager.getUpdateButtonText(
                isInstalled = true, gameUpdateStatus = UpdateStatus.UpToDate,
                apiUpdateStatus = UpdateStatus.UpToDate, overseerUpdateStatus = UpdateStatus.UpToDate,
                apiIsInstalled = false, isAsaApiEnabled = true,
                installLabel = "Install", updateLabel = "Update", validateLabel = "Validate",
            ),
        )
        assertEquals(
            "Update",
            PowerManager.getUpdateButtonText(
                isInstalled = true, gameUpdateStatus = UpdateStatus.Available,
                apiUpdateStatus = UpdateStatus.UpToDate, overseerUpdateStatus = UpdateStatus.UpToDate,
                apiIsInstalled = null, isAsaApiEnabled = false,
                installLabel = "Install", updateLabel = "Update", validateLabel = "Validate",
            ),
        )
        assertEquals(
            "Validate",
            PowerManager.getUpdateButtonText(
                isInstalled = true, gameUpdateStatus = UpdateStatus.UpToDate,
                apiUpdateStatus = UpdateStatus.UpToDate, overseerUpdateStatus = UpdateStatus.UpToDate,
                apiIsInstalled = null, isAsaApiEnabled = false,
                installLabel = "Install", updateLabel = "Update", validateLabel = "Validate",
            ),
        )
        listOf(
            Triple(UpdateStatus.Available, UpdateStatus.UpToDate, UpdateStatus.UpToDate),
            Triple(UpdateStatus.UpToDate, UpdateStatus.Available, UpdateStatus.UpToDate),
            Triple(UpdateStatus.UpToDate, UpdateStatus.UpToDate, UpdateStatus.Available),
        ).forEach { (game, api, overseer) ->
            assertEquals(
                "Update",
                PowerManager.getUpdateButtonText(
                    isInstalled = true, gameUpdateStatus = game,
                    apiUpdateStatus = api, overseerUpdateStatus = overseer,
                    apiIsInstalled = true, isAsaApiEnabled = true,
                    installLabel = "Install", updateLabel = "Update", validateLabel = "Validate",
                ),
            )
        }
        assertEquals(
            "Validate",
            PowerManager.getUpdateButtonText(
                isInstalled = true, gameUpdateStatus = UpdateStatus.Unknown,
                apiUpdateStatus = UpdateStatus.Unknown, overseerUpdateStatus = UpdateStatus.Unknown,
                apiIsInstalled = true, isAsaApiEnabled = true,
                installLabel = "Install", updateLabel = "Update", validateLabel = "Validate",
            ),
        )
    }

    @Test
    fun `power state colors are stable`() {
        assertEquals(0xFF4CAF50L, PowerManager.getPowerStateColor(PowerState.Running))
        assertEquals(0xFFFFEB3BL, PowerManager.getPowerStateColor(PowerState.Starting))
        assertEquals(0xFFFFC107L, PowerManager.getPowerStateColor(PowerState.Stopping))
        assertEquals(0xFF607D8BL, PowerManager.getPowerStateColor(PowerState.Stopped))
        assertEquals(0xFFF44336L, PowerManager.getPowerStateColor(PowerState.Crashed))
        assertEquals(0xFF888888L, PowerManager.getPowerStateColor(PowerState.Unknown))
    }
}
