package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.save_bar_discard
import arkascendedservermanager.ui.generated.resources.save_bar_review
import arkascendedservermanager.ui.generated.resources.save_bar_save
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.Radius
import com.rotaros.rui.theme.RuiTheme
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val TINT = 0.16f

/** Stands under a page while it has changes that are not saved. */
@Composable
fun SaveBar(
    label: String,
    canSave: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
    problem: String? = null,
    onReview: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(RuiTheme.colors.accent.copy(alpha = TINT), Radius.md)
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, scale = TextScale.Sm)
        Box(Modifier.weight(1f)) {
            problem?.let { Message(it, tone = Tone.Error) }
        }
        onReview?.let {
            Button(stringResource(Res.string.save_bar_review), it, variant = ButtonVariant.Ghost, size = ControlSize.Sm)
        }
        Button(
            stringResource(Res.string.save_bar_discard),
            onDiscard,
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
        )
        Button(
            stringResource(Res.string.save_bar_save),
            onSave,
            variant = ButtonVariant.Accent,
            size = ControlSize.Sm,
            enabled = canSave,
        )
    }
}
