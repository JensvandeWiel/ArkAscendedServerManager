@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatLog
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatMessage
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.rcon.replyLines
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val KEPT_MESSAGES = 2_000

class ChatLogImpl(
    appScope: CoroutineScope,
    private val rcon: RconService,
    private val running: () -> List<Server>,
    private val directory: Path,
    private val interval: Duration = 3.seconds,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : ChatLog {
    private val logger = KotlinLogging.logger {}
    private val logs = ConcurrentHashMap<Uuid, MutableStateFlow<List<ChatMessage>>>()
    private val polling = ConcurrentHashMap.newKeySet<Uuid>()

    // One job for each server, so that one that does not answer does not hold up the others.
    private val job =
        appScope.launch(dispatcher) {
            while (isActive) {
                running().filter { polling.add(it.id) }.forEach { server ->
                    launch {
                        try {
                            poll(server)
                        } finally {
                            polling.remove(server.id)
                        }
                    }
                }
                delay(interval)
            }
        }

    private suspend fun poll(server: Server) {
        val reply = rcon.execute(server, RconCommands.GET_CHAT).getOrNull() ?: return
        val messages = replyLines(reply).map { ChatMessage(clock(), it) }
        if (messages.isEmpty()) return
        val log = log(server.id)
        synchronized(log) {
            log.value = (log.value + messages).takeLast(KEPT_MESSAGES)
            write(server.id, messages)
        }
    }

    override fun messages(serverId: Uuid): StateFlow<List<ChatMessage>> = log(serverId).asStateFlow()

    override fun clear(serverId: Uuid) {
        val log = log(serverId)
        synchronized(log) {
            log.value = emptyList()
            try {
                Files.deleteIfExists(file(serverId))
            } catch (e: IOException) {
                logger.warn(e) { "Could not delete the chat log of $serverId" }
            }
        }
    }

    override fun shutdown() = job.cancel()

    private fun log(serverId: Uuid) = logs.computeIfAbsent(serverId) { MutableStateFlow(read(it)) }

    private fun file(serverId: Uuid) = directory.resolve("$serverId.log")

    private fun read(serverId: Uuid): List<ChatMessage> =
        try {
            val file = file(serverId)
            if (Files.exists(file)) {
                Files.readAllLines(file).takeLast(KEPT_MESSAGES).mapNotNull { line ->
                    val time = line.substringBefore('\t').toLongOrNull()
                    time?.let { ChatMessage(it, line.substringAfter('\t')) }
                }
            } else {
                emptyList()
            }
        } catch (e: IOException) {
            logger.warn(e) { "Could not read the chat log of $serverId" }
            emptyList()
        }

    private fun write(
        serverId: Uuid,
        messages: List<ChatMessage>,
    ) {
        try {
            Files.createDirectories(directory)
            Files.write(
                file(serverId),
                messages.map { "${it.timeMillis}\t${it.text}" },
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND,
            )
        } catch (e: IOException) {
            logger.warn(e) { "Could not write the chat log of $serverId" }
        }
    }
}
