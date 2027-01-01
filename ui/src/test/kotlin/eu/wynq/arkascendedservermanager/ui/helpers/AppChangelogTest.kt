package eu.wynq.arkascendedservermanager.ui.helpers

import kotlin.test.Test
import kotlin.test.assertEquals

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
        val source =
            """
            |## v1.1.0
            |
            |### Fixed
            |
            |- A crash
            |
            |## v1.0.0
            |
            |First.
            """.trimMargin()

        val withPrefix = AppChangelog.forCurrentVersion("v1.1.0", source)

        assertEquals(withPrefix, AppChangelog.forCurrentVersion("1.1.0", source))
        assertEquals(listOf("### Fixed", "", "- A crash"), withPrefix.lines())
    }
}
