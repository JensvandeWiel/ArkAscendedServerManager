@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.SettingsDto
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class InstallCoordinatorTest {
    private fun server() =
        Server(
            id = Uuid.random(),
            profileName = "InstallTest",
            installationLocation = "C:\\Ark\\InstallTest",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private class FakeSettingsService(
        initial: SettingsDto?,
    ) : SettingsApi {
        override val settings: MutableStateFlow<SettingsDto?> = MutableStateFlow(initial)
        override val error: StateFlow<String?> = MutableStateFlow(null)

        override fun loadSettings() = Unit

        override fun updateSettings(settings: SettingsDto): Result<Unit> =
            Result.success(Unit).also {
                this.settings.value = settings
            }
    }

    private class FakeInstallBackend(
        var valid: Boolean = true,
        val emissions: List<InstallProgressSnapshot> = listOf(InstallProgressSnapshot.Done),
    ) : InstallBackend {
        val runs = AtomicInteger(0)

        override fun hasValidSteamCmd(steamCmdPath: String): Boolean = valid

        override fun install(
            server: Server,
            steamCmdPath: String,
            currentAppVersion: String,
        ): Flow<InstallProgressSnapshot> =
            flow {
                runs.incrementAndGet()
                for (item in emissions) {
                    delay(15L)
                    emit(item)
                }
            }
    }

    @Test
    fun `missing steamcmd emits Failed state and event without blocking`() =
        runBlocking {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val settings = FakeSettingsService(SettingsDto("C:\\aasm", ""))
                val backend = FakeInstallBackend(valid = false)
                val bus = DomainEventBus()
                val coordinator = InstallCoordinatorImpl(settings, scope, { "1.0.0" }, backend, bus)
                val srv = server()
                val captured = CompletableDeferred<DomainEvent>()
                val collector = launch { bus.events.collect { if (!captured.isCompleted) captured.complete(it) } }
                kotlinx.coroutines.yield()

                val progress = coordinator.getProgress(srv.id)
                coordinator.startInstall(srv)

                assertTrue(progress.value is InstallProgressSnapshot.Failed)
                assertEquals(
                    DomainEvent.InstallSteamCmdNotConfigured(srv.id.toString(), srv.profileName),
                    withTimeout(2_000L) { captured.await() },
                )
                assertEquals(0, backend.runs.get())
                collector.cancel()
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun `terminal install failure is preserved and not clobbered with Idle`() =
        runBlocking {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val settings = FakeSettingsService(SettingsDto("C:\\aasm", "C:\\steamcmd"))
                val backend =
                    FakeInstallBackend(
                        valid = true,
                        emissions = listOf(InstallProgressSnapshot.Failed("checksum mismatch")),
                    )
                val bus = DomainEventBus()
                val coordinator = InstallCoordinatorImpl(settings, scope, { "1.0.0" }, backend, bus)
                val srv = server()
                val captured = CompletableDeferred<DomainEvent>()
                val collector = launch { bus.events.collect { if (!captured.isCompleted) captured.complete(it) } }
                kotlinx.coroutines.yield()

                val progress = coordinator.getProgress(srv.id)
                coordinator.startInstall(srv)

                val event = withTimeout(2_000L) { captured.await() }
                assertEquals(
                    DomainEvent.InstallFailed(srv.id.toString(), srv.profileName, "checksum mismatch"),
                    event,
                )
                assertEquals(InstallProgressSnapshot.Failed("checksum mismatch"), progress.value)
                collector.cancel()
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun `invalid steamcmd does not clobber an active install and cancellation resets to Idle`() =
        runBlocking {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val settings = FakeSettingsService(SettingsDto("C:\\aasm", "C:\\steamcmd"))
                val backend = FakeInstallBackend(emissions = List(1_000) { InstallProgressSnapshot.InstallingApi })
                val coordinator = InstallCoordinatorImpl(settings, scope, { "1.0.0" }, backend, DomainEventBus())
                val srv = server()
                val progress = coordinator.getProgress(srv.id)
                coordinator.startInstall(srv)
                withTimeout(2_000L) { progress.first { it == InstallProgressSnapshot.InstallingApi } }

                backend.valid = false
                coordinator.startInstall(srv)
                assertEquals(InstallProgressSnapshot.InstallingApi, progress.value)

                scope.cancel()
                withTimeout(2_000L) { progress.first { it == InstallProgressSnapshot.Idle } }
                Unit
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun `duplicate startInstall while running is ignored and completion emits Done`() =
        runBlocking {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val settings = FakeSettingsService(SettingsDto("C:\\aasm", "C:\\steamcmd"))
                val backend =
                    FakeInstallBackend(
                        valid = true,
                        emissions = listOf(InstallProgressSnapshot.InstallingApi, InstallProgressSnapshot.Done),
                    )
                val bus = DomainEventBus()
                val coordinator = InstallCoordinatorImpl(settings, scope, { "1.0.0" }, backend, bus)
                val srv = server()
                val captured = CompletableDeferred<DomainEvent>()
                val collector = launch { bus.events.collect { if (!captured.isCompleted) captured.complete(it) } }
                kotlinx.coroutines.yield()

                val progress = coordinator.getProgress(srv.id)
                coordinator.startInstall(srv)
                coordinator.startInstall(srv)

                withTimeout(2_000L) { captured.await() }
                assertEquals(InstallProgressSnapshot.Done, progress.value)
                assertEquals(1, backend.runs.get())
                collector.cancel()
            } finally {
                scope.cancel()
            }
        }
}
