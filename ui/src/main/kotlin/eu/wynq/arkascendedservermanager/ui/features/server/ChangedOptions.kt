package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.settings_changed_only
import arkascendedservermanager.ui.generated.resources.settings_off
import arkascendedservermanager.ui.generated.resources.settings_on
import arkascendedservermanager.ui.generated.resources.settings_reset_default
import arkascendedservermanager.ui.generated.resources.settings_reset_format
import com.rotaros.rui.components.Switch
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.appapi.ServerTabSchemaDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.ui.components.SettingReset
import org.jetbrains.compose.resources.stringResource

internal fun isFieldChanged(
    server: Server,
    field: OptionUiFieldDto,
): Boolean =
    ServerOptionAccess.readValue(server, field.file, field.section, field.field) !=
        ServerOptionAccess.defaultOptionValue(field.file, field.section, field.field)

internal fun changedFieldIds(
    server: Server,
    schemas: List<ServerTabSchemaDto>,
): Set<String> =
    schemas
        .flatMap { schema -> schema.sections.flatMap { it.fields } }
        .filter { isFieldChanged(server, it) }
        .map { it.id }
        .toSet()

/** The schema with only the fields in [ids] and the sections that keep one; all of it when [ids] is null. */
internal fun ServerTabSchemaDto.onlyFields(ids: Set<String>?): ServerTabSchemaDto {
    if (ids == null) return this
    return copy(
        sections =
            sections
                .map { section -> section.copy(fields = section.fields.filter { it.id in ids }) }
                .filter { it.fields.isNotEmpty() },
    )
}

@Composable
internal fun ChangedOnlySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Switch(checked, onCheckedChange, stringResource(Res.string.settings_changed_only), size = ControlSize.Sm)
}

/** Offered only for an option that differs from ARK's default. */
@Composable
internal fun settingReset(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
): SettingReset? {
    if (!isFieldChanged(server, field)) return null
    val default = ServerOptionAccess.defaultOptionValue(field.file, field.section, field.field)
    val shown =
        when (default) {
            is Boolean -> {
                val on = if (field.invertValue) !default else default
                stringResource(if (on) Res.string.settings_on else Res.string.settings_off)
            }
            is Number -> default.toString()
            else -> null
        }
    val label =
        shown?.let { stringResource(Res.string.settings_reset_format, it) }
            ?: stringResource(Res.string.settings_reset_default)
    return SettingReset(label) { writeSchemaField(component, field, default) }
}
