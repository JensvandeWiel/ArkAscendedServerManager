package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Checkbox
import com.rotaros.rui.components.Switch
import com.rotaros.rui.theme.ControlSize

@Composable
fun FormCheckboxField(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    // A table cell has its name in the column header.
    if (label.isEmpty()) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            label = label,
            modifier = modifier,
            hideLabel = true,
            hint = hint,
            error = fieldError(error, hint),
            enabled = enabled,
            size = ControlSize.Sm,
        )
        return
    }
    SettingRow(label, modifier.optionSearchAnchor(label), hint) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            label = label,
            hideLabel = true,
            error = fieldError(error, null),
            enabled = enabled,
            size = ControlSize.Sm,
        )
    }
}

/** The switch that turns a group of settings on. */
@Composable
fun CheckboxSectionHeader(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
) {
    FormCheckboxField(checked, onCheckedChange, label, hint, error, modifier = modifier)
}
