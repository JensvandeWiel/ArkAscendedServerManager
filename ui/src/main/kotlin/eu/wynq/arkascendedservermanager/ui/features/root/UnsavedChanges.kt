package eu.wynq.arkascendedservermanager.ui.features.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.leave_message_format
import arkascendedservermanager.ui.generated.resources.leave_title
import arkascendedservermanager.ui.generated.resources.save_bar_discard
import arkascendedservermanager.ui.generated.resources.save_bar_save
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import org.jetbrains.compose.resources.stringResource

/** A page that holds edits until they are saved, so that leaving it asks first. */
interface UnsavedChanges {
    val unsavedTitle: String
    val canSaveChanges: Boolean

    fun hasUnsavedChanges(): Boolean

    fun saveChanges()

    fun discardChanges()
}

data class LeaveRequest(
    val page: UnsavedChanges? = null,
    val leave: () -> Unit = {},
)

@Composable
internal fun LeaveDialog(component: RootComponent) {
    val request by component.leaveRequest.subscribeAsState()
    val page = request.page ?: return
    val cancel = stringResource(Res.string.action_cancel)
    val discard = stringResource(Res.string.save_bar_discard)
    val save = stringResource(Res.string.save_bar_save)
    Dialog(
        open = true,
        onClose = component::cancelLeave,
        title = stringResource(Res.string.leave_title),
        description = stringResource(Res.string.leave_message_format, page.unsavedTitle),
        actions = {
            Button(discard, component::discardAndLeave, variant = ButtonVariant.Ghost)
            Button(cancel, component::cancelLeave, variant = ButtonVariant.Outline)
            Button(save, component::saveAndLeave, variant = ButtonVariant.Accent, enabled = page.canSaveChanges)
        },
    )
}
