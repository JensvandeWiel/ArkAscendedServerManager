package eu.wynq.arkascendedservermanager.ui.features.server.search

import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OptionSearchFilterTest {
    private val taming =
        OptionSearchEntry(
            tab = ServerDetailsTab.DINO_SETTINGS,
            label = "Taming Speed Multiplier",
            hint = "How fast dinos tame",
        )
    private val serverName =
        OptionSearchEntry(
            tab = ServerDetailsTab.GENERAL,
            label = "Server Name",
            hint = "Shown in the server browser",
        )
    private val secretlessEntry =
        OptionSearchEntry(
            tab = ServerDetailsTab.GENERAL,
            label = "No Hint Option",
        )
    private val entries = listOf(taming, serverName, secretlessEntry)
    private val tabLabels =
        mapOf(
            ServerDetailsTab.DINO_SETTINGS to "Dino Settings",
            ServerDetailsTab.GENERAL to "General",
        )

    @Test
    fun `blank query returns entries up to limit`() {
        assertEquals(entries, filterOptionSearchEntries("   ", entries, tabLabels))
        assertEquals(listOf(taming), filterOptionSearchEntries("", entries, tabLabels, limit = 1))
    }

    @Test
    fun `matches label hint and tab label case-insensitively`() {
        assertEquals(listOf(taming), filterOptionSearchEntries("taming SPEED", entries, tabLabels))
        assertEquals(listOf(taming), filterOptionSearchEntries("dinos", entries, tabLabels))
        assertEquals(listOf(taming), filterOptionSearchEntries("dino settings", entries, tabLabels))
        assertEquals(listOf(serverName), filterOptionSearchEntries("browser", entries, tabLabels))
        assertEquals(listOf(secretlessEntry), filterOptionSearchEntries("no hint", entries, tabLabels))
    }

    @Test
    fun `all tokens must match the same entry`() {
        assertEquals(emptyList(), filterOptionSearchEntries("taming browser", entries, tabLabels))
        assertEquals(emptyList(), filterOptionSearchEntries("dino server", entries, tabLabels))
        assertEquals(listOf(serverName), filterOptionSearchEntries("general server", entries, tabLabels))
    }

    @Test
    fun `index keys are unique and all entries are searchable`() {
        val entries = buildOptionSearchEntries(ResourceServerConfigUiService.schema, emptyMap())
        assertTrue(entries.isNotEmpty())
        val keys = entries.map { "${it.tab}:${it.group}:${it.label}" }
        assertEquals(keys.size, keys.toSet().size, "LazyColumn key collision in option search")
        assertTrue(entries.all { it.label.isNotBlank() })
        assertTrue(entries.all { it.tab in ServerDetailsTab.entries })
        assertTrue(
            entries.all { entry ->
                filterOptionSearchEntries(entry.label, listOf(entry), emptyMap()).contains(entry)
            },
        )
        assertFalse(entries.any { it.label.contains("  ") })
    }
}
