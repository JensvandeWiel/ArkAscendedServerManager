@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.appapi.server.readNullableString
import eu.wynq.arkascendedservermanager.appapi.server.readString
import eu.wynq.arkascendedservermanager.ui.components.FormNullableTextField
import eu.wynq.arkascendedservermanager.ui.components.FormOptionalTextField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.FormTextarea
import kotlin.uuid.ExperimentalUuidApi

@Composable
internal fun renderText(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
    error: Boolean,
) {
    FormTextField(
        value = ServerOptionAccess.readString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
        error = error,
    )
}

@Composable
internal fun renderOptionalText(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
    error: Boolean,
) {
    val modelDefault = ServerOptionAccess.defaultOptionValue(field.file, field.section, field.field)
    val defaultVal = optionalTextDefault(field, modelDefault)
    FormOptionalTextField(
        value = ServerOptionAccess.readNullableString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        defaultValue = defaultVal,
        label = field.label,
        hint = field.hint,
        enabled = enabled,
        error = error,
    )
}

@Composable
internal fun renderNullableText(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
    error: Boolean,
) {
    FormNullableTextField(
        value = ServerOptionAccess.readNullableString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
        error = error,
    )
}

@Composable
internal fun renderTextarea(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
    error: Boolean,
) {
    FormTextarea(
        value = ServerOptionAccess.readString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
        error = error,
    )
}

@Composable
internal fun renderStringList(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
    error: Boolean,
) {
    val raw = ServerOptionAccess.readValue(server, field.file, field.section, field.field)
    val current = (raw as? List<*>)?.filterIsInstance<String>().orEmpty()
    FormTextField(
        value = current.joinToString(", "),
        onValueChange = { next -> writeSchemaField(component, field, parseStringList(next)) },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
    )
}
