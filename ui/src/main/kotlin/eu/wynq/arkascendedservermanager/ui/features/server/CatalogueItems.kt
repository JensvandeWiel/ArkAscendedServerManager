package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.power_events_hint
import arkascendedservermanager.ui.generated.resources.power_events_label
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.ToggleGroup
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.Setting
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormOptionalSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormOptionalTextField
import eu.wynq.arkascendedservermanager.ui.components.FormSelectField
import eu.wynq.arkascendedservermanager.ui.components.FormSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.FormTextarea
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchGroup
import eu.wynq.arkascendedservermanager.ui.components.LocalSettingReset
import eu.wynq.arkascendedservermanager.ui.components.SettingRow
import eu.wynq.arkascendedservermanager.ui.components.Validated
import eu.wynq.arkascendedservermanager.ui.components.optionHeaderText
import eu.wynq.arkascendedservermanager.ui.components.optionRow
import eu.wynq.arkascendedservermanager.ui.components.searchKey
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import org.jetbrains.compose.resources.stringResource

/** Power states that can be reported. */
internal val powerEventStates: List<PowerState> = PowerState.entries.filter { it != PowerState.Unknown }

/** Names one field in lists; two fields may edit the same setting. */
private val Field.itemKey get() = "${this::class.simpleName}:${setting.key}"

/** The items of one page of the catalogue. */
internal fun LazyListScope.settingItems(
    component: ServerComponent,
    server: Server,
    page: CategorySettings,
) {
    page.sections.forEach { section ->
        section.header?.let { optionHeaderText(it, key = "${page.category}:${section.id}") }
        section.fields.forEach { field ->
            when (field) {
                is Field.Stats -> statItems(component, server, field)
                else ->
                    optionRow(key = field.itemKey, contentType = field::class.simpleName.orEmpty()) {
                        CompositionLocalProvider(LocalSettingReset provides settingReset(component, server, field)) {
                            Validated(field.setting.property) { error -> SettingField(component, server, field, error) }
                        }
                    }
            }
        }
    }
}

/** How many items [settingItems] emits, mirroring [settingSearchIndex]. */
internal fun settingItemCount(page: CategorySettings): Int =
    page.sections.sumOf { section ->
        (if (section.header != null) 1 else 0) +
            section.fields.sumOf { field -> if (field is Field.Stats) 1 + field.stats.size else 1 }
    }

/** Maps each searchable option to its item position, mirroring the items emitted above. */
internal fun settingSearchIndex(
    page: CategorySettings,
    stateLabels: Map<PowerState, String>,
): Map<String, Int> =
    buildMap {
        var index = 0
        page.sections.forEach { section ->
            if (section.header != null) index++
            section.fields.forEach { field ->
                if (field is Field.PowerEvents) {
                    // One row holds them all; each state can still be searched for.
                    powerEventStates.forEach { state ->
                        putIfAbsent(searchKey(field.label.format(stateLabels[state])), index)
                    }
                    index++
                } else {
                    putIfAbsent(searchKey(field.label), index++)
                    if (field is Field.Stats) {
                        field.stats.forEach { putIfAbsent(searchKey(it.label, field.setting.key), index++) }
                    }
                }
            }
        }
    }

internal fun <V> ServerComponent.change(
    setting: Setting<V>,
    value: V,
) = updateServer { setting.set(it, value) }

@Composable
private fun SettingField(
    component: ServerComponent,
    server: Server,
    field: Field,
    error: Boolean,
) {
    val enabled = field.enabledWhen?.invoke(server) ?: true
    when (field) {
        is Field.Toggle ->
            FormCheckboxField(
                checked = field.setting.get(server) != field.inverted,
                onCheckedChange = { component.change(field.setting, it != field.inverted) },
                label = field.label,
                hint = field.hint,
                error = error,
                enabled = enabled,
            )
        is Field.IntSlider ->
            FormSliderField(
                value = field.setting.get(server),
                onValueChange = { component.change(field.setting, it) },
                label = field.label,
                hint = field.hint,
                valueRange = field.min..field.max,
                steps = field.steps,
                showManualInput = field.manualInput,
                allowOutsideRange = field.outsideRange,
                enabled = enabled,
                error = error,
            )
        is Field.FloatSlider ->
            FormFloatSliderField(
                value = field.setting.get(server),
                onValueChange = { component.change(field.setting, it) },
                label = field.label,
                hint = field.hint,
                valueRange = field.min..field.max,
                steps = field.steps,
                showManualInput = field.manualInput,
                allowOutsideRange = field.outsideRange,
                enabled = enabled,
                error = error,
            )
        else -> UnsettableField(component, server, field, enabled, error)
    }
}

