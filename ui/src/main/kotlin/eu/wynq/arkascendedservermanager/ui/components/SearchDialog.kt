package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem

// The title, search field, count and buttons around the list, in rem.
private const val AROUND_LIST = 18f
private const val WIDTH = 47.5f

/** A dialog with a search field over a long list. */
@Composable
fun SearchDialog(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    searchLabel: String,
    count: String,
    onClose: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    onSubmit: () -> Unit = {},
    results: LazyListScope.() -> Unit,
) {
    ResizableDialogs {
        Dialog(open = true, onClose = onClose, title = title, actions = actions, maxWidth = rem(WIDTH)) {
            // The dialog's own window gets [query] a frame late, which would put the cursor back at the start.
            var typed by remember { mutableStateOf(query) }
            Input(
                typed,
                {
                    typed = it
                    onQueryChange(it)
                },
                searchLabel,
                Modifier.onPreviewKeyEvent {
                    val submit = it.type == KeyEventType.KeyDown && it.key == Key.Enter
                    if (submit) onSubmit()
                    submit
                },
                size = ControlSize.Sm,
            )
            Text(count, variant = TextVariant.Muted)
            val listState = rememberLazyListState()
            // rui's dialog scrolls its whole body, so a lazy list in it needs a height of its own.
            ScrollArea(listState, Modifier.height(dialogListHeight(AROUND_LIST))) {
                LazyColumn(state = listState, content = results)
            }
        }
    }
}
