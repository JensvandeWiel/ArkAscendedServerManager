@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.tables.ClassMultiplier
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ServerChangesTest {
    private val server =
        Server(
            id = Uuid.random(),
            profileName = "The Island",
            installationLocation = "C:\\ark",
            settings = Settings.createForNewServer(),
            gameUserSettings = GameUserSettings.createForNewServer("The Island"),
            game = Game.createForNewServer(),
        )

    @Test
    fun `an unchanged server has no changes`() {
        assertTrue(serverChanges(server, server.copy()).isEmpty())
    }

    @Test
    fun `profile and ini edits are listed with their old and new value`() {
        val gameUserSettings = server.gameUserSettings
        val edited =
            server.copy(
                profileName = "Renamed",
                gameUserSettings =
                    gameUserSettings.copy(
                        serverSettings = gameUserSettings.serverSettings.copy(difficultyOffset = 0.5f),
                    ),
            )

        val changes = serverChanges(server, edited)

        assertEquals(ServerChange(null, "Profile name", "The Island", "Renamed"), changes[0])
        assertEquals("GameUserSettings.ini", changes[1].file)
        assertEquals("DifficultyOffset", changes[1].name)
        assertEquals("0.5", changes[1].new)
        assertEquals(2, changes.size)
    }

    @Test
    fun `repeated keys are counted`() {
        val rows = listOf(ClassMultiplier("A_C", 2f), ClassMultiplier("B_C", 3f))
        val mode = server.game.shooterGameMode.copy(harvestResourceItemAmountClassMultipliers = rows)
        val edited = server.copy(game = server.game.copy(shooterGameMode = mode))

        val change = serverChanges(server, edited).single()

        assertEquals(0, change.oldCount)
        assertEquals(2, change.newCount)
    }

    @Test
    fun `a changed password is listed without its value`() {
        val administration = server.settings.administration.copy(adminPassword = "secret123")
        val edited = server.copy(settings = server.settings.copy(administration = administration))

        val change = serverChanges(server, edited).single()

        assertEquals("Admin password", change.name)
        assertEquals("••••", change.new)
    }
}
