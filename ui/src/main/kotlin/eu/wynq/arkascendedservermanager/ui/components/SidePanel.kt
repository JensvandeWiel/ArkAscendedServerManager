package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Card
import com.rotaros.rui.theme.Radius
import com.rotaros.rui.theme.rem

/** What is chosen from, set apart from what it shows. [width] is that of the content, in rem. */
@Composable
fun SidePanel(
    width: Float,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The card pads its content by 1.5rem on each side.
    Card(Modifier.width(rem(width + CARD_PADDING)).fillMaxHeight(), shape = Radius.lg, content = content)
}

private const val CARD_PADDING = 3f
