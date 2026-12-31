package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Slider
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import kotlin.math.pow
import kotlin.math.round

private const val MANUAL_INPUT_WIDTH = 7f
private const val DECIMAL_BASE = 10f
private const val LABEL_ROW = 1.5f

private val manualInputWidth: Dp @Composable get() = rem(MANUAL_INPUT_WIDTH)
private val labelRow: Dp @Composable get() = rem(LABEL_ROW)

@Composable
fun FormSliderField(
    value: Int,
    onValueChange: (Int) -> Unit,
    label: String?,
    valueRange: IntRange,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    showManualInput: Boolean = false,
    allowOutsideRange: Boolean = false,
    steps: Int = 0,
) {
    require(!valueRange.isEmpty()) { "valueRange must not be empty" }
    val shown = if (allowOutsideRange) value else value.coerceIn(valueRange)

    SliderRow(
        position = value.coerceIn(valueRange).toDouble(),
        onPositionChange = { next ->
            val rounded = round(next).toInt().coerceIn(valueRange)
            if (rounded != shown) onValueChange(rounded)
        },
        shown = shown.toString(),
        parse = { text ->
            text.toIntOrNull()?.let { if (allowOutsideRange) it else it.coerceIn(valueRange) }?.let {
                if (it != shown) onValueChange(it)
            }
        },
        matches = { text -> text.toIntOrNull() == shown },
        label = label,
        hint = hint,
        error = error,
        enabled = enabled,
        showManualInput = showManualInput,
        min = valueRange.first.toDouble(),
        max = valueRange.last.toDouble(),
        step = if (steps > 0) (valueRange.last - valueRange.first).toDouble() / (steps + 1) else 1.0,
        modifier = modifier.optionSearchAnchor(label),
    )
}

@Composable
fun FormFloatSliderField(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    showManualInput: Boolean = false,
    allowOutsideRange: Boolean = false,
    steps: Int = 0,
    decimals: Int = 2,
) {
    require(!valueRange.isEmpty()) { "valueRange must not be empty" }
    val shown = if (allowOutsideRange) value else value.coerceIn(valueRange)
    val factor = DECIMAL_BASE.pow(decimals)
    val span = valueRange.endInclusive - valueRange.start

    SliderRow(
        position = value.coerceIn(valueRange).toDouble(),
        onPositionChange = { next ->
            val rounded = (round(next.toFloat() * factor) / factor).coerceIn(valueRange)
            if (rounded != shown) onValueChange(rounded)
        },
        shown = shown.toString(),
        parse = { text ->
            text.toFloatOrNull()?.let { if (allowOutsideRange) it else it.coerceIn(valueRange) }?.let {
                if (it != shown) onValueChange(it)
            }
        },
        matches = { text -> text.toFloatOrNull() == shown },
        label = label,
        hint = hint,
        error = error,
        enabled = enabled,
        showManualInput = showManualInput,
        min = valueRange.start.toDouble(),
        max = valueRange.endInclusive.toDouble(),
        step = if (steps > 0) span.toDouble() / (steps + 1) else 1.0 / factor,
        modifier = modifier.optionSearchAnchor(label),
    )
}

@Composable
fun FormOptionalSliderField(
    value: Int?,
    onValueChange: (Int?) -> Unit,
    defaultValue: Int,
    label: String,
    valueRange: IntRange,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    showManualInput: Boolean = false,
    allowOutsideRange: Boolean = false,
    steps: Int = 0,
) {
    require(!valueRange.isEmpty()) { "valueRange must not be empty" }
    val fallback = if (allowOutsideRange) defaultValue else defaultValue.coerceIn(valueRange)

    Column(modifier.optionSearchAnchor(label), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        FormCheckboxField(
            checked = value != null,
            onCheckedChange = { checked -> onValueChange(if (checked) value ?: fallback else null) },
            label = label,
            error = error,
            enabled = enabled,
        )
        FormSliderField(
            value = value ?: fallback,
            onValueChange = onValueChange,
            label = null,
            valueRange = valueRange,
            hint = hint,
            error = error,
            enabled = enabled && value != null,
            showManualInput = showManualInput,
            allowOutsideRange = allowOutsideRange,
            steps = steps,
        )
    }
}

/** rui's slider, with a field beside it that can also take values the slider cannot reach. */
@Composable
private fun SliderRow(
    position: Double,
    onPositionChange: (Double) -> Unit,
    shown: String,
    parse: (String) -> Unit,
    matches: (String) -> Boolean,
    label: String?,
    hint: String?,
    error: Boolean,
    enabled: Boolean,
    showManualInput: Boolean,
    min: Double,
    max: Double,
    step: Double,
    modifier: Modifier,
) {
    val name = label ?: hint.orEmpty()
    // The typed text is kept, so that a half-typed number is not overwritten by the last parsed value.
    var text by remember { mutableStateOf(shown) }
    LaunchedEffect(shown) { if (!matches(text)) text = shown }

    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.Top,
    ) {
        Slider(
            value = position,
            onValueChange = onPositionChange,
            label = name,
            modifier = Modifier.weight(1f),
            hideLabel = label.isNullOrEmpty(),
            hint = hint,
            error = fieldError(error, hint),
            enabled = enabled,
            min = min,
            max = max,
            step = step,
            format = { shown },
        )
        if (showManualInput) {
            Input(
                value = text,
                onValueChange = {
                    text = it
                    parse(it)
                },
                label = name,
                // Level with the track, whatever the length of the hint under it.
                modifier =
                    Modifier
                        .padding(
                            top = if (label.isNullOrEmpty()) Spacing.extraSmall else labelRow,
                        ).width(manualInputWidth),
                size = ControlSize.Sm,
                hideLabel = true,
                enabled = enabled,
            )
        }
    }
}
