@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.appapi.server.readBoolean
import eu.wynq.arkascendedservermanager.appapi.server.readInt
import eu.wynq.arkascendedservermanager.appapi.server.readNullableInt
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormOptionalSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormSliderField
import eu.wynq.arkascendedservermanager.ui.components.LabelPosition
import kotlin.uuid.ExperimentalUuidApi

internal fun writeSchemaField(
    component: ServerComponent,
    field: OptionUiFieldDto,
    value: Any?,
) {
    component.updateServer { current ->
        ServerOptionAccess.writeValue(current, field.file, field.section, field.field, value)
    }
}

@Composable
internal fun renderCheckbox(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    val rawValue = ServerOptionAccess.readBoolean(server, field.file, field.section, field.field)
    val checked = if (field.invertValue) !rawValue else rawValue
    FormCheckboxField(
        checked = checked,
        onCheckedChange = { next ->
            writeSchemaField(component, field, if (field.invertValue) !next else next)
        },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
    )
}

@Composable
internal fun renderCheckboxHeader(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    val raw = ServerOptionAccess.readValue(server, field.file, field.section, field.field)
    val error = isFieldInvalid(server, field)
    CheckboxSectionHeader(
        checked = isCheckboxHeaderChecked(field, raw),
        onCheckedChange = { next ->
            writeSchemaField(component, field, nextCheckboxHeaderValue(field, raw, next))
        },
        label = field.label,
        hint = field.hint,
        error = error,
    )
}

@Composable
internal fun renderIntSlider(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    val minVal = field.min?.toInt() ?: DEFAULT_INT_MIN
    val maxVal = field.max?.toInt() ?: DEFAULT_INT_MAX
    FormSliderField(
        value = ServerOptionAccess.readInt(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        valueRange = minVal..maxVal,
        steps = field.steps,
        showManualInput = field.showManualInput,
        allowOutsideRange = field.allowOutsideRange,
        labelPosition = field.toLabelPosition(),
        enabled = enabled,
        error = isFieldInvalid(server, field),
    )
}

@Composable
internal fun renderFloatSlider(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    val minVal = field.min ?: DEFAULT_FLOAT_MIN
    val maxVal = field.max ?: DEFAULT_FLOAT_MAX
    val raw = ServerOptionAccess.readValue(server, field.file, field.section, field.field)
    FormFloatSliderField(
        value = floatSliderValue(field, raw, minVal),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        valueRange = minVal..maxVal,
        steps = field.steps,
        showManualInput = field.showManualInput,
        allowOutsideRange = field.allowOutsideRange,
        labelPosition = field.toLabelPosition(),
        enabled = enabled,
        error = isFieldInvalid(server, field),
    )
}

@Composable
internal fun renderOptionalIntSlider(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    val minVal = field.min?.toInt() ?: DEFAULT_INT_MIN
    val maxVal = field.max?.toInt() ?: DEFAULT_INT_MAX
    val modelDefault = ServerOptionAccess.defaultOptionValue(field.file, field.section, field.field)
    val defaultVal = optionalIntDefault(field, modelDefault, minVal)
    FormOptionalSliderField(
        value = ServerOptionAccess.readNullableInt(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        defaultValue = defaultVal,
        label = field.label,
        hint = field.hint,
        valueRange = minVal..maxVal,
        steps = field.steps,
        showManualInput = field.showManualInput,
        allowOutsideRange = field.allowOutsideRange,
        labelPosition = field.toLabelPosition(),
        enabled = enabled,
        error = isFieldInvalid(server, field),
    )
}

internal fun isFieldInvalid(
    server: Server,
    field: OptionUiFieldDto,
): Boolean = !ServerOptionAccess.validateOption(server, field.file, field.section, field.validator)

private fun OptionUiFieldDto.toLabelPosition(): LabelPosition =
    if (labelPosition.equals("Above", ignoreCase = true)) LabelPosition.Above else LabelPosition.Inline

private const val DEFAULT_INT_MIN = 0
private const val DEFAULT_INT_MAX = 100
private const val DEFAULT_FLOAT_MIN = 0.0f
private const val DEFAULT_FLOAT_MAX = 10.0f
