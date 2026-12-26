@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.appapi.OptionWidgetDto
import eu.wynq.arkascendedservermanager.appapi.TabRendererDto
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.ini.Game
import eu.wynq.arkascendedservermanager.core.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.core.managers.PowerState
import eu.wynq.arkascendedservermanager.core.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.core.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ServerConfigUiSchemaTest {
    private fun sampleServer(): Server =
        Server(
            id = Uuid.parse("44444444-4444-4444-4444-444444444444"),
            profileName = "SchemaTest",
            installationLocation = "C:\\Ark",
            asaApi = false,
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    @Test
    fun `server-config-ui json covers all 14 tabs with unique ids and valid model bindings`() {
        val schema = ResourceServerConfigUiService.schema
        assertEquals(1, schema.version)
        assertEquals(14, schema.tabs.size)

        val tabIds = schema.tabs.map { it.id }
        assertEquals(tabIds.size, tabIds.toSet().size, "duplicate tab ids")

        val schemaTabs = schema.tabs.filter { it.renderer == TabRendererDto.SCHEMA }
        assertEquals(9, schemaTabs.size)

        val allFields =
            schemaTabs.flatMap { tab ->
                assertTrue(tab.sections.isNotEmpty(), "tab ${tab.id} has no sections")
                tab.sections.flatMap { it.fields }
            }
        val fieldIds = mutableSetOf<String>()
        val server = sampleServer()
        allFields.forEach { field ->
            assertTrue(fieldIds.add(field.id), "duplicate field id: ${field.id}")
            verifyFieldRoundTrip(server, field)
        }
        assertTrue(allFields.size >= 200, "expected >= 200 schema fields, got ${allFields.size}")
    }

    private fun verifyFieldRoundTrip(
        server: Server,
        field: OptionUiFieldDto,
    ) {
        assertTrue(field.label.isNotBlank(), "blank label on ${field.id}")
        val initial = ServerOptionAccess.readValue(server, field.file, field.section, field.field)
        val mutated = mutatedValueFor(field, initial)
        val updated = ServerOptionAccess.writeValue(server, field.file, field.section, field.field, mutated)
        val readBack = ServerOptionAccess.readValue(updated, field.file, field.section, field.field)
        assertEquals(mutated, readBack, "round-trip failed for ${field.id}")
        assertTrue(
            ServerOptionAccess.validateOption(server, field.file, field.section, field.validator),
            "${field.validator} rejects the default of ${field.id}",
        )
    }

    private val fields
        get() = ResourceServerConfigUiService.schema.tabs.flatMap { tab -> tab.sections.flatMap { it.fields } }

    @Test
    fun `defaults match the model and contain no Kotlin literals`() {
        val byField = fields.filter { it.widget != OptionWidgetDto.CHECKBOX_HEADER }.associateBy { it.field }
        assertEquals("35.0", byField.getValue("gbUsageToForceRestart").defaultValue)
        assertEquals("20", byField.getValue("maxNumOfSaveBackups").defaultValue)
        val banList = byField.getValue("banListUrl")
        assertEquals("https://cdn2.arkdedicated.com/asa/BanList.txt", banList.defaultValue)
        assertEquals("validateBanListUrl", banList.validator)

        fields.forEach { field ->
            assertFalse(field.id.endsWith(":dup_drop"), field.id)
            val default = field.defaultValue.orEmpty()
            assertFalse(default.matches(Regex("-?[0-9.]+[fF]")) || default.endsWith("()"), "${field.id}: $default")
        }
    }

    @Test
    fun `unknown validator names fail loudly and invalid values are rejected`() {
        val server = sampleServer()
        assertFailsWith<IllegalStateException> {
            ServerOptionAccess.validateOption(server, "GameUserSettings.ini", "ServerSettings", "validateTypo")
        }
        val invalid =
            ServerOptionAccess.writeValue(server, "GameUserSettings.ini", "ServerSettings", "banListUrl", "nope")
        assertFalse(
            ServerOptionAccess.validateOption(invalid, "GameUserSettings.ini", "ServerSettings", "validateBanListUrl"),
        )
    }

    private fun mutatedValueFor(
        field: OptionUiFieldDto,
        initial: Any?,
    ): Any =
        when (field.widget) {
            OptionWidgetDto.CHECKBOX -> !(initial as? Boolean ?: false)
            OptionWidgetDto.CHECKBOX_HEADER -> if (initial is Boolean) !initial else 12.0f
            OptionWidgetDto.INT_SLIDER, OptionWidgetDto.OPTIONAL_INT_SLIDER -> 42
            OptionWidgetDto.FLOAT_SLIDER -> 2.5f
            OptionWidgetDto.TEXT, OptionWidgetDto.TEXTAREA -> "updated"
            OptionWidgetDto.STRING_LIST -> listOf("12345", "67890")
            OptionWidgetDto.OPTIONAL_TEXT, OptionWidgetDto.NULLABLE_TEXT -> "https://example.com"
            OptionWidgetDto.STAT_GROUP -> ServerOptionAccess.defaultStatMap(field.field)
            OptionWidgetDto.POWER_STATE_EVENTS -> setOf(PowerState.Running, PowerState.Crashed)
        }
}
