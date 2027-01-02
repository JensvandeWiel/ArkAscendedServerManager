@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.changes

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val XP = "GameUserSettings.ini|[ServerSettings] XPMultiplier"

class SharedSettingsLogicTest {
    private fun server(
        name: String,
        xp: Float,
        port: Int = 7777,
    ): Server {
        val defaults = GameUserSettings.createForNewServer(name)
        val settings = Settings.createForNewServer()
        return Server(
            id = Uuid.random(),
            profileName = name,
            installationLocation = "C:\\Ark\\$name",
            settings = settings.copy(administration = settings.administration.copy(serverPort = port)),
            gameUserSettings = defaults.copy(serverSettings = defaults.serverSettings.copy(xpMultiplier = xp)),
            game = Game.createForNewServer(),
        )
    }

    private val Server.xp get() = gameUserSettings.serverSettings.xpMultiplier

    @Test
    fun `ports, names and passwords cannot be shared`() {
        val ids = shareableSettings(listOf(server("a", 2f))).map { it.settingId }

        assertTrue(XP in ids, ids.filter { "XP" in it.uppercase() }.toString())
        val own = ids.filter { "Port" in it || "Password" in it || "profileName" in it || "SessionName" in it }
        assertEquals(emptyList(), own)
    }

    @Test
    fun `members follow a shared value and keep what they override`() {
        val source = server("source", 2f)
        val old = shareFrom(null, source, setOf(XP))
        val follower = applyShared(server("follower", 1f, port = 7779), old)
        val own = server("own", 5f)

        assertEquals(2f, follower.xp)
        assertEquals(7779, follower.settings.administration.serverPort)
        assertEquals(listOf(XP), overriddenSettings(own, old).map { it.settingId })

        val new = shareFrom(old, server("source", 3f), setOf(XP))

        assertEquals(3f, followShared(follower, old, new).xp)
        assertEquals(5f, followShared(own, old, new).xp)
        assertEquals(3f, applyShared(own, new).xp)
    }

    @Test
    fun `only settings that start to differ are new overrides`() {
        val shared = shareFrom(null, server("source", 2f), setOf(XP))
        val follower = server("follower", 2f)
        val own = server("own", 5f)

        assertEquals(listOf(XP), newOverrides(follower, server("follower", 3f), shared).map { it.settingId })
        assertEquals(emptyList(), newOverrides(own, server("own", 6f), shared))
    }
}
