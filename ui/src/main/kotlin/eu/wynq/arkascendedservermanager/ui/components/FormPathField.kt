package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_browse
import arkascendedservermanager.ui.generated.resources.form_path_select_directory_title
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.InputGroup
import com.rotaros.rui.icons.RuiIcons
import eu.wynq.arkascendedservermanager.ui.LocalAppWindow
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.dialogs.FileKitDialogParent
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import org.jetbrains.compose.resources.stringResource

/** A folder, chosen with the system's dialog. rui's own picker takes files only. */
@Composable
fun FormPathField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
) {
    val selectDirectoryTitle = stringResource(Res.string.form_path_select_directory_title)
    val picker =
        rememberDirectoryPickerLauncher(
            dialogSettings =
                FileKitDialogSettings(
                    title = selectDirectoryTitle,
                    parent = LocalAppWindow.current?.let { FileKitDialogParent.awt(it) },
                ),
        ) { directory ->
            directory?.absolutePath()?.let(onValueChange)
        }

    InputGroup(
        label = label,
        modifier = modifier.optionSearchAnchor(label).fillMaxWidth(),
        hint = hint,
        error = fieldError(error, hint),
    ) {
        Input(
            value = value,
            onValueChange = {},
            label = label,
            modifier = Modifier.weight(1f),
            enabled = enabled,
            readOnly = true,
        )
        Button(
            text = stringResource(Res.string.action_browse),
            onClick = { picker.launch() },
            icon = RuiIcons.Folder,
            variant = ButtonVariant.Ghost,
            enabled = enabled,
        )
    }
}
