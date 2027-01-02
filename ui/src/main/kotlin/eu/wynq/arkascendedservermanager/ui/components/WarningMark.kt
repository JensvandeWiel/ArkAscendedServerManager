package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.foundation.Icon
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.rem

private const val SIZE = 1f

/** A warning that says what it is about under the pointer, for places where a sentence does not fit. */
@Composable
fun WarningMark(text: String) {
    Tooltip(text) {
        Icon(RuiIcons.TriangleAlert, Modifier.size(rem(SIZE)), label = text, tint = RuiTheme.colors.warning)
    }
}
