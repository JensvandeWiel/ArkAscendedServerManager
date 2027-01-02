package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.save_bar_discard
import arkascendedservermanager.ui.generated.resources.save_bar_review
import arkascendedservermanager.ui.generated.resources.save_bar_save
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import org.jetbrains.compose.resources.stringResource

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
    val save = stringResource(Res.string.save_bar_save)
    val discard = stringResource(Res.string.save_bar_discard)
    val review = stringResource(Res.string.save_bar_review)
    Alert(
        title = label,
        modifier = modifier,
        description = problem,
        tone = Tone.Warning,
        actions = {
            Button(save, onSave, variant = ButtonVariant.Accent, size = ControlSize.Sm, enabled = canSave)
            ButtonGroup(discard, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
                Button(discard, onDiscard)
                onReview?.let { Button(review, it) }
            }
        },
    )
}
