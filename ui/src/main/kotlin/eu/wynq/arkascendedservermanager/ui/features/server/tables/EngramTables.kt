@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server.tables

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_add_row
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_engram
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_hidden
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_index
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_level
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_points
import arkascendedservermanager.ui.generated.resources.server_details_tables_empty
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_auto_unlocks_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_auto_unlocks_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_index_overrides_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_index_overrides_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_overrides_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_overrides_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_remove_prereq_column
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.ini.tables.EngramAutoUnlock
import eu.wynq.arkascendedservermanager.appapi.ini.tables.EngramIndexOverride
import eu.wynq.arkascendedservermanager.appapi.ini.tables.EngramOverride
import eu.wynq.arkascendedservermanager.ui.components.ClassNameCell
import eu.wynq.arkascendedservermanager.ui.components.DataTable
import eu.wynq.arkascendedservermanager.ui.components.DataTableColumn
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun EngramOverrideTable(
    rows: List<EngramOverride>,
    onChange: (List<EngramOverride>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_engram_overrides_label))
    val entries = koinInject<CatalogApi>().engrams
    val columns =
        listOf(
            DataTableColumn<EngramOverride>(
                stringResource(Res.string.server_details_tables_col_engram),
                3f,
            ) { index, row ->
                ClassNameCell(
                    value = row.engramClassName,
                    onValueChange = { onChange(rows.replacing(index, row.copy(engramClassName = it))) },
                    entries = entries,
                )
            },
            DataTableColumn<EngramOverride>(
                stringResource(Res.string.server_details_tables_col_hidden),
                0.8f,
            ) { index, row ->
                TableCheckbox(row.engramHidden) {
                    onChange(rows.replacing(index, row.copy(engramHidden = it)))
                }
            },
            DataTableColumn<EngramOverride>(
                stringResource(Res.string.server_details_tables_col_points),
                1f,
            ) { index, row ->
                TableIntField(row.engramPointsCost) {
                    onChange(rows.replacing(index, row.copy(engramPointsCost = it)))
                }
            },
            DataTableColumn<EngramOverride>(
                stringResource(Res.string.server_details_tables_col_level),
                1f,
            ) { index, row ->
                TableIntField(row.engramLevelRequirement) {
                    onChange(rows.replacing(index, row.copy(engramLevelRequirement = it)))
                }
            },
            DataTableColumn<EngramOverride>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.engramClassName.isBlank() ||
                row.engramPointsCost < 0 ||
                row.engramLevelRequirement < 0 ||
                rows.count { it.engramClassName.equals(row.engramClassName, ignoreCase = true) } > 1
        },
    )
    AddRowButtons(
        entries = entries,
        hint = stringResource(Res.string.server_details_tables_engram_overrides_hint),
        onAddDefault = { onChange(rows + EngramOverride()) },
        onAddFromCatalog = { entry -> onChange(rows + EngramOverride(engramClassName = entry.className)) },
    )
}

@Composable
internal fun EngramAutoUnlockTable(
    rows: List<EngramAutoUnlock>,
    onChange: (List<EngramAutoUnlock>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_engram_auto_unlocks_label))
    val entries = koinInject<CatalogApi>().engrams
    val columns =
        listOf(
            DataTableColumn<EngramAutoUnlock>(
                stringResource(Res.string.server_details_tables_col_engram),
                3f,
            ) { index, row ->
                ClassNameCell(
                    value = row.engramClassName,
                    onValueChange = { onChange(rows.replacing(index, row.copy(engramClassName = it))) },
                    entries = entries,
                )
            },
            DataTableColumn<EngramAutoUnlock>(
                stringResource(Res.string.server_details_tables_col_level),
                1f,
            ) { index, row ->
                TableIntField(row.levelToAutoUnlock) {
                    onChange(rows.replacing(index, row.copy(levelToAutoUnlock = it)))
                }
            },
            DataTableColumn<EngramAutoUnlock>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.engramClassName.isBlank() ||
                row.levelToAutoUnlock < 0 ||
                rows.count { it.engramClassName.equals(row.engramClassName, ignoreCase = true) } > 1
        },
    )
    AddRowButtons(
        entries = entries,
        hint = stringResource(Res.string.server_details_tables_engram_auto_unlocks_hint),
        onAddDefault = { onChange(rows + EngramAutoUnlock()) },
        onAddFromCatalog = { entry -> onChange(rows + EngramAutoUnlock(engramClassName = entry.className)) },
    )
}

@Composable
internal fun EngramIndexOverrideTable(
    rows: List<EngramIndexOverride>,
    onChange: (List<EngramIndexOverride>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_engram_index_overrides_label))
    val columns =
        listOf(
            DataTableColumn<EngramIndexOverride>(
                stringResource(Res.string.server_details_tables_col_index),
                0.9f,
            ) { index, row ->
                TableIntField(row.engramIndex) {
                    onChange(rows.replacing(index, row.copy(engramIndex = it)))
                }
            },
            DataTableColumn<EngramIndexOverride>(
                stringResource(Res.string.server_details_tables_col_hidden),
                0.8f,
            ) { index, row ->
                TableCheckbox(row.engramHidden) {
                    onChange(rows.replacing(index, row.copy(engramHidden = it)))
                }
            },
            DataTableColumn<EngramIndexOverride>(
                stringResource(Res.string.server_details_tables_col_points),
                1f,
            ) { index, row ->
                TableIntField(row.engramPointsCost) {
                    onChange(rows.replacing(index, row.copy(engramPointsCost = it)))
                }
            },
            DataTableColumn<EngramIndexOverride>(
                stringResource(Res.string.server_details_tables_col_level),
                1f,
            ) { index, row ->
                TableIntField(row.engramLevelRequirement) {
                    onChange(rows.replacing(index, row.copy(engramLevelRequirement = it)))
                }
            },
            DataTableColumn<EngramIndexOverride>(
                stringResource(Res.string.server_details_tables_engram_remove_prereq_column),
                1.6f,
            ) { index, row ->
                TableCheckbox(row.removeEngramPreReq) {
                    onChange(rows.replacing(index, row.copy(removeEngramPreReq = it)))
                }
            },
            DataTableColumn<EngramIndexOverride>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.engramIndex < 0 ||
                row.engramPointsCost < 0 ||
                row.engramLevelRequirement < 0 ||
                rows.count { it.engramIndex == row.engramIndex } > 1
        },
    )
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(stringResource(Res.string.server_details_tables_add_row), {
            onChange(rows + EngramIndexOverride())
        }, variant = ButtonVariant.Accent, size = ControlSize.Sm)
        Text(stringResource(Res.string.server_details_tables_engram_index_overrides_hint), variant = TextVariant.Muted)
    }
}
