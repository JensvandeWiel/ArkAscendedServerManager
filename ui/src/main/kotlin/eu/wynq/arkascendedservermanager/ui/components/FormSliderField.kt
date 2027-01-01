package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Slider
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import kotlin.math.pow
import kotlin.math.round

private const val MANUAL_INPUT_WIDTH = 7f
private const val DECIMAL_BASE = 10f

private val manualInputWidth: Dp @Composable get() = rem(MANUAL_INPUT_WIDTH)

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
    name: String = hint.orEmpty(),
) {
    require(!valueRange.isEmpty()) { "valueRange must not be empty" }
    val shown = if (allowOutsideRange) value else value.coerceIn(valueRange)
    if (label != null) {
        SettingRow(label, modifier.optionSearchAnchor(label), hint) {
            FormSliderField(
                value = value,
                onValueChange = onValueChange,
                label = null,
                valueRange = valueRange,
                error = error,
                enabled = enabled,
                showManualInput = showManualInput,
                allowOutsideRange = allowOutsideRange,
                steps = steps,
                name = label,
            )
        }
        return
    }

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
        name = name,
        hint = hint,
        error = error,
        enabled = enabled,
        showManualInput = showManualInput,
        min = valueRange.first.toDouble(),
        max = valueRange.last.toDouble(),
        step = if (steps > 0) (valueRange.last - valueRange.first).toDouble() / (steps + 1) else 1.0,
        modifier = modifier,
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

    SettingRow(label, modifier.optionSearchAnchor(label), hint) {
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
            name = label,
            hint = null,
            error = error,
            enabled = enabled,
            showManualInput = showManualInput,
            min = valueRange.start.toDouble(),
            max = valueRange.endInclusive.toDouble(),
            step = if (steps > 0) span.toDouble() / (steps + 1) else 1.0 / factor,
            modifier = Modifier,
        )
    }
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

    SettingRow(label, modifier.optionSearchAnchor(label), hint) {
        SwitchedControl(
            value != null,
            { checked -> onValueChange(if (checked) value ?: fallback else null) },
            label,
            enabled,
        ) {
            FormSliderField(
                value = value ?: fallback,
                onValueChange = onValueChange,
                label = null,
                valueRange = valueRange,
                error = error,
                enabled = enabled && value != null,
                showManualInput = showManualInput,
                allowOutsideRange = allowOutsideRange,
                steps = steps,
                name = label,
            )
        }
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
    name: String,
    hint: String?,
    error: Boolean,
    enabled: Boolean,
    showManualInput: Boolean,
    min: Double,
    max: Double,
    step: Double,
    modifier: Modifier,
) {
    // The typed text is kept, so that a half-typed number is not overwritten by the last parsed value.
    var text by remember { mutableStateOf(shown) }
    LaunchedEffect(shown) { if (!matches(text)) text = shown }

    Slider(
        value = position,
        onValueChange = onPositionChange,
        label = name,
        modifier = modifier.fillMaxWidth(),
        hideLabel = true,
        error = fieldError(error, hint),
        enabled = enabled,
        min = min,
        max = max,
        step = step,
        // rui always shows a readout; the field beside the slider is it.
        format = { if (showManualInput) "" else shown },
        size = ControlSize.Sm,
        end =
            if (showManualInput) {
                {
                    Input(
                        value = text,
                        onValueChange = {
                            text = it
                            parse(it)
                        },
                        label = name,
                        modifier = Modifier.width(manualInputWidth),
                        size = ControlSize.Sm,
                        hideLabel = true,
                        enabled = enabled,
                    )
                }
            } else {
                null
            },
    )
}
