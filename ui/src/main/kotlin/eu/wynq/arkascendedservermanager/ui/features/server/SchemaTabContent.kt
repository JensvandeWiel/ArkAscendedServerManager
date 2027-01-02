@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.power_events_hint
import arkascendedservermanager.ui.generated.resources.power_events_label
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.ToggleGroup
import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.appapi.OptionWidgetDto
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerTabSchemaDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.appapi.server.readPowerEvents
import eu.wynq.arkascendedservermanager.appapi.server.readStatMap
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchGroup
import eu.wynq.arkascendedservermanager.ui.components.LocalSettingReset
import eu.wynq.arkascendedservermanager.ui.components.SettingRow
import eu.wynq.arkascendedservermanager.ui.components.Validated
import eu.wynq.arkascendedservermanager.ui.components.optionHeaderText
import eu.wynq.arkascendedservermanager.ui.components.optionRow
import eu.wynq.arkascendedservermanager.ui.components.searchKey
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

/** The items of a category's options, as described in `core/src/main/resources/schema/server-config-ui.json`. */
internal fun LazyListScope.schemaItems(
    component: ServerComponent,
    server: Server,
    tabSchema: ServerTabSchemaDto,
) {
    tabSchema.sections.forEach { section ->
        if (section.header != null) {
            optionHeaderText(section.header!!, key = "${tabSchema.id}:${section.id}")
        }
        section.fields.forEach { field ->
            renderSchemaField(component, server, field)
        }
    }
}

/** How many items [schemaItems] emits, mirroring [schemaSearchIndex]. */
internal fun schemaItemCount(tabSchema: ServerTabSchemaDto): Int =
    tabSchema.sections.sumOf { section ->
        (if (section.header != null) 1 else 0) +
            section.fields.sumOf { field ->
                when (field.widget) {
                    OptionWidgetDto.POWER_STATE_EVENTS -> 1
                    OptionWidgetDto.STAT_GROUP -> 1 + field.stats.size
                    else -> 1
                }
            }
    }

/** Maps each searchable option to its item position, mirroring the items emitted above. */
internal fun schemaSearchIndex(
    tabSchema: ServerTabSchemaDto,
    stateLabels: Map<PowerState, String>,
): Map<String, Int> =
    buildMap {
        var idx = 0
        tabSchema.sections.forEach { section ->
            if (section.header != null) idx++
            section.fields.forEach { field ->
                if (field.widget == OptionWidgetDto.POWER_STATE_EVENTS) {
                    // One row holds them all; each state can still be searched for.
                    powerEventStates.forEach { state ->
                        putIfAbsent(searchKey(field.label.format(stateLabels[state])), idx)
                    }
                    idx++
                } else {
                    putIfAbsent(searchKey(field.label), idx++)
                    if (field.widget == OptionWidgetDto.STAT_GROUP) {
                        field.stats.forEach { stat -> putIfAbsent(searchKey(stat.label, field.id), idx++) }
                    }
                }
            }
        }
    }

private fun LazyListScope.renderSchemaField(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
) {
    when (field.widget) {
        OptionWidgetDto.STAT_GROUP -> renderStatGroup(component, server, field)
        OptionWidgetDto.POWER_STATE_EVENTS -> renderPowerStateEvents(component, server, field)
        else -> {
            optionRow(key = field.id, contentType = field.widget.name) {
                CompositionLocalProvider(LocalSettingReset provides settingReset(component, server, field)) {
                    Validated({ it.name == field.field }) { error ->
                        renderSingleSchemaField(component, server, field, isFieldEnabled(server, field), error)
                    }
                }
            }
        }
    }
}

