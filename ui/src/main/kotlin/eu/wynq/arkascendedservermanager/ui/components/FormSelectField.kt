package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Select
import com.rotaros.rui.theme.ControlSize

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
    allowNone: Boolean = true,
    compareWith: (current: T?, to: T?) -> Boolean = { current, to -> current == to },
) {
    val values = if (allowNone) listOf<T?>(null) + options else options
    val selected = values.indexOfFirst { compareWith(value, it) }.coerceAtLeast(0)
    // Options go by their position, as none is one of them.
    val choices = values.mapIndexed { index, option -> Option(index, optionLabel(option)) }

    val select: @Composable (Modifier) -> Unit = { selectModifier ->
        Select(
            options = choices,
            value = selected,
            onValueChange = { onValueChange(values[it]) },
            label = label,
            modifier = selectModifier,
            size = ControlSize.Sm,
            hideLabel = true,
            error = fieldError(error, null),
            enabled = enabled,
        )
    }

    SettingRow(label, modifier.optionSearchAnchor(label), hint) { select(Modifier.fillMaxWidth()) }
}
