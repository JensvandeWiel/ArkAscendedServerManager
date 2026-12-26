@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Outline
import org.jetbrains.jewel.ui.component.Checkbox
import org.jetbrains.jewel.ui.component.Slider
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField
import org.jetbrains.jewel.ui.component.Tooltip
import org.jetbrains.jewel.ui.typography
import kotlin.math.pow
import kotlin.math.round

private fun Float.round(decimals: Int): Float {
    val factor = 10.0f.pow(decimals)
    return round(this * factor) / factor
}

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
    labelPosition: LabelPosition = LabelPosition.Inline,
    showManualInput: Boolean = false,
    allowOutsideRange: Boolean = false,
    steps: Int = 0,
) {
    require(!valueRange.isEmpty()) { "valueRange must not be empty" }

    val minValue = valueRange.first
    val maxValue = valueRange.last
    val clampedValue = value.coerceIn(minValue, maxValue)
    val manualValue = if (allowOutsideRange) value else clampedValue
    var isSliderDragging by remember { mutableStateOf(false) }
    val sliderValue = remember { mutableFloatStateOf(clampedValue.toFloat()) }

    val inputState = remember { TextFieldState(manualValue.toString()) }
    val currentValue = rememberUpdatedState(manualValue)
    val onValueChangeState = rememberUpdatedState(onValueChange)

    LaunchedEffect(clampedValue, isSliderDragging) {
        if (!isSliderDragging) {
            val targetValue = clampedValue.toFloat()
            if (sliderValue.floatValue != targetValue) {
                sliderValue.floatValue = targetValue
            }
        }
    }

    LaunchedEffect(manualValue) {
        val normalizedText = manualValue.toString()
        if (inputState.text.toString() != normalizedText) {
            inputState.edit {
                replace(0, length, normalizedText)
            }
        }
    }

    LaunchedEffect(inputState, minValue, maxValue, allowOutsideRange) {
        snapshotFlow { inputState.text.toString() }
            .drop(1)
            .collect { nextText ->
                val parsed = nextText.toIntOrNull() ?: return@collect
                val nextValue = if (allowOutsideRange) parsed else parsed.coerceIn(minValue, maxValue)
                if (nextValue != currentValue.value) {
                    onValueChangeState.value(nextValue)
                }
            }
    }

    val sliderContent = @Composable {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = sliderValue.floatValue,
                onValueChange = { next ->
                    isSliderDragging = true
                    sliderValue.floatValue = next.coerceIn(minValue.toFloat(), maxValue.toFloat())

                    val safeSliderValue = sliderValue.floatValue
                    val roundedValue =
                        when {
                            !safeSliderValue.isFinite() -> minValue
                            safeSliderValue >= Int.MAX_VALUE.toFloat() -> Int.MAX_VALUE
                            safeSliderValue <= Int.MIN_VALUE.toFloat() -> Int.MIN_VALUE
                            safeSliderValue >= 0f -> (safeSliderValue + 0.5f).toInt()
                            else -> (safeSliderValue - 0.5f).toInt()
                        }
                    val nextValue =
                        when {
                            roundedValue < minValue -> minValue
                            roundedValue > maxValue -> maxValue
                            else -> roundedValue
                        }
                    if (nextValue != currentValue.value) {
                        onValueChangeState.value(nextValue)
                    }
                },
                onValueChangeFinished = {
                    isSliderDragging = false
                    sliderValue.floatValue = clampedValue.toFloat()
                },
                valueRange = minValue.toFloat()..maxValue.toFloat(),
                steps = steps,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )

            if (showManualInput) {
                TextField(
                    state = inputState,
                    modifier = Modifier.widthIn(min = 56.dp, max = 96.dp),
                    outline = if (error) Outline.Error else Outline.None,
                    readOnly = !enabled,
                    enabled = enabled,
                )
            }
        }
    }

    val fullContent = @Composable {
        when (labelPosition) {
            LabelPosition.Inline -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (label.isNullOrEmpty().not()) {
                        Text(label, style = JewelTheme.typography.labelTextStyle)
                    }
                    sliderContent()
                }
            }

            LabelPosition.Above -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (label.isNullOrEmpty().not()) {
                        Text(label, style = JewelTheme.typography.labelTextStyle)
                    }
                    sliderContent()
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
    labelPosition: LabelPosition = LabelPosition.Inline,
    showManualInput: Boolean = false,
    allowOutsideRange: Boolean = false,
    steps: Int = 0,
) {
    require(!valueRange.isEmpty()) { "valueRange must not be empty" }

    val minValue = valueRange.first
    val maxValue = valueRange.last
    val normalizedDefaultValue = if (allowOutsideRange) defaultValue else defaultValue.coerceIn(minValue, maxValue)
    val isChecked = value != null
    val effectiveValue = value ?: normalizedDefaultValue

    val fullContent = @Composable {
        when (labelPosition) {
            LabelPosition.Inline -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            if (checked) {
                                onValueChange(value ?: normalizedDefaultValue)
                            } else {
                                onValueChange(null)
                            }
                        },
                        outline = if (error) Outline.Error else Outline.None,
                        enabled = enabled,
                    )

                    FormSliderField(
                        value = effectiveValue,
                        onValueChange = { nextValue -> onValueChange(nextValue) },
                        label = label,
                        valueRange = valueRange,
                        modifier = Modifier.weight(1f),
                        hint = null,
                        error = error,
                        enabled = enabled && isChecked,
                        labelPosition = LabelPosition.Inline,
                        showManualInput = showManualInput,
                        allowOutsideRange = allowOutsideRange,
                        steps = steps,
                    )
                }
            }

            LabelPosition.Above -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    onValueChange(value ?: normalizedDefaultValue)
                                } else {
                                    onValueChange(null)
                                }
                            },
                            outline = if (error) Outline.Error else Outline.None,
                            enabled = enabled,
                        )
                        Text(label, style = JewelTheme.typography.labelTextStyle)
                    }

                    FormSliderField(
                        value = effectiveValue,
                        onValueChange = { nextValue -> onValueChange(nextValue) },
                        label = "",
                        valueRange = valueRange,
                        modifier = Modifier.fillMaxWidth(),
                        hint = null,
                        error = error,
                        enabled = enabled && isChecked,
                        labelPosition = LabelPosition.Above,
                        showManualInput = showManualInput,
                        allowOutsideRange = allowOutsideRange,
                        steps = steps,
                    )
                }
            }
        }
    }

    Row(modifier) {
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
fun FormFloatSliderField(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    labelPosition: LabelPosition = LabelPosition.Inline,
    showManualInput: Boolean = false,
    allowOutsideRange: Boolean = false,
    steps: Int = 0,
    decimals: Int = 2,
) {
    require(!valueRange.isEmpty()) { "valueRange must not be empty" }

    val minValue = valueRange.start
    val maxValue = valueRange.endInclusive
    val clampedValue = value.coerceIn(minValue, maxValue)
    val manualValue = if (allowOutsideRange) value else clampedValue
    var isSliderDragging by remember { mutableStateOf(false) }
    val sliderValue = remember { mutableFloatStateOf(clampedValue) }

    val inputState = remember { TextFieldState(manualValue.toString()) }
    val currentValue = rememberUpdatedState(manualValue)
    val onValueChangeState = rememberUpdatedState(onValueChange)

    LaunchedEffect(clampedValue, isSliderDragging) {
        if (!isSliderDragging) {
            if (sliderValue.floatValue != clampedValue) {
                sliderValue.floatValue = clampedValue
            }
        }
    }

    LaunchedEffect(manualValue) {
        val normalizedText = manualValue.toString()
        val currentText = inputState.text.toString()
        val currentParsed = currentText.toFloatOrNull()
        if (currentParsed != manualValue) {
            inputState.edit {
                replace(0, length, normalizedText)
            }
        }
    }

    LaunchedEffect(inputState, minValue, maxValue, allowOutsideRange) {
        snapshotFlow { inputState.text.toString() }
            .drop(1)
            .collect { nextText ->
                val parsed = nextText.toFloatOrNull() ?: return@collect
                val nextValue = if (allowOutsideRange) parsed else parsed.coerceIn(minValue, maxValue)
                if (nextValue != currentValue.value) {
                    onValueChangeState.value(nextValue)
                }
            }
    }

    val sliderContent = @Composable {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = sliderValue.floatValue,
                onValueChange = { next ->
                    isSliderDragging = true
                    val rounded = next.coerceIn(minValue, maxValue).round(decimals)
                    sliderValue.floatValue = rounded

                    if (rounded != currentValue.value) {
                        onValueChangeState.value(rounded)
                    }
                },
                onValueChangeFinished = {
                    isSliderDragging = false
                    sliderValue.floatValue = clampedValue
                },
                valueRange = minValue..maxValue,
                steps = steps,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )

            if (showManualInput) {
                TextField(
                    state = inputState,
                    modifier = Modifier.widthIn(min = 56.dp, max = 96.dp),
                    outline = if (error) Outline.Error else Outline.None,
                    readOnly = !enabled,
                    enabled = enabled,
                )
            }
        }
    }

    val fullContent = @Composable {
        when (labelPosition) {
            LabelPosition.Inline -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = JewelTheme.typography.labelTextStyle)
                    sliderContent()
                }
            }

            LabelPosition.Above -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, style = JewelTheme.typography.labelTextStyle)
                    sliderContent()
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
