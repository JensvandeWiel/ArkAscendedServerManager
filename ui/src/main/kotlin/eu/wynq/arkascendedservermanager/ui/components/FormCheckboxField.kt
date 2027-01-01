package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Checkbox
import com.rotaros.rui.components.Separator
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.ui.theme.Spacing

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
    Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        label = label,
        modifier = modifier.optionSearchAnchor(label),
        // A table cell has its name in the column header.
        hideLabel = label.isEmpty(),
        hint = hint,
        error = fieldError(error, hint),
        enabled = enabled,
        size = ControlSize.Sm,
    )
}

@Composable
fun CheckboxSectionHeader(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormCheckboxField(
            checked = checked,
            onCheckedChange = onCheckedChange,
            label = label,
            hint = hint,
            error = error,
        )
        Separator(Modifier.weight(1f))
    }
}
