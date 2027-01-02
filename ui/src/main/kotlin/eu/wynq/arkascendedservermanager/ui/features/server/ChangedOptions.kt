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
import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.Setting
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.SettingReset
import org.jetbrains.compose.resources.stringResource

internal fun changedFields(
    server: Server,
    pages: List<CategorySettings>,
): Set<Field> =
    pages
        .flatMap { page -> page.sections.flatMap { it.fields } }
        .filter { it.setting.isChanged(server) }
        .toSet()

/** The page with only the fields in [shown] and the sections that keep one; all of it when [shown] is null. */
internal fun CategorySettings.only(shown: Set<Field>?): CategorySettings {
    if (shown == null) return this
    return copy(
        sections =
            sections
                .map { section -> section.copy(fields = section.fields.filter { it in shown }) }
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
    field: Field,
): SettingReset? {
    if (!field.setting.isChanged(server)) return null
    val shown =
        when (val default = field.setting.default) {
            is Boolean -> {
                val on = default != ((field as? Field.Toggle)?.inverted == true)
                stringResource(if (on) Res.string.settings_on else Res.string.settings_off)
            }
            is Number -> default.toString()
            else -> null
        }
    val label =
        shown?.let { stringResource(Res.string.settings_reset_format, it) }
            ?: stringResource(Res.string.settings_reset_default)
    return SettingReset(label) { component.reset(field.setting) }
}

private fun <V> ServerComponent.reset(setting: Setting<V>) = change(setting, setting.default)
