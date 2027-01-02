package eu.wynq.arkascendedservermanager.ui.features.server

import kotlin.test.Test
import kotlin.test.assertEquals

class ParseIdsTest {
    @Test
    fun `an id list keeps only numbers`() {
        assertEquals(listOf("1", "22"), parseIds(" 1, abc, 22,, 3x"))
    }
}
