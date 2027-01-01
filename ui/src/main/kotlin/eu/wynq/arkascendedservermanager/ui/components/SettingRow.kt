package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Separator
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.theme.Spacing

private const val CONTROL_WIDTH = 22f
private const val LABEL_SHARE = 3f
private const val CONTROL_SHARE = 2f

/** Offered under a setting that differs from its default. */
data class SettingReset(
    val label: String,
    val reset: () -> Unit,
)

val LocalSettingReset = compositionLocalOf<SettingReset?> { null }

/** One setting: what it is on the left, its control on the right. */
@Composable
fun SettingRow(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    control: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = Spacing.small),
            horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(LABEL_SHARE)) {
                Text(label, variant = TextVariant.Small)
                hint?.let { Hint(it) }
                LocalSettingReset.current?.let {
                    Button(it.label, it.reset, variant = ButtonVariant.Ghost, size = ControlSize.Xs)
                }
            }
            Box(Modifier.weight(CONTROL_SHARE, fill = false).optionSearchFocus(label)) {
                Column(Modifier.widthIn(max = rem(CONTROL_WIDTH)).fillMaxWidth()) { control() }
            }
        }
        Separator()
    }
}

/** One line of a description; all of it in a tooltip when it does not fit. */
@Composable
private fun Hint(text: String) {
    var cut by remember(text) { mutableStateOf(false) }
    val line =
        @Composable {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // rui's Text cannot cut a line off, so this one is Compose's own.
                BasicText(
                    text,
                    Modifier.weight(1f, fill = false),
                    style = RuiTheme.typography.sm.copy(color = RuiTheme.colors.mutedForeground),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { cut = it.hasVisualOverflow },
                )
                if (cut) IconButton(RuiIcons.Info, text, {}, size = ControlSize.Xs)
            }
        }
    if (cut) Tooltip(text) { line() } else line()
}
