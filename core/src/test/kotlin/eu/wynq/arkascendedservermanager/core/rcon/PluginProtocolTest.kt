@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.rcon

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginCommandException
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginRconClient
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.rcon.isEosId
import eu.wynq.arkascendedservermanager.appapi.rcon.kick
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class PluginProtocolTest {
    private val sampleServer =
        Server(
            id = Uuid.random(),
            profileName = "Island",
            installationLocation = "C:\\Ark\\Island",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private fun fakeRcon(replies: Map<String, String>) =
        object : RconService {
            val sent = mutableListOf<String>()

            override suspend fun execute(
                server: Server,
                command: String,
            ): Result<String> {
                sent += command
                return Result.success(replies[command] ?: "Server received, But no response!!")
            }

            override fun disconnect(serverId: Uuid) = Unit

            override fun shutdown() = Unit
        }

    @Test
    fun `validates strict 32-char hex EOS IDs`() {
        assertTrue(isEosId("0002456789abcdef0123456789abcdef"))
        assertTrue(isEosId("0002456789ABCDEF0123456789ABCDEF"))
        assertFalse(isEosId("0002456789abcdef"))
        assertFalse(isEosId("0002456789abcdef0123456789abcdeg"))
    }

    @Test
    fun `probe returns null on vanilla RCON and parses plugin handshake`() =
        runBlocking {
            val vanilla = PluginRconClient(fakeRcon(emptyMap()))
            assertNull(vanilla.probe(sampleServer).getOrThrow())

            val withPlugin =
                PluginRconClient(
                    fakeRcon(
                        mapOf(
                            PluginCommands.PING to
                                """{"ok":true,"plugin":"AasmRcon","version":"0.2.0","protocol":1,""" +
                                """"commands":["aasm.ping","aasm.players"]}""",
                        ),
                    ),
                )
            val ping = assertNotNull(withPlugin.probe(sampleServer).getOrThrow())
            assertEquals("AasmRcon", ping.plugin)
            assertEquals(1, ping.protocol)
            assertTrue("aasm.players" in ping.commands)
        }

    @Test
    fun `parses server, players, tribes, bans, and action replies`() =
        runBlocking {
            val eos = "0002456789abcdef0123456789abcdef"
            val rcon =
                fakeRcon(
                    mapOf(
                        PluginCommands.SERVER to
                            """{"ok":true,"server":{"mapName":"TheIsland_WP","onlinePlayers":2,""" +
                            """"maxPlayers":70,"dayNumber":15,"fps":29.5}}""",
                        PluginCommands.PLAYERS to
                            """{"ok":true,"players":[{"eosId":"$eos","characterName":"Helena",""" +
                            """"platformName":"Steam","playerId":42,"tribeId":1001,"tribeName":"Alpha",""" +
                            """"position":{"x":1.5,"y":-2.0,"z":3.25}}]}""",
                        PluginCommands.TRIBES to
                            """{"ok":true,"tribes":[{"tribeId":1001,"tribeName":"Alpha","onlineMembers":2}]}""",
                        PluginCommands.BANS to
                            """{"ok":true,"bans":[{"eosId":"$eos","reason":"Griefing",""" +
                            """"bannedAt":"2027-01-02T12:00:00Z"}]}""",
                        PluginCommands.kick(eos, "AFK") to
                            """{"ok":true,"action":"kick","target":"$eos","detail":"AFK"}""",
                    ),
                )
            val client = PluginRconClient(rcon)

            val info = client.serverInfo(sampleServer).getOrThrow()
            assertEquals("TheIsland_WP", info.mapName)
            assertEquals(2, info.onlinePlayers)

            val players = client.players(sampleServer).getOrThrow()
            assertEquals(1, players.size)
            assertEquals("Helena", players[0].characterName)
            assertEquals(42L, players[0].playerId)
            assertEquals(-2.0, players[0].position.y)

            val tribes = client.tribes(sampleServer).getOrThrow()
            assertEquals(1001, tribes[0].tribeId)

            val bans = client.bans(sampleServer).getOrThrow()
            assertEquals("Griefing", bans[0].reason)

            val kick = client.kick(sampleServer, eos, "AFK").getOrThrow()
            assertEquals("kick", kick.action)
        }

    @Test
    fun `surfaces plugin error envelope as PluginCommandException`() =
        runBlocking {
            val rcon =
                fakeRcon(
                    mapOf(
                        PluginCommands.player("bad") to
                            """{"ok":false,"error":{"code":"invalid_eos_id",""" +
                            """"message":"EOS ID must be 32 hex characters"}}""",
                    ),
                )
            val result = PluginRconClient(rcon).player(sampleServer, "bad")
            assertTrue(result.isFailure)
            val error = assertIs<PluginCommandException>(result.exceptionOrNull())
            assertEquals("invalid_eos_id", error.code)
        }
}
