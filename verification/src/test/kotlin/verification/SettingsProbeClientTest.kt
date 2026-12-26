package eu.wynq.arkascendedservermanager.verification

import eu.wynq.arkascendedservermanager.core.rcon.protocol.SourceRconPacket
import eu.wynq.arkascendedservermanager.core.rcon.protocol.SourceRconPacketType
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.ServerSocket
import java.net.Socket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SettingsProbeClientTest {
    @Test
    fun `ping uses the probe command with the configured nonce`() {
        runBlocking {
            FakeProbeRconServer { command ->
                val response =
                    if (command == "aasm.probe test-nonce ping") {
                        """{"ok":true,"plugin":"AasmVerificationProbe","plugin_version":"0.1.0"}"""
                    } else {
                        """{"ok":false,"error":"unexpected command: $command"}"""
                    }
                listOf(response)
            }.use { server ->
                val client =
                    SettingsProbeClient(
                        SettingsProbeConfig(port = server.port, password = "secret", nonce = "test-nonce"),
                    )
                val response = client.ping()
                assertEquals(true, response.toString().contains("\"ok\":true"))
                assertEquals("aasm.probe test-nonce ping", server.commands.single())
            }
        }
    }

    @Test
    fun `dump returns the snapshot object`() {
        runBlocking {
            FakeProbeRconServer { command ->
                check(command == "aasm.probe test-nonce dump")
                listOf(
                    """{"ok":true,"snapshot":{"event":"probe_dump","game_mode":{"BabyMatureSpeedMultiplier":3.5}}}""",
                )
            }.use { server ->
                val client =
                    SettingsProbeClient(
                        SettingsProbeConfig(port = server.port, password = "secret", nonce = "test-nonce"),
                    )
                val snapshot = client.dump()
                assertEquals("probe_dump", snapshot["event"]?.jsonPrimitive?.content)
                val gameMode = snapshot["game_mode"]!!.jsonObject
                assertEquals(3.5, gameMode["BabyMatureSpeedMultiplier"]!!.jsonPrimitive.double)
            }
        }
    }

    @Test
    fun `reads snapshot from snapshot file when response is too large for RCON`() {
        runBlocking {
            val file =
                java.nio.file.Files
                    .createTempFile("aasm-probe-dump", ".jsonl")
            try {
                java.nio.file.Files.writeString(
                    file,
                    listOf(
                        """{"event":"plugin_init"}""",
                        """{"event":"probe_dump","game_mode":{"EggHatchSpeedMultiplier":2.25}}""",
                    ).joinToString("\n"),
                )
                val escaped = file.toString().replace("\\", "\\\\")
                FakeProbeRconServer {
                    listOf(
                        """{"ok":true,"snapshot_event":"probe_dump","snapshot_file":"$escaped"}""",
                    )
                }.use { server ->
                    val client =
                        SettingsProbeClient(
                            SettingsProbeConfig(port = server.port, password = "secret", nonce = "test-nonce"),
                        )
                    val snapshot = client.dump()
                    val egg = snapshot["game_mode"]!!.jsonObject["EggHatchSpeedMultiplier"]!!.jsonPrimitive.double
                    assertEquals(2.25, egg)
                }
            } finally {
                java.nio.file.Files
                    .deleteIfExists(file)
            }
        }
    }

    @Test
    fun `reflect and invoke commands use the generic RCON actions`() {
        runBlocking {
            val temp =
                java.nio.file.Files
                    .createTempFile("aasm-probe-reflect", ".jsonl")
            try {
                java.nio.file.Files.writeString(
                    temp,
                    listOf(
                        """{"event":"plugin_init"}""",
                        """{"event":"reflection_dump","objects":{"game_mode":{"class":"TestGameMode_C","properties":[{"name":"BabyMatureSpeedMultiplier","type":"FloatProperty","offset":1,"array_dim":1,"value":1.0}]}}}""",
                    ).joinToString("\n"),
                )
                val escaped = temp.toString().replace("\\", "\\\\")
                FakeProbeRconServer { command ->
                    when (command) {
                        "aasm.probe test-nonce reflect",
                        "aasm.probe test-nonce reflect UPrimalGameSettingsData",
                        ->
                            listOf(
                                """{"ok":true,"schema_version":2,"snapshot_event":"reflection_dump","snapshot_file":"$escaped"}""",
                            )
                        "aasm.probe test-nonce invoke baby_age_update actor:APrimalDinoCharacter?bIsBaby=true 0.0" ->
                            listOf("""{"ok":true,"schema_version":2,"id":"baby_age_update","invoked":true}""")
                        else -> listOf("""{"ok":false,"error":"unexpected command: $command"}""")
                    }
                }.use { server ->
                    val client =
                        SettingsProbeClient(
                            SettingsProbeConfig(port = server.port, password = "secret", nonce = "test-nonce"),
                        )
                    val reflection = client.reflect()
                    val objects = reflection["objects"]?.jsonObject
                    val gameMode = objects?.get("game_mode")?.jsonObject
                    assertEquals("TestGameMode_C", gameMode?.get("class")?.jsonPrimitive?.content)

                    val invoked = client.invokeHook("baby_age_update", "actor:APrimalDinoCharacter?bIsBaby=true", "0.0")
                    assertEquals(true, invoked["invoked"]?.jsonPrimitive?.booleanOrNull)
                    assertEquals(
                        listOf(
                            "aasm.probe test-nonce reflect",
                            "aasm.probe test-nonce invoke baby_age_update actor:APrimalDinoCharacter?bIsBaby=true 0.0",
                        ),
                        server.commands,
                    )

                    val extra = client.reflect(listOf("UPrimalGameSettingsData"))
                    assertEquals("reflection_dump", extra["event"]?.jsonPrimitive?.content)
                    assertEquals(
                        "aasm.probe test-nonce reflect UPrimalGameSettingsData",
                        server.commands.last(),
                    )
                }
            } finally {
                java.nio.file.Files
                    .deleteIfExists(temp)
            }
        }
    }

    @Test
    fun `rejected probe response throws with the server error`() {
        runBlocking {
            FakeProbeRconServer { listOf("""{"ok":false,"error":"invalid probe nonce"}""") }.use { server ->
                val client =
                    SettingsProbeClient(
                        SettingsProbeConfig(port = server.port, password = "secret", nonce = "wrong"),
                    )
                val error = assertFailsWith<SettingsProbeException> { client.ping() }
                assertEquals("invalid probe nonce", error.message)
            }
        }
    }
}

