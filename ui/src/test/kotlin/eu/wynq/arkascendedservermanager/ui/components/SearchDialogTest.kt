@file:OptIn(ExperimentalTestApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import eu.wynq.arkascendedservermanager.ui.theme.AasmTheme
import kotlinx.coroutines.channels.Channel
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchDialogTest {
    @Test
    fun `typed letters stay in the order they were typed`() =
        runComposeUiTest {
            var typed = ""
            val late = Channel<String>(Channel.UNLIMITED)
            setContent {
                AasmTheme(dark = true) {
                    var query by remember { mutableStateOf("") }
                    // Like a dialog's own window, which sees the new value a frame after the field changed.
                    LaunchedEffect(Unit) {
                        for (next in late) {
                            withFrameNanos {}
                            query = next
                        }
                    }
                    SearchDialog(
                        title = "Search",
                        query = query,
                        onQueryChange = {
                            typed = it
                            late.trySend(it)
                        },
                        searchLabel = "Search",
                        count = query,
                        onClose = {},
                        actions = {},
                    ) {}
                }
            }

            "abc".forEach {
                onNode(hasSetTextAction()).performTextInput(it.toString())
                waitForIdle()
            }

            assertEquals("abc", typed)
        }
}