/** The fields of values that can be left out. */
@Composable
private fun UnsettableField(
    component: ServerComponent,
    server: Server,
    field: Field,
    enabled: Boolean,
    error: Boolean,
) {
    when (field) {
        is Field.UnsetSwitch ->
            CheckboxSectionHeader(
                checked = field.setting.get(server) != null,
                onCheckedChange = { component.change(field.setting, if (it) field.turnedOnAs else null) },
                label = field.label,
                hint = field.hint,
                error = error,
            )
        is Field.UnsetSlider ->
            FormFloatSliderField(
                value = field.setting.get(server) ?: field.turnedOnAs,
                onValueChange = { component.change(field.setting, it) },
                label = field.label,
                hint = field.hint,
                valueRange = field.min..field.max,
                showManualInput = field.manualInput,
                allowOutsideRange = field.outsideRange,
                enabled = enabled,
                error = error,
            )
        is Field.OptionalInt ->
            FormOptionalSliderField(
                value = field.setting.get(server),
                onValueChange = { component.change(field.setting, it) },
                defaultValue = field.turnedOnAs,
                label = field.label,
                hint = field.hint,
                valueRange = field.min..field.max,
                showManualInput = field.manualInput,
                allowOutsideRange = field.outsideRange,
                enabled = enabled,
                error = error,
            )
        else -> TextualField(component, server, field, enabled, error)
    }
}

@Composable
private fun TextualField(
    component: ServerComponent,
    server: Server,
    field: Field,
    enabled: Boolean,
    error: Boolean,
) {
    when (field) {
        is Field.Text ->
            TextEntry(field, field.setting.get(server).orEmpty(), field.multiline, enabled, error) {
                val typed = if (field.trimmed) it.trim() else it
                component.change(field.setting, typed.ifEmpty { null })
            }
        is Field.PlainText ->
            TextEntry(field, field.setting.get(server), field.multiline, enabled, error) {
                component.change(field.setting, it)
            }
        is Field.Choice ->
            FormSelectField(
                value = field.setting.get(server),
                onValueChange = { component.change(field.setting, it) },
                options = field.options,
                optionLabel = { it.orEmpty() },
                label = field.label,
                hint = field.hint,
                enabled = enabled,
                error = error,
            )
        is Field.OptionalText ->
            FormOptionalTextField(
                value = field.setting.get(server),
                onValueChange = { component.change(field.setting, it) },
                defaultValue = field.turnedOnAs,
                label = field.label,
                hint = field.hint,
                enabled = enabled,
                error = error,
            )
        is Field.IdList ->
            FormTextField(
                value = field.setting.get(server).joinToString(", "),
                onValueChange = { component.change(field.setting, parseIds(it)) },
                label = field.label,
                hint = field.hint,
                enabled = enabled,
                error = error,
            )
        is Field.PowerEvents -> PowerEventRow(component, server, field, enabled)
        else -> error("${field::class.simpleName} is not drawn as a single row")
    }
}

@Composable
private fun TextEntry(
    field: Field,
    value: String,
    multiline: Boolean,
    enabled: Boolean,
    error: Boolean,
    onChange: (String) -> Unit,
) {
    if (multiline) {
        FormTextarea(value, onChange, label = field.label, hint = field.hint, enabled = enabled, error = error)
    } else {
        FormTextField(value, onChange, label = field.label, hint = field.hint, enabled = enabled, error = error)
    }
}

/** Ids are numbers; anything else that is typed is dropped. */
internal fun parseIds(input: String): List<String> =
    input
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() && it.all(Char::isDigit) }

private fun LazyListScope.statItems(
    component: ServerComponent,
    server: Server,
    field: Field.Stats,
) {
    val current = field.setting.get(server)

    optionRow(key = field.itemKey, contentType = "checkbox_header") {
        CheckboxSectionHeader(
            checked = current != null,
            onCheckedChange = { component.change(field.setting, if (it) field.turnedOnAs else null) },
            label = field.label,
            hint = field.hint,
        )
    }

    items(
        count = field.stats.size,
        key = { "${field.setting.key}:stat:${field.stats[it].index}" },
        contentType = { "float_slider" },
    ) { position ->
        val stat = field.stats[position]
        CompositionLocalProvider(LocalOptionSearchGroup provides field.setting.key) {
            FormFloatSliderField(
                value = current?.get(stat.index) ?: field.turnedOnAs[stat.index] ?: stat.default,
                onValueChange = { value ->
                    component.updateServer { edited ->
                        val values = field.setting.get(edited) ?: field.turnedOnAs
                        field.setting.set(edited, values + (stat.index to value))
                    }
                },
                label = stat.label,
                hint = stat.hint,
                valueRange = field.min..field.max,
                showManualInput = true,
                allowOutsideRange = true,
                enabled = current != null,
            )
        }
    }
}

@Composable
private fun PowerEventRow(
    component: ServerComponent,
    server: Server,
    field: Field.PowerEvents,
    enabled: Boolean,
) {
    val label = stringResource(Res.string.power_events_label)
    SettingRow(label, hint = stringResource(Res.string.power_events_hint)) {
        ToggleGroup(
            powerEventStates.map { Option(it, getPowerStateLabel(it)) },
            field.setting.get(server),
            { component.change(field.setting, it) },
            label,
            hideLabel = true,
            enabled = enabled,
        )
    }
}
