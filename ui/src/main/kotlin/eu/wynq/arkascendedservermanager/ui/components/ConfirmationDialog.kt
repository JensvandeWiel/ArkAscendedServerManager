package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.action_confirm
import com.rotaros.rui.components.AlertDialog
import org.jetbrains.compose.resources.stringResource

/** Asks before something is deleted. */
@Composable
fun ConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String,
    message: String,
) {
    AlertDialog(
        open = true,
        title = title,
        description = message,
        confirmLabel = stringResource(Res.string.action_confirm),
        onConfirm = onConfirm,
        onCancel = onDismiss,
        cancelLabel = stringResource(Res.string.action_cancel),
        danger = true,
    )
}
