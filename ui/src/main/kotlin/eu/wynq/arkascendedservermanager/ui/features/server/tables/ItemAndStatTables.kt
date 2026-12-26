@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server.tables

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_crafting_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_food_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_fortitude_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_health_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_melee_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_movement_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_oxygen_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_stamina_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_temperature_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_torpidity_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_water_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_weight_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_ignore
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_item
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_quantity
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_stat
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_value
import arkascendedservermanager.ui.generated.resources.server_details_tables_empty
import arkascendedservermanager.ui.generated.resources.server_details_tables_enable_item_stat_clamps_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_enable_mutagen_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_item_stat_clamps_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_item_stat_clamps_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_stack_overrides_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_stack_overrides_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_armor
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_generic_quality
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_hyperthermal_insulation
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_hypothermal_insulation
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_max_durability
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_weapon_clip_ammo
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_weapon_damage
import arkascendedservermanager.ui.generated.resources.server_details_tables_stat_clamp_weight
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.ini.tables.StackOverride
import eu.wynq.arkascendedservermanager.ui.components.ClassNameCell
import eu.wynq.arkascendedservermanager.ui.components.DataTable
import eu.wynq.arkascendedservermanager.ui.components.DataTableColumn
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.Text
import org.koin.compose.koinInject

@Composable
internal fun StackOverrideTable(
    rows: List<StackOverride>,
    onChange: (List<StackOverride>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_stack_overrides_label))
    val entries = koinInject<CatalogApi>().items
    val columns =
        listOf(
            DataTableColumn<StackOverride>(
                stringResource(Res.string.server_details_tables_col_item),
                3f,
            ) { index, row ->
                ClassNameCell(
                    value = row.itemClassString,
                    onValueChange = { onChange(rows.replacing(index, row.copy(itemClassString = it))) },
                    entries = entries,
                )
            },
            DataTableColumn<StackOverride>(
                stringResource(Res.string.server_details_tables_col_quantity),
                1f,
            ) { index, row ->
                TableIntField(row.quantity.maxItemQuantity) {
                    onChange(rows.replacing(index, row.copy(quantity = row.quantity.copy(maxItemQuantity = it))))
                }
            },
            DataTableColumn<StackOverride>(
                stringResource(Res.string.server_details_tables_col_ignore),
                1f,
            ) { index, row ->
                TableCheckbox(row.quantity.ignoreMultiplier) {
                    onChange(rows.replacing(index, row.copy(quantity = row.quantity.copy(ignoreMultiplier = it))))
                }
            },
            DataTableColumn<StackOverride>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.itemClassString.isBlank() ||
                row.quantity.maxItemQuantity < 0 ||
                rows.count { it.itemClassString.equals(row.itemClassString, ignoreCase = true) } > 1
        },
    )
    AddRowButtons(
        entries = entries,
        hint = stringResource(Res.string.server_details_tables_stack_overrides_hint),
        onAddDefault = { onChange(rows + StackOverride()) },
        onAddFromCatalog = { entry -> onChange(rows + StackOverride(itemClassString = entry.className)) },
    )
}

@Composable
internal fun ItemStatClampsTable(
    clamps: Map<Int, Int>?,
    onChange: (Map<Int, Int>?) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_item_stat_clamps_label))
    FormCheckboxField(
        checked = clamps != null,
        onCheckedChange = { enabled -> onChange(if (enabled) (0..7).associateWith { 0 } else null) },
        label = stringResource(Res.string.server_details_tables_enable_item_stat_clamps_label),
        hint = stringResource(Res.string.server_details_tables_item_stat_clamps_hint),
    )
    if (clamps != null) {
        val labels =
            listOf(
                stringResource(Res.string.server_details_tables_stat_clamp_generic_quality),
                stringResource(Res.string.server_details_tables_stat_clamp_armor),
                stringResource(Res.string.server_details_tables_stat_clamp_max_durability),
                stringResource(Res.string.server_details_tables_stat_clamp_weapon_damage),
                stringResource(Res.string.server_details_tables_stat_clamp_weapon_clip_ammo),
                stringResource(Res.string.server_details_tables_stat_clamp_hypothermal_insulation),
                stringResource(Res.string.server_details_tables_stat_clamp_weight),
                stringResource(Res.string.server_details_tables_stat_clamp_hyperthermal_insulation),
            )
        val statRows = labels.mapIndexed { index, label -> StatRow(index, label) }
        val columns =
            listOf(
                DataTableColumn<StatRow>(stringResource(Res.string.server_details_tables_col_stat), 3f) { _, row ->
                    Text(row.label)
                },
                DataTableColumn<StatRow>(stringResource(Res.string.server_details_tables_col_value), 1.5f) { _, row ->
                    TableIntField(clamps[row.key] ?: 0) { newValue -> onChange(clamps + (row.key to newValue)) }
                },
            )
        DataTable(columns, statRows, stringResource(Res.string.server_details_tables_empty))
    }
}

@Composable
internal fun MutagenBoostTable(
    title: String,
    hint: String,
    values: Map<Int, Int>?,
    onChange: (Map<Int, Int>?) -> Unit,
) {
    SearchableGroupHeader(title)
    FormCheckboxField(
        checked = values != null,
        onCheckedChange = { enabled -> onChange(if (enabled) (0..11).associateWith { 0 } else null) },
        label = stringResource(Res.string.server_details_tables_enable_mutagen_label),
        hint = hint,
    )
    if (values != null) {
        val labels =
            listOf(
                stringResource(Res.string.server_details_player_per_level_health_label),
                stringResource(Res.string.server_details_player_per_level_stamina_label),
                stringResource(Res.string.server_details_player_per_level_torpidity_label),
                stringResource(Res.string.server_details_player_per_level_oxygen_label),
                stringResource(Res.string.server_details_player_per_level_food_label),
                stringResource(Res.string.server_details_player_per_level_water_label),
                stringResource(Res.string.server_details_player_per_level_temperature_label),
                stringResource(Res.string.server_details_player_per_level_weight_label),
                stringResource(Res.string.server_details_player_per_level_melee_damage_label),
                stringResource(Res.string.server_details_player_per_level_movement_speed_label),
                stringResource(Res.string.server_details_player_per_level_fortitude_label),
                stringResource(Res.string.server_details_player_per_level_crafting_speed_label),
            )
        val statRows = labels.mapIndexed { index, label -> StatRow(index, label) }
        val columns =
            listOf(
                DataTableColumn<StatRow>(stringResource(Res.string.server_details_tables_col_stat), 3f) { _, row ->
                    Text(row.label)
                },
                DataTableColumn<StatRow>(stringResource(Res.string.server_details_tables_col_value), 1.5f) { _, row ->
                    TableIntField(values[row.key] ?: 0) { newValue -> onChange(values + (row.key to newValue)) }
                },
            )
        DataTable(columns, statRows, stringResource(Res.string.server_details_tables_empty))
    }
}

internal data class LevelRow(
    val index: Int,
    val points: Int,
)

internal data class StatRow(
    val key: Int,
    val label: String,
)
