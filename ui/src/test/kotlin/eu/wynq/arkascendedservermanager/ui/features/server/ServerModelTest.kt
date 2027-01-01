package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class ServerModelTest {
    private val absolutePath =
        java.nio.file.Path
            .of("")
            .toAbsolutePath()
            .toString()

    private fun server() =
        Server(
            id = Uuid.parse("123e4567-e89b-12d3-a456-426614174000"),
            profileName = "UI Test Server",
            installationLocation = absolutePath,
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    @Test
    fun `empty model is neither valid nor savable`() {
        val model = ServerModel()
        assertFalse(model.isDirty())
        assertFalse(model.isValid())
        assertFalse(model.canSave())
    }

    @Test
    fun `dirty and save state follow server edits and validation`() {
        val original = server()
        val clean = ServerModel(server = original, initialServer = original)
        assertFalse(clean.isDirty())
        assertTrue(clean.isValid())
        assertFalse(clean.canSave())

        val edited = clean.copy(server = original.copy(profileName = "Renamed"))
        assertTrue(edited.isDirty())
        assertTrue(edited.isValid())
        assertTrue(edited.canSave())
    }

    @Test
    fun `invalid edits cannot be saved`() {
        val original = server()
        val blankName =
            ServerModel(
                server = original.copy(profileName = " "),
                initialServer = original,
            )
        assertTrue(blankName.isDirty())
        assertFalse(blankName.isValid())
        assertFalse(blankName.canSave())

        val relativeLocation =
            ServerModel(
                server = original.copy(installationLocation = "relative\\ark"),
                initialServer = original,
            )
        assertTrue(relativeLocation.isDirty())
        assertFalse(relativeLocation.isValid())
        assertFalse(relativeLocation.canSave())
    }

    @Test
    fun `hand edits go into the server and an unreadable file blocks saving`() {
        val original = server()
        val clean = ServerModel(server = original, initialServer = original)

        val edited = clean.withIni(IniFile.GAME_USER_SETTINGS, "[ServerSettings]\nDifficultyOffset=0.5\n")
        assertEquals(
            0.5f,
            edited.server
                ?.gameUserSettings
                ?.serverSettings
                ?.difficultyOffset,
        )
        assertTrue(edited.canSave())

        val broken = edited.withIni(IniFile.GAME_USER_SETTINGS, "[ServerSettings]\nDifficultyOffset=abc\n")
        assertTrue(broken.isDirty())
        assertFalse(broken.canSave())
        assertEquals("GameUserSettings.ini: line 2: DifficultyOffset must be a number", broken.iniError())

        val unterminated = edited.withIni(IniFile.GAME_USER_SETTINGS, "[ServerSettings\n")
        assertFalse(unterminated.canSave())
    }
}
