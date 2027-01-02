@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import com.rotaros.rui.terminal.LogBuffer
import eu.wynq.arkascendedservermanager.appapi.LogTailPort
import eu.wynq.arkascendedservermanager.appapi.model.Server
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.uuid.ExperimentalUuidApi

/** The log of a server's ASA API, followed while the page is open. */
class ServerLogs(
    private val appScope: CoroutineScope,
    private val logTailPort: LogTailPort,
) {
    private val logger = KotlinLogging.logger {}

    /** The server log as it comes in; the buffer drops its own oldest lines. */
    val log = LogBuffer()

    private var logJob: Job? = null

    fun watch(server: Server) {
        logJob?.cancel()
        logJob =
            appScope.launch {
                runCatching {
                    // The watcher sends the file from its start.
                    log.clear()
                    logger.info { "Starting log watcher for ${server.profileName} (${server.id})" }
                    logTailPort.tailServerLog(server).collect { log.append(it) }
                }.onFailure {
                    if (it is CancellationException) throw it
                    logger.error(it) { "Log watcher failed for ${server.profileName} (${server.id}): ${it.message}" }
                }
            }
    }

    fun clear() = log.clear()

    fun stop() {
        logJob?.cancel()
        logJob = null
    }
}
