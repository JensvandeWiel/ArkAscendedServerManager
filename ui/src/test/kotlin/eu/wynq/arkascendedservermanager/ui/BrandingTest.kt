package eu.wynq.arkascendedservermanager.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** rui's license: an app built on it may not present itself as Rotaros. */
class BrandingTest {
    @Test
    fun `the ui never uses the Rotaros name or wordmark`() {
        val sources =
            File("src/main")
                .walk()
                .filter { it.extension in setOf("kt", "xml", "properties", "md") }
                .toList()
        assertTrue(sources.isNotEmpty())

        val offending =
            sources.filter { file ->
                file
                    .readLines()
                    .filterNot { it.startsWith("import ") }
                    .any { "Wordmark(" in it || "rotaros" in it.lowercase() }
            }

        assertEquals(emptyList(), offending)
    }
}
