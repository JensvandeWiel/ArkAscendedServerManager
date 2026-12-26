@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Outline
import org.jetbrains.jewel.ui.component.ListComboBox
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.Tooltip
import org.jetbrains.jewel.ui.component.items
import org.jetbrains.jewel.ui.typography

@Composable
fun <T : Any> FormSelectField(
    value: T?,
    onValueChange: (T?) -> Unit,
    options: List<T>,
    optionLabel: (T?) -> String,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    enabled: Boolean = true,
    error: Boolean = false,
    labelPosition: LabelPosition = LabelPosition.Above,
    allowNone: Boolean = true,
    compareWith: (current: T?, to: T?) -> Boolean = { current, to -> current == to },
) {
    val displayOptions = if (allowNone) listOf<T?>(null) + options else options
    val displayLabels = displayOptions.map { optionLabel(it) }
    val selectedIndex = displayOptions.indexOfFirst { compareWith(value, it) }.takeIf { it >= 0 } ?: 0

    val fullContent = @Composable {
        when (labelPosition) {
            LabelPosition.Inline -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(label, style = JewelTheme.typography.labelTextStyle)
                    ListComboBox(
                        items = displayLabels,
                        selectedIndex = selectedIndex,
                        onSelectedItemChange = { index ->
                            if (index >= 0 && index < displayOptions.size) {
                                onValueChange(displayOptions[index])
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        itemKeys = { _, item -> item },
                        outline = if (error) Outline.Error else Outline.None,
                    )
                }
            }
            LabelPosition.Above -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, style = JewelTheme.typography.labelTextStyle)
                    ListComboBox(
                        items = displayLabels,
                        selectedIndex = selectedIndex,
                        onSelectedItemChange = { index ->
                            if (index >= 0 && index < displayOptions.size) {
                                onValueChange(displayOptions[index])
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        itemKeys = { _, item -> item },
                        outline = if (error) Outline.Error else Outline.None,
                    )
                }
            }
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
