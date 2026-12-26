package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class PowerManagerTest {
    private fun server(asaApi: Boolean = false) =
        Server(
            id = Uuid.parse("123e4567-e89b-12d3-a456-426614174000"),
            profileName = "Power Test Server",
            installationLocation = "C:\\Ark",
            asaApi = asaApi,
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    @Test
    fun `kill command terminates the whole process tree`() {
        assertEquals(listOf("taskkill", "/PID", "42", "/T", "/F"), PowerManager.buildKillCommand(42))
    }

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
        assertTrue(
            PowerManager.canStartServer(running, PowerState.Crashed, InstallDone(), true, null, null, null, "0.8.1"),
        )
        assertFalse(PowerManager.canStartServer(running, PowerState.Running, Idle(), true, null, null, null, "0.8.1"))
        assertFalse(PowerManager.canStartServer(running, PowerState.Starting, Idle(), true, null, null, null, "0.8.1"))
        assertFalse(
            PowerManager.canStartServer(running, PowerState.Stopped, Preparing(), true, null, null, null, "0.8.1"),
        )
        assertFalse(PowerManager.canStartServer(running, PowerState.Stopped, Idle(), false, null, null, null, "0.8.1"))
        assertFalse(PowerManager.canStartServer(running, PowerState.Stopped, Idle(), null, null, null, null, "0.8.1"))
    }

    @Test
    fun `asa api server requires matching api and overseer versions`() {
        val asa = server(asaApi = true)
        assertTrue(
            PowerManager.canStartServer(
                asa,
                PowerState.Stopped,
                Idle(),
                true,
                apiIsInstalled = true,
                isOverseerInstalled = true,
                overseerVersion = "0.8.1-rc2",
                currentAppVersion = "0.8.1",
            ),
        )
        assertFalse(
            PowerManager.canStartServer(
                asa,
                PowerState.Stopped,
                Idle(),
                true,
                apiIsInstalled = false,
                isOverseerInstalled = true,
                overseerVersion = "0.8.1",
                currentAppVersion = "0.8.1",
            ),
        )
        assertFalse(
            PowerManager.canStartServer(
                asa,
                PowerState.Stopped,
                Idle(),
                true,
                apiIsInstalled = true,
                isOverseerInstalled = false,
                overseerVersion = "0.8.1",
                currentAppVersion = "0.8.1",
            ),
        )
        assertFalse(
            PowerManager.canStartServer(
                asa,
                PowerState.Stopped,
                Idle(),
                true,
                apiIsInstalled = true,
                isOverseerInstalled = true,
                overseerVersion = "0.8.0",
                currentAppVersion = "0.8.1",
            ),
        )
        assertFalse(
            PowerManager.canStartServer(
                asa,
                PowerState.Stopped,
                Idle(),
                true,
                apiIsInstalled = true,
                isOverseerInstalled = true,
                overseerVersion = null,
                currentAppVersion = "0.8.1",
            ),
        )
        assertFalse(
            PowerManager.canStartServer(
                asa,
                PowerState.Stopped,
                Idle(),
                true,
                apiIsInstalled = true,
                isOverseerInstalled = true,
                overseerVersion = "not-a-version",
                currentAppVersion = "0.8.1",
            ),
        )
        assertFalse(
            PowerManager.canStartServer(
                asa,
                PowerState.Stopped,
                Idle(),
                true,
                apiIsInstalled = true,
                isOverseerInstalled = true,
                overseerVersion = "0.8.1",
                currentAppVersion = "not-a-version",
            ),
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
}
