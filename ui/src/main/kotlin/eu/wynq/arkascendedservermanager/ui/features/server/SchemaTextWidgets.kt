@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.core.server.readNullableString
import eu.wynq.arkascendedservermanager.core.server.readString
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
) {
    FormTextField(
        value = ServerOptionAccess.readString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
        error = !ServerOptionAccess.validateOption(server, field.file, field.section, field.validator),
    )
}

@Composable
internal fun renderOptionalText(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    val defaultVal =
        ServerOptionAccess.defaultOptionValue(field.file, field.section, field.field) as? String
            ?: field.defaultValue.orEmpty()
    FormOptionalTextField(
        value = ServerOptionAccess.readNullableString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        defaultValue = defaultVal,
        label = field.label,
        hint = field.hint,
        enabled = enabled,
        error = !ServerOptionAccess.validateOption(server, field.file, field.section, field.validator),
    )
}

@Composable
internal fun renderNullableText(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    FormNullableTextField(
        value = ServerOptionAccess.readNullableString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
        error = !ServerOptionAccess.validateOption(server, field.file, field.section, field.validator),
    )
}

@Composable
internal fun renderTextarea(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    FormTextarea(
        value = ServerOptionAccess.readString(server, field.file, field.section, field.field),
        onValueChange = { next -> writeSchemaField(component, field, next) },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
    )
}

@Composable
internal fun renderStringList(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
) {
    @Suppress("UNCHECKED_CAST")
    val current =
        ServerOptionAccess.readValue(server, field.file, field.section, field.field) as? List<String> ?: emptyList()
    FormTextField(
        value = current.joinToString(", "),
        onValueChange = { next ->
            val parsed =
                next
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it.all(Char::isDigit) }
            writeSchemaField(component, field, parsed)
        },
        label = field.label,
        hint = field.hint,
        enabled = enabled,
    )
}
