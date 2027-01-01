package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.delete_server_confirm
import com.rotaros.rui.components.AlertDialog
import org.jetbrains.compose.resources.stringResource

/** Asks before something is deleted; the button says what it does. */
@Composable
fun ConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String,
    message: String,
    confirmLabel: String = stringResource(Res.string.delete_server_confirm),
) {
    AlertDialog(
        open = true,
        title = title,
        description = message,
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
        onCancel = onDismiss,
        cancelLabel = stringResource(Res.string.action_cancel),
        danger = true,
    )
}
