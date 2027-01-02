@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.rcon.ArkRconConfig
import eu.wynq.arkascendedservermanager.core.rcon.protocol.SourceRconPacket
import eu.wynq.arkascendedservermanager.core.rcon.protocol.SourceRconPacketType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class RconServiceTest {
    private val server =
        Server(
            id = Uuid.random(),
            profileName = "Rcon",
            installationLocation = "C:\\Ark\\Rcon",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private fun service(fake: FakeServer) =
        RconServiceImpl { ArkRconConfig("127.0.0.1", fake.port, "secret", readTimeout = 2.seconds) }

    @Test
    fun `commands share one session`() =
        runBlocking {
            FakeServer().use { fake ->
                val rcon = service(fake)

                repeat(3) { assertEquals("ok", rcon.execute(server, "ListPlayers").getOrThrow()) }

                assertEquals(1, fake.connections.size)
                rcon.shutdown()
            }
        }

    @Test
    fun `a dropped session is opened again, and a gift is not sent twice`() =
        runBlocking {
            FakeServer().use { fake ->
                val rcon = service(fake)
                assertTrue(rcon.execute(server, "ListPlayers").isSuccess)

                fake.drop()
                assertEquals("ok", rcon.execute(server, "ListPlayers").getOrThrow())
                assertEquals(2, fake.connections.size)

                fake.drop()
                assertTrue(rcon.execute(server, "GiveExpToPlayer 1 5 0 0").isFailure)
                assertEquals(2, fake.connections.size)
                rcon.shutdown()
            }
        }

    @Test
    fun `chat is recorded and survives a restart of the manager`() =
        runBlocking {
            val directory = Files.createTempDirectory("aasm-chat")
            FakeServer("Helena: hi\n").use { fake ->
                val rcon = service(fake)
                val scope = CoroutineScope(Job())
                val chat = ChatLogImpl(scope, rcon, { listOf(server) }, directory, interval = 10.milliseconds)
                withTimeout(5.seconds) { chat.messages(server.id).first { it.isNotEmpty() } }
                chat.shutdown()
                delay(100.milliseconds)
                rcon.shutdown()

                val reopened = ChatLogImpl(scope, rcon, { emptyList() }, directory)

                assertEquals(
                    "Helena: hi",
                    reopened
                        .messages(server.id)
                        .value
                        .first()
                        .text,
                )
                reopened.clear(server.id)
                assertEquals(emptyList(), reopened.messages(server.id).value)
                reopened.shutdown()
            }
            directory.toFile().deleteRecursively()
            Unit
        }

    private class FakeServer(
        private val answer: String = "ok",
    ) : AutoCloseable {
        private val socket = ServerSocket(0)
        val port = socket.localPort
        val connections = CopyOnWriteArrayList<Socket>()

        init {
            thread(isDaemon = true) {
                while (true) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    connections += client
                    thread(isDaemon = true) {
                        try {
                            serve(client)
                        } catch (expected: IOException) {
                            client.close()
                        }
                    }
                }
            }
        }

        private fun serve(client: Socket) {
            while (true) {
                val packet = SourceRconPacket.readFrom(client.getInputStream()) ?: return
                val auth = packet.type == SourceRconPacketType.SERVERDATA_AUTH
                val type =
                    if (auth) {
                        SourceRconPacketType.SERVERDATA_AUTH_RESPONSE
                    } else {
                        SourceRconPacketType.SERVERDATA_RESPONSE_VALUE
                    }
                val body = if (auth) "" else answer
                client.getOutputStream().write(SourceRconPacket(packet.id, type, body.toByteArray()).encode())
                client.getOutputStream().flush()
            }
        }

        fun drop() = connections.forEach { it.close() }

        override fun close() {
            drop()
            socket.close()
        }
    }
}
