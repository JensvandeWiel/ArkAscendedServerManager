@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Outline
import org.jetbrains.jewel.ui.component.Checkbox
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField
import org.jetbrains.jewel.ui.component.Tooltip
import org.jetbrains.jewel.ui.typography

enum class LabelPosition {
    Inline,
    Above,
}

@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    labelPosition: LabelPosition = LabelPosition.Above,
) {
    val state = remember { TextFieldState(value) }
    val currentValue = rememberUpdatedState(value)

    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.edit {
                replace(0, length, value)
            }
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect { nextValue ->
                if (nextValue != currentValue.value) {
                    onValueChange(nextValue)
                }
            }
    }

    FormTextField(state, label, modifier, hint, error, readOnly, enabled, labelPosition)
}

@Composable
fun FormNullableTextField(
    value: String?,
    onValueChange: (String?) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    labelPosition: LabelPosition = LabelPosition.Above,
) {
    FormTextField(
        value = value ?: "",
        onValueChange = { nextValue -> onValueChange(nextValue.ifEmpty { null }) },
        label = label,
        modifier = modifier,
        hint = hint,
        error = error,
        readOnly = readOnly,
        enabled = enabled,
        labelPosition = labelPosition,
    )
}

@Composable
fun FormToggleableNullableTextField(
    value: String?,
    onValueChange: (String?) -> Unit,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    fieldHint: String? = null,
    error: Boolean = false,
    readOnly: Boolean = false,
) {
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        FormCheckboxField(
            checked = enabled,
            onCheckedChange = onEnabledChange,
            label = label,
            hint = hint,
            smallCheckbox = true,
        )
        FormNullableTextField(
            value = value,
            onValueChange = onValueChange,
            labelPosition = LabelPosition.Inline,
            label = null,
            hint = fieldHint ?: hint,
            enabled = enabled,
            error = error,
            readOnly = readOnly,
        )
    }
}

@Composable
fun FormOptionalTextField(
    value: String?,
    onValueChange: (String?) -> Unit,
    defaultValue: String,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    labelPosition: LabelPosition = LabelPosition.Above,
    readOnly: Boolean = false,
) {
    val isChecked = value != null
    val effectiveValue = value ?: defaultValue

    val fullContent = @Composable {
        when (labelPosition) {
            LabelPosition.Inline -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            if (checked) {
                                onValueChange(value ?: defaultValue)
                            } else {
                                onValueChange(null)
                            }
                        },
                        outline = if (error) Outline.Error else Outline.None,
                        enabled = enabled,
                    )

                    FormTextField(
                        value = effectiveValue,
                        onValueChange = { nextValue -> onValueChange(nextValue) },
                        label = label,
                        modifier = Modifier.weight(1f),
                        hint = null,
                        error = error,
                        enabled = enabled && isChecked,
                        labelPosition = LabelPosition.Inline,
                        readOnly = readOnly,
                    )
                }
            }

            LabelPosition.Above -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(20.dp).offset(x = -2.dp)) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        onValueChange(value ?: defaultValue)
                                    } else {
                                        onValueChange(null)
                                    }
                                },
                                outline = if (error) Outline.Error else Outline.None,
                                enabled = enabled,
                            )
                        }
                        Text(label, style = JewelTheme.typography.labelTextStyle)
                    }

                    FormTextField(
                        value = effectiveValue,
                        onValueChange = { nextValue -> onValueChange(nextValue) },
                        label = null,
                        modifier = Modifier.fillMaxWidth(),
                        hint = null,
                        error = error,
                        enabled = enabled && isChecked,
                        labelPosition = LabelPosition.Above,
                        readOnly = readOnly,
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
fun FormTextField(
    state: TextFieldState,
    label: String?,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    labelPosition: LabelPosition = LabelPosition.Inline,
) {
    val fullContent = @Composable {
        when (labelPosition) {
            LabelPosition.Inline -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (label != null) {
                        Text(label, style = JewelTheme.typography.labelTextStyle)
                    }
                    TextField(
                        state,
                        Modifier.fillMaxWidth(),
                        outline = if (error) Outline.Error else Outline.None,
                        readOnly = readOnly,
                        enabled = enabled,
                    )
                }
            }

            LabelPosition.Above -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (label != null) {
                        Text(label, style = JewelTheme.typography.labelTextStyle)
                    }
                    TextField(
                        state,
                        Modifier.fillMaxWidth(),
                        outline = if (error) Outline.Error else Outline.None,
                        readOnly = readOnly,
                        enabled = enabled,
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
