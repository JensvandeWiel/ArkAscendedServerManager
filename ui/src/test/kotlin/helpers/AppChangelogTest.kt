package eu.wynq.arkascendedservermanager.ui.helpers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppChangelogTest {

    @Test
    fun `blank version has a deterministic fallback message`() {
        assertEquals(
            "No changelog entries found for this version.",
            AppChangelog.forCurrentVersion("   "),
        )
        assertEquals(
            "No changelog entries found for this version.",
            AppChangelog.forCurrentVersion("v"),
        )
    }

    @Test
    fun `unknown version reports the normalized version`() {
        assertEquals(
            "No changelog entries found for v9999.9999.9999.",
            AppChangelog.forCurrentVersion("v9999.9999.9999"),
        )
        assertEquals(
            "No changelog entries found for v9999.9999.9999.",
            AppChangelog.forCurrentVersion("9999.9999.9999"),
        )
    }

    @Test
    fun `sections stop at the next release heading`() {
        val withPrefix = AppChangelog.forCurrentVersion("v0.8.1-rc1")
        val withoutPrefix = AppChangelog.forCurrentVersion("0.8.1-rc1")

        assertEquals(withPrefix, withoutPrefix)
        assertFalse(withPrefix.startsWith("No changelog entries"))
        assertTrue(withPrefix.contains("Fix"))
        assertFalse(withPrefix.contains("## v0.8.0-rc6"))
    }
}
