@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.copy

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.tables.ClassMultiplier
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class CopyPlanTest {
    private val schema = ResourceServerConfigUiService.schema

    private fun server(
        name: String,
        port: Int,
        taming: Float,
        vararg harvest: String,
    ): Server {
        val settings = Settings.createForNewServer()
        val gameUserSettings = GameUserSettings.createForNewServer(name)
        val game = Game.createForNewServer()
        return Server(
            id = Uuid.random(),
            profileName = name,
            installationLocation = "C:\\$name",
            settings = settings.copy(administration = settings.administration.copy(serverPort = port)),
            gameUserSettings =
                gameUserSettings.copy(
                    serverSettings = gameUserSettings.serverSettings.copy(tamingSpeedMultiplier = taming),
                ),
            game =
                game.copy(
                    shooterGameMode =
                        game.shooterGameMode.copy(
                            harvestResourceItemAmountClassMultipliers =
                                harvest.map { ClassMultiplier(className = it, multiplier = 2f) },
                        ),
                ),
        )
    }

    private val source = server("Island", 7777, 3f, "Wood_C")
    private val target = server("Center", 7779, 1f, "Stone_C", "Metal_C")

    @Test
    fun `differences are grouped by page and identity is marked`() {
        val items = copyItems(source, listOf(target), schema)

        val taming = items.single { it.id.endsWith("TamingSpeedMultiplier") }
        assertEquals(ServerDetailsTab.ENVIRONMENT, taming.tab)
        assertEquals(ServerDetailsTab.GENERAL, items.single { it.id.endsWith("SessionName") }.tab)
        assertTrue(items.single { it.id.endsWith("SessionName") }.identity)
        assertTrue(items.single { it.id.endsWith("serverPort") }.identity)
        assertTrue(items.none { it.id.endsWith("installationLocation") || it.id.endsWith("profileName") })
    }

    @Test
    fun `custom ini keys have their own section and can be copied`() {
        val mod =
            """
            [MyMod]
            SpawnBoost=2
            """.trimIndent()
        val text = ConfigCodec.serializeGame(source.game) + '\n' + mod
        val modded = source.copy(game = ConfigCodec.deserializeGame(text).getOrThrow())

        val items = copyItems(modded, listOf(target), schema)
        val custom = items.single { it.tab == ServerDetailsTab.CONFIG_EDITOR }

        assertEquals("[MyMod] SpawnBoost", custom.label)
        assertTrue("SpawnBoost=2" in ConfigCodec.serializeGame(applyCopy(modded, target, listOf(custom)).game))
    }

    @Test
    fun `only what is chosen is copied and table rows are replaced`() {
        val items = copyItems(source, listOf(target), schema)

        val copied = applyCopy(source, target, items.filterNot { it.identity })

        assertEquals(3f, copied.gameUserSettings.serverSettings.tamingSpeedMultiplier)
        assertEquals(source.game, copied.game)
        assertEquals(7779, copied.settings.administration.serverPort)
        assertEquals(target.gameUserSettings.sessionSettings, copied.gameUserSettings.sessionSettings)
        assertEquals("Center", copied.profileName)
        assertEquals(target.installationLocation, copied.installationLocation)
        assertEquals(target, applyCopy(source, target, emptyList()))
    }
}
