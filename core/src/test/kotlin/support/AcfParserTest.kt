package eu.wynq.arkascendedservermanager.core.support

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AcfParserTest {
    @Test
    fun `parses nested app manifest values`() {
        val manifest =
            """
            "AppState"
            {
                "appid"		"2430930"
                "buildid"		"12345678"
                "MountedDepots"
                {
                    "1001" "2002"
                    "1002" "2003"
                }
            }
            """.trimIndent()

        val parsed = AcfParser.parse(manifest)
        val appState = parsed["AppState"] as? Map<*, *>
        assertEquals("2430930", appState?.get("appid"))
        assertEquals("12345678", appState?.get("buildid"))
        val depots = appState?.get("MountedDepots") as? Map<*, *>
        assertEquals("2002", depots?.get("1001"))
        assertEquals("2003", depots?.get("1002"))
    }

    @Test
    fun `unescapes quoted keys and values`() {
        val parsed =
            AcfParser.parse(
                """
                "State"
                {
                    "name" "quote \"inside\" and \\ path"
                }
                """.trimIndent(),
            )

        val state = parsed["State"] as? Map<*, *>
        assertEquals("quote \"inside\" and \\ path", state?.get("name"))
    }

    @Test
    fun `empty document and empty objects parse to empty maps`() {
        assertEquals(emptyMap(), AcfParser.parse(""))
        val empty =
            AcfParser.parse(
                """
                "AppState"
                {
                }
                """.trimIndent(),
            )
        @Suppress("UNCHECKED_CAST")
        assertTrue((empty["AppState"] as Map<*, *>).isEmpty())
    }

    @Test
    fun `rejects a nested object without a preceding key`() {
        val failure =
            assertFailsWith<IllegalArgumentException> {
                AcfParser.parse(
                    """
                    "AppState"
                    {
                        { "bad" "value" }
                    }
                    """.trimIndent(),
                )
            }
        assertTrue(failure.message.orEmpty().contains("Found '{' without a preceding key"))
    }
}
