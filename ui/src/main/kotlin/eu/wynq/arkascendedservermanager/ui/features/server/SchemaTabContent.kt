@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rotaros.rui.components.Text
import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.appapi.OptionWidgetDto
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerTabSchemaDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.appapi.server.readPowerEvents
import eu.wynq.arkascendedservermanager.appapi.server.readStatMap
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchGroup
import eu.wynq.arkascendedservermanager.ui.components.LocalSettingReset
import eu.wynq.arkascendedservermanager.ui.components.optionHeaderText
import eu.wynq.arkascendedservermanager.ui.components.optionRow
import eu.wynq.arkascendedservermanager.ui.components.searchKey
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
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
                    OptionWidgetDto.POWER_STATE_EVENTS -> powerEventStates.chunked(POWER_STATES_PER_ROW).size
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
                    val rows = powerEventStates.chunked(POWER_STATES_PER_ROW)
                    rows.forEachIndexed { row, states ->
                        states.forEach { state ->
                            putIfAbsent(searchKey(field.label.format(stateLabels[state])), idx + row)
                        }
                    }
                    idx += rows.size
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
                    renderSingleSchemaField(component, server, field, isFieldEnabled(server, field))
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
) {
    when (field.widget) {
        OptionWidgetDto.CHECKBOX -> renderCheckbox(component, server, field, enabled)
        OptionWidgetDto.CHECKBOX_HEADER -> renderCheckboxHeader(component, server, field, enabled)
        OptionWidgetDto.INT_SLIDER -> renderIntSlider(component, server, field, enabled)
        OptionWidgetDto.FLOAT_SLIDER -> renderFloatSlider(component, server, field, enabled)
        OptionWidgetDto.OPTIONAL_INT_SLIDER -> renderOptionalIntSlider(component, server, field, enabled)
        OptionWidgetDto.TEXT -> renderText(component, server, field, enabled)
        OptionWidgetDto.OPTIONAL_TEXT -> renderOptionalText(component, server, field, enabled)
        OptionWidgetDto.NULLABLE_TEXT -> renderNullableText(component, server, field, enabled)
        OptionWidgetDto.TEXTAREA -> renderTextarea(component, server, field, enabled)
        OptionWidgetDto.STRING_LIST -> renderStringList(component, server, field, enabled)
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
    val currentEvents = ServerOptionAccess.readPowerEvents(server, field.file, field.section, field.field)
    val states = powerEventStates.chunked(POWER_STATES_PER_ROW)

    items(
        count = states.size,
        key = { idx -> "${field.id}:row:$idx" },
        contentType = { "power_state_row" },
    ) { idx ->
        val rowStates = states[idx]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            rowStates.forEach { powerState ->
                val stateLabel = getPowerStateLabel(powerState)
                FormCheckboxField(
                    checked = currentEvents.contains(powerState),
                    onCheckedChange = { checked ->
                        component.updateServer { current ->
                            val next =
                                ServerOptionAccess
                                    .readPowerEvents(current, field.file, field.section, field.field)
                                    .toMutableSet()
                            if (checked) next.add(powerState) else next.remove(powerState)
                            ServerOptionAccess.writeValue(current, field.file, field.section, field.field, next)
                        }
                    },
                    label = field.label.format(stateLabel),
                    hint = field.hint?.format(stateLabel),
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
            }
            if (rowStates.size < POWER_STATES_PER_ROW) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

private const val DEFAULT_STAT_MIN = 0.01f
private const val DEFAULT_STAT_MAX = 25.0f
