package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconClient
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconConfig
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconException
import eu.wynq.arkascendedservermanager.core.support.Constants
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import oshi.ffm.SystemInfo
import oshi.software.os.OSProcess
import java.io.IOException
import java.nio.file.Path
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** What a server's process uses right now. */
data class ProcessReading(
    val cpuPercent: Double,
    val memoryBytes: Long,
)

/** Reads what running servers use: their processes through oshi, their players over RCON. */
@OptIn(ExperimentalUuidApi::class)
object MetricsManager {
    private val logger = KotlinLogging.logger {}
    private val systemInfo by lazy { SystemInfo() }

    private const val PERCENT = 100.0

    // CPU load is what a process used since it was last looked at.
    private var previous: Map<Int, OSProcess> = emptyMap()

    val logicalProcessors: Int get() = systemInfo.hardware.processor.logicalProcessorCount

    val totalMemoryBytes: Long get() = systemInfo.hardware.memory.total

    /** What each of [servers] that is running uses now, with CPU as a share of the whole machine. */
    @Synchronized
    fun readProcesses(servers: Collection<Server>): Map<Uuid, ProcessReading> {
        val processes = systemInfo.operatingSystem.processes
        val running = servers.mapNotNull { server -> serverProcess(processes, server)?.let { server.id to it } }
        val readings =
            running.associate { (id, process) ->
                val load = process.getProcessCpuLoadBetweenTicks(previous[process.processID])
                val percent = (load * PERCENT / logicalProcessors).coerceIn(0.0, PERCENT)
                id to ProcessReading(percent, process.residentMemory)
            }
        previous = running.associate { (_, process) -> process.processID to process }
        return readings
    }

    /** The game's own process, which an ASA API server also has under its loader. */
    private fun serverProcess(
        processes: List<OSProcess>,
        server: Server,
    ): OSProcess? {
        val executable =
            Path
                .of(server.installationLocation, Constants.SERVER_BINARY_PATH, Constants.SERVER_EXECUTABLE_NAME)
                .toString()
        return processes.find { it.path.equals(executable, ignoreCase = true) }
    }

    suspend fun countPlayers(server: Server): Int? {
        val administration = server.settings.administration
        if (!administration.rconEnabled) return null
        return withContext(Dispatchers.IO) {
            try {
                val config = ArkRconConfig("127.0.0.1", administration.rconPort, administration.adminPassword)
                ArkRconClient(config).use {
                    it.connectAndAuthenticate()
                    parsePlayerCount(it.execute("ListPlayers").output)
                }
            } catch (e: ArkRconException) {
                unanswered(server, e)
            } catch (e: IOException) {
                unanswered(server, e)
            }
        }
    }

    // A server that is still starting does not answer yet.
    private fun unanswered(
        server: Server,
        cause: Exception,
    ): Int? {
        logger.debug(cause) { "Could not list the players of ${server.profileName} (${server.id})" }
        return null
    }

    /** `ListPlayers` answers a numbered line for each player, or a sentence that there are none. */
    fun parsePlayerCount(output: String): Int? {
        val players = output.lineSequence().count { PLAYER_LINE.containsMatchIn(it) }
        return when {
            players > 0 -> players
            output.contains("No Players Connected", ignoreCase = true) -> 0
            else -> null
        }
    }

    private val PLAYER_LINE = Regex("""^\s*\d+\.\s""")
}
