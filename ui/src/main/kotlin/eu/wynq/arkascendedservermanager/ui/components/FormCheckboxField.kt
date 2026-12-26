@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Orientation
import org.jetbrains.jewel.ui.Outline
import org.jetbrains.jewel.ui.component.Checkbox
import org.jetbrains.jewel.ui.component.Divider
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.Tooltip
import org.jetbrains.jewel.ui.component.styling.LocalGroupHeaderStyle
import org.jetbrains.jewel.ui.typography

@Composable
fun FormCheckboxField(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    smallCheckbox: Boolean = false,
) {
    val spacing = if (smallCheckbox) 2.dp else 6.dp
    val fullContent = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                outline = if (error) Outline.Error else Outline.None,
                enabled = enabled,
                modifier = if (smallCheckbox) Modifier.size(20.dp).offset(x = -2.dp) else Modifier,
            )
            Text(label, style = JewelTheme.typography.labelTextStyle)
        }
    }

    Row(modifier.optionSearchAnchor(label)) {
        if (hint != null) {
            Tooltip(tooltip = {
                Text(hint, style = JewelTheme.typography.labelTextStyle)
            }) {
                fullContent()
            }
        } else {
            fullContent()
        }
    }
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
    val style = LocalGroupHeaderStyle.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormCheckboxField(
            checked = checked,
            onCheckedChange = onCheckedChange,
            label = label,
            hint = hint,
            error = error,
        )

        Divider(
            orientation = Orientation.Horizontal,
            modifier = Modifier.weight(1f),
            color = style.colors.divider,
            thickness = style.metrics.dividerThickness,
            startIndent = style.metrics.indent,
        )
    }
}
