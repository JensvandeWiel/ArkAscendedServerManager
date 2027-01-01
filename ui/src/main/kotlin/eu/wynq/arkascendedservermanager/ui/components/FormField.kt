package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.form_invalid_value
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Switch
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

// rui's Input only takes the old transformation.
@Suppress("DEPRECATION")
private fun transformation(secret: Boolean): VisualTransformation =
    if (secret) PasswordVisualTransformation() else VisualTransformation.None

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
    secret: Boolean = false,
) {
    // The typed text is kept, so that a half-typed or cleared number is not overwritten by the last parsed value.
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (text != value) text = value }

    val input: @Composable (Modifier) -> Unit = { inputModifier ->
        Input(
            value = text,
            onValueChange = {
                text = it
                if (it != value) onValueChange(it)
            },
            label = label ?: hint.orEmpty(),
            modifier = inputModifier,
            size = ControlSize.Sm,
            hideLabel = true,
            transformation = transformation(secret),
            // Beside a label the hint stands on the left, so the error does not repeat it.
            error = fieldError(error, hint.takeIf { label == null }),
            enabled = enabled,
            readOnly = readOnly,
        )
    }

    if (label != null) {
        SettingRow(label, modifier.optionSearchAnchor(label), hint) { input(Modifier.fillMaxWidth()) }
    } else {
        input(modifier.fillMaxWidth())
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
    SettingRow(label, modifier.optionSearchAnchor(label), hint ?: fieldHint) {
        SwitchedControl(enabled, onEnabledChange, label) {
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

    SettingRow(label, modifier.optionSearchAnchor(label), hint) {
        SwitchedControl(
            isChecked,
            { checked -> onValueChange(if (checked) value ?: defaultValue else null) },
            label,
            enabled,
        ) {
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
}

/** A control that only counts while the switch before it is on. */
@Composable
internal fun SwitchedControl(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    enabled: Boolean = true,
    control: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Switch(checked, onCheckedChange, label, hideLabel = true, enabled = enabled, size = ControlSize.Sm)
        Box(Modifier.weight(1f)) { control() }
    }
}
