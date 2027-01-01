package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem

private const val LIST_HEIGHT = 22f
private const val WIDTH = 47.5f

// rui's dialog scrolls its whole body, so a lazy list in it needs a height of its own.
private val listHeight: Dp @Composable get() = rem(LIST_HEIGHT)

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
    Dialog(open = true, onClose = onClose, title = title, actions = actions, maxWidth = rem(WIDTH)) {
        Input(
            query,
            onQueryChange,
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
        ScrollArea(listState, Modifier.height(listHeight)) {
            LazyColumn(state = listState, content = results)
        }
    }
}
