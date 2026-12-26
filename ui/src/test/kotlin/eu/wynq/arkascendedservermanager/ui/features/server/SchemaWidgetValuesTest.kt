package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.OptionWidgetDto
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SchemaWidgetValuesTest {
    private val fields =
        ResourceServerConfigUiService.schema.tabs.flatMap { tab -> tab.sections.flatMap { it.fields } }

    private fun field(
        name: String,
        widget: OptionWidgetDto,
    ) = fields.first { it.field == name && it.widget == widget }

    @Test
    fun `memory guard toggles and displays the documented default`() {
        val header = field("gbUsageToForceRestart", OptionWidgetDto.CHECKBOX_HEADER)
        val slider = field("gbUsageToForceRestart", OptionWidgetDto.FLOAT_SLIDER)

        assertFalse(isCheckboxHeaderChecked(header, null))
        assertEquals(35.0f, nextCheckboxHeaderValue(header, null, true))
        assertNull(nextCheckboxHeaderValue(header, 35.0f, false))
        assertEquals(35.0f, floatSliderValue(slider, null, 0.0f))
        assertTrue(Administration(gbUsageToForceRestart = 35.0f).validateGbUsageToForceRestart())
    }

    @Test
    fun `inverted headers invert both reading and writing`() {
        val diseases = field("preventDiseases", OptionWidgetDto.CHECKBOX_HEADER)
        assertTrue(isCheckboxHeaderChecked(diseases, false))
        assertEquals(true, nextCheckboxHeaderValue(diseases, false, false))

        val inverted = diseases.copy(enabledWhenNotNull = true)
        assertTrue(isCheckboxHeaderChecked(inverted, null))
        assertNull(nextCheckboxHeaderValue(inverted, null, true))
    }

    @Test
    fun `optional widgets resolve defaults within their range`() {
        val backups = field("maxNumOfSaveBackups", OptionWidgetDto.OPTIONAL_INT_SLIDER)
        val default = optionalIntDefault(backups, null, 0)
        assertEquals(20, default)
        assertTrue(default >= backups.min!! && default <= backups.max!!)

        val banList = field("banListUrl", OptionWidgetDto.OPTIONAL_TEXT)
        assertEquals("https://cdn2.arkdedicated.com/asa/BanList.txt", optionalTextDefault(banList, null))
    }

    @Test
    fun `string list keeps only numeric ids`() {
        assertEquals(listOf("1", "22"), parseStringList(" 1, abc, 22,, 3x"))
    }
}
