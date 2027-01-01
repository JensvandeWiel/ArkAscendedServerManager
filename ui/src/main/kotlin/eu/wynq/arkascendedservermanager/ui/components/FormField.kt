package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.form_invalid_value
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

enum class LabelPosition {
    Inline,
    Above,
}

/** rui shows an error in place of the hint, so the hint doubles as the message where there is one. */
@Composable
internal fun fieldError(
    error: Boolean,
    hint: String?,
): String? = if (error) hint ?: stringResource(Res.string.form_invalid_value) else null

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
    // The typed text is kept, so that a half-typed or cleared number is not overwritten by the last parsed value.
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (text != value) text = value }

    val input: @Composable (Modifier, Boolean) -> Unit = { inputModifier, hideLabel ->
        Input(
            value = text,
            onValueChange = {
                text = it
                if (it != value) onValueChange(it)
            },
            label = label ?: hint.orEmpty(),
            modifier = inputModifier,
            size = ControlSize.Sm,
            hideLabel = hideLabel,
            hint = hint,
            error = fieldError(error, hint),
            enabled = enabled,
            readOnly = readOnly,
        )
    }

    val anchored = modifier.optionSearchAnchor(label)
    if (label != null && labelPosition == LabelPosition.Inline) {
        Row(
            anchored,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, scale = TextScale.Sm)
            input(Modifier.weight(1f), true)
        }
    } else {
        input(anchored.fillMaxWidth(), label == null)
    }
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        FormCheckboxField(
            checked = enabled,
            onCheckedChange = onEnabledChange,
            label = label,
            hint = hint,
        )
        FormNullableTextField(
            value = value,
            onValueChange = onValueChange,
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
    readOnly: Boolean = false,
) {
    val isChecked = value != null

    Column(modifier.optionSearchAnchor(label), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        FormCheckboxField(
            checked = isChecked,
            onCheckedChange = { checked -> onValueChange(if (checked) value ?: defaultValue else null) },
            label = label,
            error = error,
            enabled = enabled,
        )
        FormTextField(
            value = value ?: defaultValue,
            onValueChange = onValueChange,
            label = null,
            hint = hint,
            error = error,
            enabled = enabled && isChecked,
            readOnly = readOnly,
        )
    }
}
