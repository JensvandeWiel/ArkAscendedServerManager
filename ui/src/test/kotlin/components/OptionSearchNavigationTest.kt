package eu.wynq.arkascendedservermanager.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OptionSearchNavigationTest {

    @Test
    fun `select stores target and increments token while clear resets target`() {
        val navigation = OptionSearchNavigation()
        assertNull(navigation.targetLabel)
        assertNull(navigation.targetTabName)
        assertEquals(0, navigation.targetToken)

        navigation.select("DINO_SETTINGS", "Taming Speed Multiplier")
        assertEquals("Taming Speed Multiplier", navigation.targetLabel)
        assertEquals("DINO_SETTINGS", navigation.targetTabName)
        assertEquals(1, navigation.targetToken)

        navigation.select("GENERAL", "Server Name")
        assertEquals("Server Name", navigation.targetLabel)
        assertEquals("GENERAL", navigation.targetTabName)
        assertEquals(2, navigation.targetToken)

        navigation.clear()
        assertNull(navigation.targetLabel)
        assertNull(navigation.targetTabName)
        assertEquals(2, navigation.targetToken)
    }
}