private class FakeProbeRconServer(
    private val commandHandler: (String) -> List<String>,
) : AutoCloseable {
    private val serverSocket = ServerSocket(0)
    private val worker =
        Thread {
            while (!serverSocket.isClosed) {
                val socket = runCatching { serverSocket.accept() }.getOrNull() ?: break
                Thread {
                    socket.use { client ->
                        client.tcpNoDelay = true
                        handleClient(client)
                    }
                }.apply {
                    isDaemon = true
                    start()
                }
            }
        }
    val commands = mutableListOf<String>()
    val port: Int = serverSocket.localPort

    init {
        worker.isDaemon = true
        worker.start()
    }

    override fun close() {
        serverSocket.close()
        worker.join(1_000)
    }

    private fun handleClient(socket: Socket) {
        val input = socket.getInputStream()
        val output = socket.getOutputStream()
        while (true) {
            val packet = runCatching { SourceRconPacket.readFrom(input) }.getOrNull() ?: break
            when (packet.type) {
                SourceRconPacketType.SERVERDATA_AUTH -> {
                    output.write(
                        SourceRconPacket(
                            packet.id,
                            SourceRconPacketType.SERVERDATA_RESPONSE_VALUE,
                            byteArrayOf(),
                        ).encode(),
                    )
                    val authId = if (packet.bodyAsAscii() == "secret") packet.id else -1
                    output.write(
                        SourceRconPacket(authId, SourceRconPacketType.SERVERDATA_AUTH_RESPONSE, byteArrayOf()).encode(),
                    )
                    output.flush()
                }
                SourceRconPacketType.SERVERDATA_EXECCOMMAND -> {
                    val command = packet.bodyAsAscii()
                    synchronized(commands) { commands += command }
                    commandHandler(command).forEach { part ->
                        output.write(
                            SourceRconPacket(
                                packet.id,
                                SourceRconPacketType.SERVERDATA_RESPONSE_VALUE,
                                part.toByteArray(Charsets.UTF_8),
                            ).encode(),
                        )
                    }
                    output.flush()
                }
            }
        }
    }
}
