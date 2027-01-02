@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.settingCatalogue
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.ui.features.server.search.OptionSearchEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ChangedOptionsTest {
    private val world = settingCatalogue.first { it.category == SettingCategory.ENVIRONMENT }
    private val server =
        Server(
            id = Uuid.random(),
            profileName = "Test",
            installationLocation = "C:\\ark",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private val taming =
        world.sections
            .first()
            .fields
            .first() as Field.FloatSlider

    @Test
    fun `changed only keeps the options that differ from their default`() {
        val edited = taming.setting.set(server, 3f)

        val changed = changedFields(edited, listOf(world))

        assertEquals(setOf<Field>(taming), changed)
        assertEquals(listOf<Field>(taming), world.only(changed).sections.flatMap { it.fields })
        assertEquals(emptySet(), changedFields(server, listOf(world)))
    }

    @Test
    fun `a search knows which settings were changed`() {
        val changed = changedSettings(taming.setting.set(server, 3f))
        val other =
            world.sections
                .first()
                .fields[1]

        assertTrue(changed(OptionSearchEntry(ServerDetailsTab.ENVIRONMENT, taming.label)))
        assertFalse(changed(OptionSearchEntry(ServerDetailsTab.ENVIRONMENT, other.label)))
    }
}
