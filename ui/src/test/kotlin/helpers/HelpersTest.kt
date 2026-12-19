package eu.wynq.arkascendedservermanager.ui.helpers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HelpersTest {

    @Test
    fun `opening a missing folder fails with a result instead of throwing`() {
        val result = openFolderInExplorer("Z:\\definitely-missing-aasm-folder")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `text field state wrapper exposes text and mutable error`() {
        val state = TextFieldStateWithError(text = "initial", error = false)
        assertEquals("initial", state.value())
        assertFalse(state.error)

        state.state.edit {
            replace(0, length, "updated")
        }
        state.error = true

        assertEquals("updated", state.value())
        assertTrue(state.error)
    }
}
