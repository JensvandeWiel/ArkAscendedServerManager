@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconClient
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconConfig
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconException
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// A world save answers only when it is done.
private val READ_TIMEOUT = 30.seconds

// Sent again after a dropped session: doing these twice changes nothing.
private val REPEATABLE =
    listOf(
        RconCommands.LIST_PLAYERS,
        RconCommands.GET_CHAT,
        RconCommands.SAVE_WORLD,
        "KickPlayer",
        "BanPlayer",
        "UnbanPlayer",
    )

private class Session {
    val mutex = Mutex()

    @Volatile
    var client: ArkRconClient? = null

    @Volatile
    var config: ArkRconConfig? = null

    fun close() {
        client?.close()
        client = null
    }
}

class RconServiceImpl(
    private val configOf: (Server) -> ArkRconConfig = { server ->
        val administration = server.settings.administration
        ArkRconConfig(
            "127.0.0.1",
            administration.rconPort,
            administration.adminPassword,
            readTimeout = READ_TIMEOUT,
        )
    },
) : RconService {
    private val logger = KotlinLogging.logger {}
    private val sessions = ConcurrentHashMap<Uuid, Session>()

    override suspend fun execute(
        server: Server,
        command: String,
    ): Result<String> {
        val session = sessions.computeIfAbsent(server.id) { Session() }
        return session.mutex.withLock {
            val config = configOf(server)
            if (config != session.config) session.close()
            session.config = config
            val reused = session.client != null
            val first = attempt(session, config, command)
            val dropped = first.isFailure && reused
            if (dropped && command.substringBefore(' ') in REPEATABLE) attempt(session, config, command) else first
        }
    }

    private suspend fun attempt(
        session: Session,
        config: ArkRconConfig,
        command: String,
    ): Result<String> =
        try {
            val client =
                session.client ?: ArkRconClient(config).also {
                    session.client = it
                    it.connectAndAuthenticate()
                }
            Result.success(client.execute(command).output)
        } catch (e: ArkRconException) {
            failed(session, e)
        } catch (e: IOException) {
            failed(session, e)
        } catch (e: IllegalArgumentException) {
            // Refused before it was sent, so the session is still good.
            Result.failure(e)
        }

    private fun failed(
        session: Session,
        cause: Exception,
    ): Result<String> {
        session.close()
        logger.debug { "RCON command failed: ${cause.message}" }
        return Result.failure(cause)
    }

    override fun disconnect(serverId: Uuid) {
        sessions.remove(serverId)?.close()
    }

    override fun shutdown() {
        sessions.values.forEach { it.close() }
        sessions.clear()
    }
}
