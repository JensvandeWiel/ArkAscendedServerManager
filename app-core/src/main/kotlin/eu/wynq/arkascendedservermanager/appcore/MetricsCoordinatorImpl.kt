@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.HostCapacity
import eu.wynq.arkascendedservermanager.appapi.MetricsCoordinator
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.managers.MetricsManager
import eu.wynq.arkascendedservermanager.core.managers.ProcessReading
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Where the samples come from. */
interface MetricsBackend {
    val capacity: HostCapacity

    /** A reading for each of [servers] that is running. */
    fun readProcesses(servers: Collection<Server>): Map<Uuid, ProcessReading>

    suspend fun countPlayers(server: Server): Int?
}

class RealMetricsBackend : MetricsBackend {
    override val capacity: HostCapacity by lazy {
        HostCapacity(MetricsManager.logicalProcessors, MetricsManager.totalMemoryBytes)
    }

    override fun readProcesses(servers: Collection<Server>) = MetricsManager.readProcesses(servers)

    override suspend fun countPlayers(server: Server) = MetricsManager.countPlayers(server)
}

/** An hour at one sample every ten seconds. */
private const val KEPT_SAMPLES = 360

class MetricsCoordinatorImpl(
    private val appScope: CoroutineScope,
    private val backend: MetricsBackend = RealMetricsBackend(),
    private val interval: Duration = 10.seconds,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : MetricsCoordinator {
    private val logger = KotlinLogging.logger {}
    private val servers = ConcurrentHashMap<Uuid, Server>()
    private val histories = ConcurrentHashMap<Uuid, MutableStateFlow<List<MetricsSample>>>()
    private var job: Job? = null

    override val capacity: HostCapacity get() = backend.capacity

    override fun history(server: Server): StateFlow<List<MetricsSample>> {
        servers[server.id] = server
        start()
        return histories.computeIfAbsent(server.id) { MutableStateFlow(emptyList()) }.asStateFlow()
    }

    override fun removeServer(serverId: Uuid) {
        servers.remove(serverId)
        histories.remove(serverId)
    }

    @Synchronized
    override fun shutdown() {
        job?.cancel()
        job = null
        servers.clear()
    }

    @Synchronized
    private fun start() {
        if (job?.isActive == true) return
        job =
            appScope.launch(ioDispatcher) {
                while (isActive) {
                    runCatching { sample() }.onFailure {
                        if (it is CancellationException) throw it
                        logger.warn(it) { "Could not sample the servers" }
                    }
                    delay(interval)
                }
            }
    }

    internal suspend fun sample() {
        val watched = servers.values.toList()
        val readings = backend.readProcesses(watched)
        coroutineScope {
            watched
                .map { server ->
                    async {
                        val reading = readings[server.id]
                        val players = reading?.let { backend.countPlayers(server) }
                        histories[server.id]?.let { history ->
                            history.value =
                                if (reading == null) {
                                    emptyList()
                                } else {
                                    val sample =
                                        MetricsSample(clock(), reading.cpuPercent, reading.memoryBytes, players)
                                    (history.value + sample).takeLast(KEPT_SAMPLES)
                                }
                        }
                    }
                }.awaitAll()
        }
    }
}
