package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.setting_unusual_value
import arkascendedservermanager.ui.generated.resources.shared_mark
import arkascendedservermanager.ui.generated.resources.shared_mark_overridden
import arkascendedservermanager.ui.generated.resources.shared_mark_use
import com.rotaros.rui.components.Badge
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Separator
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.RuiTheme
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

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
            Column(Modifier.weight(1f)) {
                Text(label, variant = TextVariant.Small)
                hint?.let { Hint(it) }
                if (LocalSettingWarning.current) {
                    Message(stringResource(Res.string.setting_unusual_value), tone = Tone.Warning)
                }
                LocalClusterMarks.current[label]?.let { ClusterMarkLine(it) }
                LocalSettingReset.current?.let {
                    Button(it.label, it.reset, variant = ButtonVariant.Ghost, size = ControlSize.Xs)
                }
            }
            Column(Modifier.weight(1f).optionSearchFocus(label)) { control() }
        }
        Separator()
    }
}

@Composable
private fun ClusterMarkLine(mark: ClusterMark) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (mark.overridden) {
            Badge(stringResource(Res.string.shared_mark_overridden), tone = Tone.Warning)
            Button(
                stringResource(Res.string.shared_mark_use),
                mark.useCluster,
                variant = ButtonVariant.Ghost,
                size = ControlSize.Xs,
            )
        } else {
            Badge(stringResource(Res.string.shared_mark))
        }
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
