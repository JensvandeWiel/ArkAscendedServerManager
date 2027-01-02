@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.catalogue

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.validation.issues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class SettingCatalogueTest {
    private val server =
        Server(
            id = Uuid.NIL,
            profileName = "Catalogue",
            installationLocation = "C:\\ark",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private val fields = settingCatalogue.flatMap { page -> page.sections.flatMap { it.fields } }

    @Test
    fun `every page is in the catalogue once`() {
        assertEquals(SettingCategory.entries, settingCatalogue.map { it.category })
    }

    @Test
    fun `labels tell the fields of a section apart`() {
        settingCatalogue.flatMap { it.sections }.forEach { section ->
            val labels =
                section.fields
                    // A value that can be left unset has its switch and its slider.
                    .filterNot { it is Field.UnsetSlider }
                    .map { it.label }
            assertEquals(
                emptyList(),
                labels
                    .groupBy { it }
                    .filterValues { it.size > 1 }
                    .keys
                    .toList(),
            )
        }
    }

    @Test
    fun `what every field writes is what it reads back`() = fields.forEach(::assertRoundTrip)

    @Test
    fun `setting a field to its default breaks no rule`() {
        fields.forEach { field ->
            val edited = writeDefault(field.setting)
            assertTrue(edited.issues().none { it.property == field.setting.property }, field.setting.key)
        }
    }

    private fun <V> writeDefault(setting: Setting<V>) = setting.set(server, setting.default)

    private fun <V> assertWrites(
        setting: Setting<V>,
        value: V,
    ) = assertEquals(value, setting.get(setting.set(server, value)), setting.key)

    private fun assertRoundTrip(field: Field) {
        when (field) {
            is Field.Toggle -> assertWrites(field.setting, !field.setting.default)
            is Field.IntSlider -> assertWrites(field.setting, field.max)
            is Field.FloatSlider -> assertWrites(field.setting, field.max)
            is Field.UnsetSwitch -> assertWrites(field.setting, field.turnedOnAs)
            is Field.UnsetSlider -> assertWrites(field.setting, field.max)
            is Field.OptionalInt -> assertWrites(field.setting, field.turnedOnAs)
            is Field.Text -> assertWrites(field.setting, "text")
            is Field.PlainText -> assertWrites(field.setting, "text")
            is Field.Choice -> assertWrites(field.setting, field.options.first())
            is Field.OptionalText -> assertWrites(field.setting, field.turnedOnAs)
            is Field.IdList -> assertWrites(field.setting, listOf("1"))
            is Field.Stats -> assertWrites(field.setting, field.turnedOnAs)
            is Field.PowerEvents -> assertWrites(field.setting, setOf(PowerState.Running))
        }
    }
}