@Composable
private fun renderSingleSchemaField(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
    enabled: Boolean,
    error: Boolean,
) {
    when (field.widget) {
        OptionWidgetDto.CHECKBOX -> renderCheckbox(component, server, field, enabled, error)
        OptionWidgetDto.CHECKBOX_HEADER -> renderCheckboxHeader(component, server, field, enabled, error)
        OptionWidgetDto.INT_SLIDER -> renderIntSlider(component, server, field, enabled, error)
        OptionWidgetDto.FLOAT_SLIDER -> renderFloatSlider(component, server, field, enabled, error)
        OptionWidgetDto.OPTIONAL_INT_SLIDER -> renderOptionalIntSlider(component, server, field, enabled, error)
        OptionWidgetDto.TEXT -> renderText(component, server, field, enabled, error)
        OptionWidgetDto.OPTIONAL_TEXT -> renderOptionalText(component, server, field, enabled, error)
        OptionWidgetDto.NULLABLE_TEXT -> renderNullableText(component, server, field, enabled, error)
        OptionWidgetDto.TEXTAREA -> renderTextarea(component, server, field, enabled, error)
        OptionWidgetDto.STRING_LIST -> renderStringList(component, server, field, enabled, error)
        else -> Text(field.label)
    }
}

private fun isFieldEnabled(
    server: Server,
    field: OptionUiFieldDto,
): Boolean {
    val whenField = field.enabledWhenField ?: return true
    val whenFile = field.enabledWhenFile ?: field.file
    val whenSection = field.enabledWhenSection ?: field.section
    val raw = ServerOptionAccess.readValue(server, whenFile, whenSection, whenField)
    val base = if (field.enabledWhenNotNull) raw != null else (raw as? Boolean == true)
    return if (field.invertEnabled) !base else base
}

private fun LazyListScope.renderStatGroup(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
) {
    val currentMap = ServerOptionAccess.readStatMap(server, field.file, field.section, field.field)
    val defaults = ServerOptionAccess.defaultStatMap(field.field)
    val minVal = field.min ?: DEFAULT_STAT_MIN
    val maxVal = field.max ?: DEFAULT_STAT_MAX

    optionRow(key = "${field.id}:toggle", contentType = "checkbox_header") {
        CheckboxSectionHeader(
            checked = currentMap != null,
            onCheckedChange = { checked ->
                writeSchemaField(component, field, if (checked) defaults else null)
            },
            label = field.label,
            hint = field.hint,
        )
    }

    items(
        count = field.stats.size,
        key = { idx -> "${field.id}:stat:${field.stats[idx].index}" },
        contentType = { "float_slider" },
    ) { idx ->
        val stat = field.stats[idx]
        CompositionLocalProvider(LocalOptionSearchGroup provides field.id) {
            FormFloatSliderField(
                value = currentMap?.get(stat.index) ?: defaults[stat.index] ?: stat.defaultValue,
                onValueChange = { newVal ->
                    component.updateServer { current ->
                        val existing =
                            ServerOptionAccess
                                .readStatMap(current, field.file, field.section, field.field)
                                ?.toMutableMap()
                                ?: defaults.toMutableMap()
                        existing[stat.index] = newVal
                        ServerOptionAccess.writeValue(current, field.file, field.section, field.field, existing)
                    }
                },
                label = stat.label,
                hint = stat.hint,
                valueRange = minVal..maxVal,
                showManualInput = true,
                allowOutsideRange = true,
                enabled = currentMap != null,
            )
        }
    }
}

private fun LazyListScope.renderPowerStateEvents(
    component: ServerComponent,
    server: Server,
    field: OptionUiFieldDto,
) {
    val enabled = isFieldEnabled(server, field)
    val current = ServerOptionAccess.readPowerEvents(server, field.file, field.section, field.field)

    item(key = field.id, contentType = "power_states") {
        val label = stringResource(Res.string.power_events_label)
        SettingRow(label, hint = stringResource(Res.string.power_events_hint)) {
            ToggleGroup(
                powerEventStates.map { Option(it, getPowerStateLabel(it)) },
                current,
                { writeSchemaField(component, field, it) },
                label,
                hideLabel = true,
                enabled = enabled,
            )
        }
    }
}

private const val DEFAULT_STAT_MIN = 0.01f
private const val DEFAULT_STAT_MAX = 25.0f
