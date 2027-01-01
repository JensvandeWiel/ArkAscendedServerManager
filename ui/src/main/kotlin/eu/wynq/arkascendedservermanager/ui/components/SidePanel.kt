package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.rotaros.rui.components.Orientation
import com.rotaros.rui.components.Separator
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.theme.Spacing

/** Whether the page's content runs down to its bottom edge, with no bar under it. */
val LocalContentToEdge = compositionLocalOf { true }

/** The padding AppShell keeps around its page, which the dividing line runs on through. */
private const val PAGE_PADDING = 2f

/** What is chosen from, divided by a line from what it shows. [width] is that of the content, in rem. */
@Composable
fun SidePanel(
    width: Float,
    content: @Composable ColumnScope.() -> Unit,
) {
    val color = RuiTheme.colors.border
    val below = if (LocalContentToEdge.current) rem(PAGE_PADDING) else rem(0f)
    Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.width(rem(width)).fillMaxHeight().padding(top = Spacing.medium, end = Spacing.medium),
            content = content,
        )
        Separator(
            // The page clips what runs past its edge, so the line ends exactly there.
            Modifier.drawBehind {
                drawRect(color, Offset(0f, size.height), Size(size.width, below.toPx()))
            },
            Orientation.Vertical,
        )
    }
}
