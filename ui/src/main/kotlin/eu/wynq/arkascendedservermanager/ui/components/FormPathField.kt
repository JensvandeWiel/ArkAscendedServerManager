package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_browse
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.InputGroup
import com.rotaros.rui.components.rememberFolderPicker
import com.rotaros.rui.icons.RuiIcons
import org.jetbrains.compose.resources.stringResource

/** A folder, chosen with the system's dialog. */
@Composable
fun FormPathField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    hideLabel: Boolean = false,
) {
    val pick = rememberFolderPicker(onValueChange)

    InputGroup(
        label = label,
        hideLabel = hideLabel,
        modifier = modifier.optionSearchAnchor(label).fillMaxWidth(),
        hint = hint,
        error = fieldError(error, hint),
    ) {
        Input(
            value = value,
            onValueChange = {},
            label = label,
            hideLabel = hideLabel,
            modifier = Modifier.weight(1f),
            enabled = enabled,
            readOnly = true,
        )
        Button(
            text = stringResource(Res.string.action_browse),
            onClick = pick,
            icon = RuiIcons.Folder,
            variant = ButtonVariant.Ghost,
            enabled = enabled,
        )
    }
}
