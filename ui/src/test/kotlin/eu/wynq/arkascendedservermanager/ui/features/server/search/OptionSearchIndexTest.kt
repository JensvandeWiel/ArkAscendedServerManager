package eu.wynq.arkascendedservermanager.ui.features.server.search

import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import eu.wynq.arkascendedservermanager.ui.components.searchKey
import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import eu.wynq.arkascendedservermanager.ui.features.server.generalSections
import eu.wynq.arkascendedservermanager.ui.features.server.powerEventStates
import eu.wynq.arkascendedservermanager.ui.features.server.schemaSearchIndex
import eu.wynq.arkascendedservermanager.ui.features.server.tablesSearchItems
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OptionSearchIndexTest {
    private val stateLabels = powerEventStates.associateWith { "State ${it.name}" }
    private val entries = buildOptionSearchEntries(ResourceServerConfigUiService.schema, stateLabels)

    @Test
    fun `every stat group keeps its own stat entries`() {
        val health = entries.filter { it.label == "Health" && it.group != null }
        assertTrue(health.size > 1, "stat entries were collapsed: $health")
        assertEquals(health.size, health.map { it.context }.distinct().size)
    }

    @Test
    fun `power state entries are formatted`() {
        assertFalse(entries.any { "%1\$s" in it.label || it.hint?.contains("%1\$s") == true })
        stateLabels.values.forEach { state ->
            assertTrue(entries.any { it.label == "Send \"$state\" updates" }, state)
        }
    }

    @Test
    fun `every schema entry has a lazy item position`() {
        ResourceServerConfigUiService.schema.tabs
            .filter { it.sections.isNotEmpty() }
            .forEach { tabSchema ->
                val index = schemaSearchIndex(tabSchema, stateLabels)
                val expected = entries.filter { it.tab.name == tabSchema.id }
                expected.forEach { entry ->
                    assertTrue(searchKey(entry.label, entry.group) in index, "${entry.tab} ${entry.label}")
                }
            }
    }

    @Test
    fun `every general and tables entry has a lazy item position`() {
        val sections = generalSections.map { it.first }
        entries.filter { it.tab == ServerDetailsTab.GENERAL }.forEach { entry ->
            assertTrue(entry.source in sections, "unmapped general entry ${entry.label}")
        }
        entries.filter { it.tab == ServerDetailsTab.TABLES }.forEach { entry ->
            assertTrue(entry.key in tablesSearchItems, "unmapped tables entry ${entry.key}")
        }
    }
}
