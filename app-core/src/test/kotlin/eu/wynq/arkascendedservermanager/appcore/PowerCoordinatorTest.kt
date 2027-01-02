@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.PowerOperation
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class PowerCoordinatorTest {
    private fun server(restartAfterCrash: Boolean = false) =
        Server(
            id = Uuid.random(),
            profileName = "PowerTest",
            installationLocation = "C:\\Ark\\PowerTest",
            settings = Settings(administration = Administration(restartAfterCrash = restartAfterCrash)),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private class FakePowerBackend : PowerBackend {
        val polled = MutableSharedFlow<PowerState>(extraBufferCapacity = 16)
        var currentState: PowerState = PowerState.Stopped
        var startResult: Result<Unit> = Result.success(Unit)
        var stopResult: Result<Unit> = Result.success(Unit)
        var killResult: Result<Unit> = Result.success(Unit)
        val starts = AtomicInteger(0)
        val pollsCancelled = AtomicInteger(0)

        override fun pollPowerState(
            server: Server,
            oldStateProvider: () -> PowerState,
        ): Flow<PowerState> =
            kotlinx.coroutines.flow.flow {
                try {
                    polled.collect { emit(it) }
                } finally {
                    pollsCancelled.incrementAndGet()
                }
            }

        override suspend fun getPowerState(
            server: Server,
            oldState: PowerState,
        ): PowerState = currentState

        override suspend fun startServer(server: Server): Result<Unit> {
            starts.incrementAndGet()
            return startResult
        }

        override suspend fun stopServer(server: Server): Result<Unit> = stopResult

        override suspend fun killServer(server: Server): Result<Unit> = killResult

        override suspend fun sendWebhook(
            server: Server,
            oldState: PowerState,
            newState: PowerState,
        ): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun `concurrent getPowerState calls stay thread-safe and share a single flow`() =
        runBlocking {
            val scope = kotlinx.coroutines.CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val backend = FakePowerBackend()
                val coordinator = PowerCoordinatorImpl(scope, backend, ioDispatcher = Dispatchers.Default)
                val srv = server()

                val flows = (1..20).map { async(Dispatchers.Default) { coordinator.getPowerState(srv) } }.awaitAll()
                withTimeout(2_000L) {
                    while (backend.polled.subscriptionCount.value < 1) delay(5L)
                }
                backend.polled.emit(PowerState.Running)
                withTimeout(2_000L) {
                    while (flows.first().value != PowerState.Running) delay(10L)
                }
                assertTrue(flows.all { it.value == PowerState.Running })

                coordinator.removeServer(srv.id)
                withTimeout(2_000L) {
                    while (backend.pollsCancelled.get() < 1) delay(10L)
                }
                coordinator.shutdown()
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun `a started server remembers the configuration it started with`() =
        runBlocking {
            val scope = kotlinx.coroutines.CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val coordinator = PowerCoordinatorImpl(scope, FakePowerBackend(), ioDispatcher = Dispatchers.Default)
                val srv = server()
                val applied = coordinator.appliedConfig(srv)

                coordinator.startServer(srv)
                withTimeout(2_000L) {
                    while (applied.value != srv) delay(10L)
                }
                coordinator.shutdown()
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun `failed start emits domain event and reconciles state from backend`() =
        runBlocking {
            val scope = kotlinx.coroutines.CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val backend =
                    FakePowerBackend().apply {
                        currentState = PowerState.Stopped
                        startResult = Result.failure(IllegalStateException("missing exe"))
                    }
                val bus = DomainEventBus()
                val coordinator = PowerCoordinatorImpl(scope, backend, bus, ioDispatcher = Dispatchers.Default)
                val srv = server()
                val captured = CompletableDeferred<DomainEvent>()
                val collector = launch { bus.events.collect { if (!captured.isCompleted) captured.complete(it) } }
                kotlinx.coroutines.yield()

                coordinator.startServer(srv)
                val event = withTimeout(2_000L) { captured.await() }
                assertEquals(
                    DomainEvent.PowerOperationFailed(
                        srv.id.toString(),
                        srv.profileName,
                        PowerOperation.START,
                        "missing exe",
                    ),
                    event,
                )
                assertEquals(PowerState.Stopped, coordinator.getPowerState(srv).value)

                collector.cancel()
                coordinator.shutdown()
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun `stopping state is preserved over polled starting state and crash triggers restart`() =
        runBlocking {
            val scope = kotlinx.coroutines.CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val backend = FakePowerBackend()
                val coordinator =
                    PowerCoordinatorImpl(
                        scope,
                        backend,
                        ioDispatcher = Dispatchers.Default,
                        crashRestartDelayMs = 20L,
                    )
                val srv = server(restartAfterCrash = true)
                val state = coordinator.getPowerState(srv)

                coordinator.stopServer(srv)
                withTimeout(2_000L) {
                    while (state.value != PowerState.Stopping) delay(10L)
                }

                backend.polled.emit(PowerState.Starting)
                delay(50L)
                assertEquals(PowerState.Stopping, state.value)

                backend.polled.emit(PowerState.Crashed)
                withTimeout(2_000L) {
                    while (backend.starts.get() < 1) delay(10L)
                }
                assertEquals(1, backend.starts.get())
                coordinator.shutdown()
            } finally {
                scope.cancel()
            }
        }
}
