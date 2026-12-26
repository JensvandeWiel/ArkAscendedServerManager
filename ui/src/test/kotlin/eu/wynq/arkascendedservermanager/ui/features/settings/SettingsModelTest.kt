package eu.wynq.arkascendedservermanager.ui.features.settings

import eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannel
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsModelTest {
    private val absolutePath =
        java.nio.file.Path
            .of("")
            .toAbsolutePath()
            .toString()

    @Test
    fun `default model is not dirty and has invalid blank paths`() {
        val model = SettingsModel()
        assertFalse(model.isDirty())
        assertFalse(model.isDataPathValid())
        assertFalse(model.isSteamCmdPathValid())
        assertFalse(model.isValid())
    }

    @Test
    fun `dirty flag tracks path and update channel changes`() {
        val base =
            SettingsModel(
                dataPath = absolutePath,
                initialDataPath = absolutePath,
                steamCmdPath = absolutePath,
                initialSteamCmdPath = absolutePath,
                updateChannel = UpdateChannel.STABLE,
                initialUpdateChannel = UpdateChannel.STABLE,
            )
        assertFalse(base.isDirty())
        assertTrue(base.isValid())

        assertTrue(base.copy(dataPath = absolutePath + "\\data").isDirty())
        assertTrue(base.copy(steamCmdPath = absolutePath + "\\steam").isDirty())
        assertTrue(base.copy(updateChannel = UpdateChannel.RC).isDirty())
    }

    @Test
    fun `path validation rejects relative and accepts absolute paths`() {
        val model =
            SettingsModel(
                dataPath = absolutePath,
                steamCmdPath = absolutePath,
            )
        assertTrue(model.isDataPathValid())
        assertTrue(model.isSteamCmdPathValid())
        assertTrue(model.isValid())

        val relative = model.copy(dataPath = "relative\\data", steamCmdPath = "relative\\steam")
        assertFalse(relative.isDataPathValid())
        assertFalse(relative.isSteamCmdPathValid())
        assertFalse(relative.isValid())
    }
}
