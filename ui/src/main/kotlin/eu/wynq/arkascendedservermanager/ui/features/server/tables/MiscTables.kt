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
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_class
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_item_id
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_level
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_name
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_points
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_x
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_y
import arkascendedservermanager.ui.generated.resources.server_details_tables_col_z
import arkascendedservermanager.ui.generated.resources.server_details_tables_empty
import arkascendedservermanager.ui.generated.resources.server_details_tables_level_engram_points_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_level_engram_points_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_teleports_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_teleports_label
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.appapi.ini.tables.TeleportEntry
import eu.wynq.arkascendedservermanager.ui.components.ClassNameCell
import eu.wynq.arkascendedservermanager.ui.components.DataTable
import eu.wynq.arkascendedservermanager.ui.components.DataTableColumn
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TeleportTable(
    rows: List<TeleportEntry>,
    onChange: (List<TeleportEntry>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_teleports_label))
    val columns =
        listOf(
            DataTableColumn<TeleportEntry>(
                stringResource(Res.string.server_details_tables_col_name),
                2f,
            ) { index, row ->
                FormTextField(
                    value = row.teleportName,
                    onValueChange = { onChange(rows.replacing(index, row.copy(teleportName = it))) },
                    label = null,
                )
            },
            DataTableColumn<TeleportEntry>(stringResource(Res.string.server_details_tables_col_x), 1f) { index, row ->
                TableNumberField(row.teleportLocation.x) {
                    onChange(rows.replacing(index, row.copy(teleportLocation = row.teleportLocation.copy(x = it))))
                }
            },
            DataTableColumn<TeleportEntry>(stringResource(Res.string.server_details_tables_col_y), 1f) { index, row ->
                TableNumberField(row.teleportLocation.y) {
                    onChange(rows.replacing(index, row.copy(teleportLocation = row.teleportLocation.copy(y = it))))
                }
            },
            DataTableColumn<TeleportEntry>(stringResource(Res.string.server_details_tables_col_z), 1f) { index, row ->
                TableNumberField(row.teleportLocation.z) {
                    onChange(rows.replacing(index, row.copy(teleportLocation = row.teleportLocation.copy(z = it))))
                }
            },
            DataTableColumn<TeleportEntry>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.teleportName.isBlank() ||
                rows.count { it.teleportName.equals(row.teleportName, ignoreCase = true) } > 1
        },
    )
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(stringResource(Res.string.server_details_tables_add_row), {
            onChange(rows + TeleportEntry())
        }, variant = ButtonVariant.Accent, size = ControlSize.Sm)
        Text(stringResource(Res.string.server_details_tables_teleports_hint), variant = TextVariant.Muted)
    }
}

@Composable
internal fun StringListTable(
    title: String,
    hint: String,
    entries: List<CatalogEntry>,
    rows: List<String>,
    onChange: (List<String>) -> Unit,
) {
    SearchableGroupHeader(title)
    val columns =
        listOf(
            DataTableColumn<String>(stringResource(Res.string.server_details_tables_col_class), 4f) { index, row ->
                ClassNameCell(
                    value = row,
                    onValueChange = { onChange(rows.replacing(index, it)) },
                    entries = entries,
                )
            },
            DataTableColumn<String>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row ->
            row.isBlank() || rows.count { it.equals(row, ignoreCase = true) } > 1
        },
    )
    AddRowButtons(
        entries = entries,
        hint = hint,
        onAddDefault = { onChange(rows + "") },
        onAddFromCatalog = { entry -> onChange(rows + entry.className) },
    )
}

@Composable
internal fun IntValueTable(
    title: String,
    hint: String,
    rows: List<Int>,
    onChange: (List<Int>) -> Unit,
) {
    SearchableGroupHeader(title)
    val columns =
        listOf(
            DataTableColumn<Int>(stringResource(Res.string.server_details_tables_col_item_id), 4f) { index, row ->
                TableIntField(row) { onChange(rows.replacing(index, it)) }
            },
            DataTableColumn<Int>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        rows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { row -> row < 0 || rows.count { it == row } > 1 },
    )
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(stringResource(Res.string.server_details_tables_add_row), {
            onChange(rows + 0)
        }, variant = ButtonVariant.Accent, size = ControlSize.Sm)
        Text(hint, variant = TextVariant.Muted)
    }
}

@Composable
internal fun IntListTable(
    rows: List<Int>,
    onChange: (List<Int>) -> Unit,
) {
    SearchableGroupHeader(stringResource(Res.string.server_details_tables_level_engram_points_label))
    val levelRows = rows.mapIndexed { index, points -> LevelRow(index, points) }
    val columns =
        listOf(
            DataTableColumn<LevelRow>(stringResource(Res.string.server_details_tables_col_level), 1f) { _, row ->
                Text("${row.index}")
            },
            DataTableColumn<LevelRow>(stringResource(Res.string.server_details_tables_col_points), 1.5f) { _, row ->
                TableIntField(row.points) { newValue ->
                    onChange(rows.replacing(row.index, newValue))
                }
            },
            DataTableColumn<LevelRow>("", 2.2f) { index, _ ->
                RowActions(rows, index, onChange)
            },
        )
    DataTable(
        columns,
        levelRows,
        stringResource(Res.string.server_details_tables_empty),
        rowError = { it.points < 0 },
    )
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(stringResource(Res.string.server_details_tables_add_row), {
            onChange(rows + 0)
        }, variant = ButtonVariant.Accent, size = ControlSize.Sm)
        Text(stringResource(Res.string.server_details_tables_level_engram_points_hint), variant = TextVariant.Muted)
    }
}
