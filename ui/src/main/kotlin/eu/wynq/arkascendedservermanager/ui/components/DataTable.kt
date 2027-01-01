package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_move_down
import arkascendedservermanager.ui.generated.resources.server_details_tables_move_up
import arkascendedservermanager.ui.generated.resources.server_details_tables_row_actions
import arkascendedservermanager.ui.generated.resources.server_details_tables_selected_delete
import arkascendedservermanager.ui.generated.resources.server_details_tables_selected_duplicate
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Column
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.components.rememberTableState
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.table.TableQuery
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val MAX_HEIGHT = 420.dp
private const val ACTIONS_WEIGHT = 0.5f

/**
 * A table with fixed columns, on rui's `DataTable`. The cells are ordinary composables that get the row's place in
 * [rows], as rows may be equal to each other.
 */
data class DataTableColumn<T>(
    val title: String,
    val weight: Float,
    val cell: @Composable (index: Int, row: T) -> Unit,
)

/** With [onRowsChange] the rows can be ticked, moved, duplicated and deleted. */
@Composable
fun <T> DataTable(
    columns: List<DataTableColumn<T>>,
    rows: List<T>,
    emptyText: String,
    modifier: Modifier = Modifier,
    rowError: ((T) -> Boolean)? = null,
    onRowsChange: ((List<T>) -> Unit)? = null,
) {
    val state = rememberTableState<Int>(TableQuery())
    // Ticks are by place, so they do not outlive a row that comes or goes.
    LaunchedEffect(rows.size) { state.selected = emptySet() }
    val duplicate = stringResource(Res.string.server_details_tables_selected_duplicate)
    val delete = stringResource(Res.string.server_details_tables_selected_delete)

    val own =
        columns.mapIndexed { position, column ->
            Column<IndexedValue<T>>(
                id = position.toString(),
                header = column.title,
                // Names the row for screen readers.
                value = { "${it.index + 1}" },
                weight = column.weight,
                cell = { (index, row) -> column.cell(index, row) },
            )
        }
    val menu =
        onRowsChange?.let { change ->
            Column<IndexedValue<T>>(
                id = "actions",
                header = "",
                value = { "" },
                weight = ACTIONS_WEIGHT,
                cell = { (index, _) -> RowMenu(rows, index, change) },
            )
        }

    DataTable(
        rows = rows.withIndex().toList(),
        columns = own + listOfNotNull(menu),
        key = { it.index },
        label = columns.firstOrNull()?.title.orEmpty(),
        modifier = modifier.fillMaxWidth(),
        state = state,
        filterRow = false,
        selectable = onRowsChange != null,
        onReorder =
            onRowsChange?.let { change ->
                { from, to -> change(rows.toMutableList().apply { add(to, removeAt(from)) }) }
            },
        actions =
            onRowsChange?.let { change ->
                { ticked: Set<Int> ->
                    Button(
                        duplicate,
                        {
                            change(
                                rows.flatMapIndexed { i, row ->
                                    if (i in
                                        ticked
                                    ) {
                                        listOf(row, row)
                                    } else {
                                        listOf(row)
                                    }
                                },
                            )
                        },
                        variant = ButtonVariant.Outline,
                        size = ControlSize.Sm,
                    )
                    Button(
                        delete,
                        { change(rows.filterIndexed { i, _ -> i !in ticked }) },
                        variant = ButtonVariant.Outline,
                        size = ControlSize.Sm,
                    )
                }
            },
        empty = { Text(emptyText, Modifier.padding(Spacing.medium), variant = TextVariant.Muted) },
        mobile = TableMobile.Scroll,
        rowTone = { (_, row) -> Tone.Error.takeIf { rowError?.invoke(row) == true } },
        maxHeight = MAX_HEIGHT,
    )
}

@Composable
private fun <T> RowMenu(
    rows: List<T>,
    index: Int,
    onChange: (List<T>) -> Unit,
) {
    val actions = stringResource(Res.string.server_details_tables_row_actions)
    val up = stringResource(Res.string.server_details_tables_move_up)
    val down = stringResource(Res.string.server_details_tables_move_down)
    val duplicate = stringResource(Res.string.server_details_tables_selected_duplicate)
    val delete = stringResource(Res.string.server_details_tables_selected_delete)

    fun edit(change: MutableList<T>.() -> Unit) = onChange(rows.toMutableList().apply(change))

    Menu(trigger = { IconButton(RuiIcons.Ellipsis, actions, it::toggle, size = ControlSize.Sm) }) {
        MenuItem(up, { edit { add(index - 1, removeAt(index)) } }, enabled = index > 0)
        MenuItem(down, { edit { add(index + 1, removeAt(index)) } }, enabled = index < rows.lastIndex)
        MenuItem(duplicate, { edit { add(index + 1, get(index)) } })
        MenuSeparator()
        MenuItem(delete, { edit { removeAt(index) } }, tone = Tone.Error)
    }
}
