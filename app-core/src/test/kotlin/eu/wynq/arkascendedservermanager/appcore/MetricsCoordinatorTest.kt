@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.HostCapacity
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.managers.ProcessReading
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class MetricsCoordinatorTest {
    private val server =
        Server(
            id = Uuid.random(),
            profileName = "Metrics",
            installationLocation = "C:\\Ark\\Metrics",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private class FakeBackend : MetricsBackend {
        var running = true

        override val capacity = HostCapacity(8, 1024)

        override fun readProcesses(servers: Collection<Server>) =
            if (running) servers.associate { it.id to ProcessReading(12.5, 512) } else emptyMap()

        override suspend fun countPlayers(server: Server) = 3
    }

    @Test
    fun `a running server collects samples and a stopped one has none`() =
        runBlocking {
            val scope = CoroutineScope(Job().apply { cancel() })
            val backend = FakeBackend()
            val coordinator = MetricsCoordinatorImpl(scope, backend, clock = { 1000 })
            val history = coordinator.history(server)

            coordinator.sample()
            coordinator.sample()

            assertEquals(List(2) { MetricsSample(1000, 12.5, 512, 3) }, history.value)

            backend.running = false
            coordinator.sample()

            assertEquals(emptyList(), history.value)
        }
}
