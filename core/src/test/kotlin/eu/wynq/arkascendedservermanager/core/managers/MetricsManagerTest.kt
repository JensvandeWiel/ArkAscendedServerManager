package eu.wynq.arkascendedservermanager.core.managers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MetricsManagerTest {
    @Test
    fun `players are counted from the numbered lines`() {
        val output = "0. Alice, 0002a1\n1. Bob, 0002b2\n "

        assertEquals(2, MetricsManager.parsePlayerCount(output))
    }

    @Test
    fun `an empty server says so`() {
        assertEquals(0, MetricsManager.parsePlayerCount("No Players Connected \n "))
    }

    @Test
    fun `anything else is not a count`() {
        assertNull(MetricsManager.parsePlayerCount(""))
        assertNull(MetricsManager.parsePlayerCount("Server received, But no response!! "))
    }
}
