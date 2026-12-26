@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server.tables

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_class
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_from
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_limit
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_multiplier
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_name_tag
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_override
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_to
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_weight
import arkascendedservermanager.ui.generated.resources.server_details_tables_dino_spawns_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_dino_spawns_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_empty
import arkascendedservermanager.ui.generated.resources.server_details_tables_npc_replacements_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_npc_replacements_label
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.appapi.ini.tables.ClassMultiplier
import eu.wynq.arkascendedservermanager.appapi.ini.tables.DinoSpawnWeight
import eu.wynq.arkascendedservermanager.appapi.ini.tables.NpcReplacement
import eu.wynq.arkascendedservermanager.ui.components.ClassNameCell
import eu.wynq.arkascendedservermanager.ui.components.DataTable
import eu.wynq.arkascendedservermanager.ui.components.DataTableColumn
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun ClassMultiplierTable(
    title: String,
    hint: String,
    entries: List<CatalogEntry>,
    rows: List<ClassMultiplier>,
    onChange: (List<ClassMultiplier>) -> Unit,
) {
    SearchableGroupHeader(title)
    val columns =
        listOf(
            DataTableColumn<ClassMultiplier>(
                stringResource(Res.string.server_details_tables_col_class),
                3f,
            ) { index, row ->
                ClassNameCell(
                    value = row.className,
                    onValueChange = { onChange(rows.replacing(index, row.copy(className = it))) },
                    entries = entries,
                )
            },
            DataTableColumn<ClassMultiplier>(
                stringResource(Res.string.server_details_tables_col_multiplier),
                1.4f,
            ) { index, row ->
                TableNumberField(row.multiplier) {
                    onChange(rows.replacing(index, row.copy(multiplier = it)))
                }
            },
            DataTableColumn<ClassMultiplier>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.className.isBlank() ||
                row.multiplier < 0f ||
                rows.count { it.className.equals(row.className, ignoreCase = true) } > 1
        },
    )
    AddRowButtons(
        entries = entries,
        hint = hint,
        onAddDefault = { onChange(rows + ClassMultiplier()) },
        onAddFromCatalog = { entry -> onChange(rows + ClassMultiplier(className = entry.className)) },
    )
}

@Composable
internal fun DinoSpawnWeightTable(
    rows: List<DinoSpawnWeight>,
    onChange: (List<DinoSpawnWeight>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_dino_spawns_label))
    val entries = koinInject<CatalogApi>().creatures
    val columns =
        listOf(
            DataTableColumn<DinoSpawnWeight>(
                stringResource(Res.string.server_details_tables_col_name_tag),
                2.4f,
            ) { index, row ->
                ClassNameCell(
                    value = row.dinoNameTag,
                    onValueChange = { onChange(rows.replacing(index, row.copy(dinoNameTag = it))) },
                    entries = entries,
                    entryValue = { it.nameTag ?: it.className },
                )
            },
            DataTableColumn<DinoSpawnWeight>(
                stringResource(Res.string.server_details_tables_col_weight),
                1.2f,
            ) { index, row ->
                TableNumberField(row.spawnWeightMultiplier) {
                    onChange(rows.replacing(index, row.copy(spawnWeightMultiplier = it)))
                }
            },
            DataTableColumn<DinoSpawnWeight>(
                stringResource(Res.string.server_details_tables_col_override),
                1f,
            ) { index, row ->
                TableCheckbox(row.overrideSpawnLimitPercentage) {
                    onChange(rows.replacing(index, row.copy(overrideSpawnLimitPercentage = it)))
                }
            },
            DataTableColumn<DinoSpawnWeight>(
                stringResource(Res.string.server_details_tables_col_limit),
                1.2f,
            ) { index, row ->
                TableNumberField(row.spawnLimitPercentage) {
                    onChange(rows.replacing(index, row.copy(spawnLimitPercentage = it)))
                }
            },
            DataTableColumn<DinoSpawnWeight>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.dinoNameTag.isBlank() ||
                row.spawnWeightMultiplier < 0f ||
                row.spawnLimitPercentage < 0f ||
                rows.count { it.dinoNameTag.equals(row.dinoNameTag, ignoreCase = true) } > 1
        },
    )
    AddRowButtons(
        entries = entries,
        hint = stringResource(Res.string.server_details_tables_dino_spawns_hint),
        onAddDefault = { onChange(rows + DinoSpawnWeight()) },
        onAddFromCatalog = { entry ->
            onChange(rows + DinoSpawnWeight(dinoNameTag = entry.nameTag ?: entry.className))
        },
    )
}

@Composable
internal fun NpcReplacementTable(
    rows: List<NpcReplacement>,
    onChange: (List<NpcReplacement>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_npc_replacements_label))
    val entries = koinInject<CatalogApi>().creatures
    val columns =
        listOf(
            DataTableColumn<NpcReplacement>(
                stringResource(Res.string.server_details_tables_col_from),
                2.5f,
            ) { index, row ->
                ClassNameCell(
                    value = row.fromClassName,
                    onValueChange = { onChange(rows.replacing(index, row.copy(fromClassName = it))) },
                    entries = entries,
                )
            },
            DataTableColumn<NpcReplacement>(
                stringResource(Res.string.server_details_tables_col_to),
                2.5f,
            ) { index, row ->
                ClassNameCell(
                    value = row.toClassName,
                    onValueChange = { onChange(rows.replacing(index, row.copy(toClassName = it))) },
                    entries = entries,
                )
            },
            DataTableColumn<NpcReplacement>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.fromClassName.isBlank() ||
                rows.count { it.fromClassName.equals(row.fromClassName, ignoreCase = true) } > 1
        },
    )
    AddRowButtons(
        entries = entries,
        hint = stringResource(Res.string.server_details_tables_npc_replacements_hint),
        onAddDefault = { onChange(rows + NpcReplacement()) },
        onAddFromCatalog = { entry -> onChange(rows + NpcReplacement(fromClassName = entry.className)) },
    )
}
