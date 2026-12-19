package eu.wynq.arkascendedservermanager.ui.utils

import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AccentColorTest {

    @Test
    fun `preset accents have distinct dark and light colors`() {
        listOf(AccentColor.Teal, AccentColor.Green, AccentColor.Gold).forEach { accent ->
            val dark = accent.forMode(isDark = true)
            val light = accent.forMode(isDark = false)
            assertNotEquals(dark, light, "${accent.name} should differ between dark and light themes")
        }
        val colors = listOf(AccentColor.Teal, AccentColor.Green, AccentColor.Gold).map { it.forMode(true) }
        assertTrue(colors.toSet().size == colors.size)
    }

    @Test
    fun `all accents resolve an opaque color for both themes`() {
        AccentColor.entries.forEach { accent ->
            assertTrue(accent.forMode(isDark = true).alpha == 1f)
            assertTrue(accent.forMode(isDark = false).alpha == 1f)
        }
    }
}
