package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Select
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.ui.theme.Spacing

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
    val values = if (allowNone) listOf<T?>(null) + options else options
    val selected = values.indexOfFirst { compareWith(value, it) }.coerceAtLeast(0)
    // Options go by their position, as none is one of them.
    val choices = values.mapIndexed { index, option -> Option(index, optionLabel(option)) }

    val select: @Composable (Modifier, Boolean) -> Unit = { selectModifier, hideLabel ->
        Select(
            options = choices,
            value = selected,
            onValueChange = { onValueChange(values[it]) },
            label = label,
            modifier = selectModifier,
            size = ControlSize.Sm,
            hideLabel = hideLabel,
            hint = hint,
            error = fieldError(error, hint),
            enabled = enabled,
        )
    }

    val anchored = modifier.optionSearchAnchor(label).fillMaxWidth()
    if (labelPosition == LabelPosition.Inline) {
        Row(
            anchored,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, scale = TextScale.Sm)
            select(Modifier.weight(1f), true)
        }
    } else {
        select(anchored, false)
    }
}
