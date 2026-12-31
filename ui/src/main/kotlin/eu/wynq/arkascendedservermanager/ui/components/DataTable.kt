package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Column
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.EmptyState
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.rememberTableState
import com.rotaros.rui.table.TableQuery
import com.rotaros.rui.theme.RuiTheme

private const val PAGE_SIZE = 25

/**
 * A table with fixed columns, on rui's `DataTable`. The cells are ordinary composables that get the row's place in
 * [rows], as rows may be equal to each other.
 */
data class DataTableColumn<T>(
    val title: String,
    val weight: Float,
    val cell: @Composable (index: Int, row: T) -> Unit,
)

@Composable
fun <T> DataTable(
    columns: List<DataTableColumn<T>>,
    rows: List<T>,
    emptyText: String,
    modifier: Modifier = Modifier,
    rowError: ((T) -> Boolean)? = null,
) {
    val state = rememberTableState<Int>(TableQuery(pageSize = PAGE_SIZE))

    // A row that is added goes to the end, which may be on another page.
    var count by remember { mutableIntStateOf(rows.size) }
    LaunchedEffect(rows.size) {
        if (rows.size > count) state.query = state.query.paged(state.query.pages(rows.size))
        count = rows.size
    }

    val errorTint = RuiTheme.colors.errorTint
    DataTable(
        rows = rows.withIndex().toList(),
        columns =
            columns.mapIndexed { position, column ->
                Column<IndexedValue<T>>(
                    id = position.toString(),
                    header = column.title,
                    // Names the row for screen readers.
                    value = { "${it.index + 1}" },
                    weight = column.weight,
                    cell = { (index, row) ->
                        // rui cannot mark a whole row, so each cell of a bad one is tinted.
                        val tint = if (rowError?.invoke(row) == true) Modifier.background(errorTint) else Modifier
                        Box(tint.fillMaxWidth()) { column.cell(index, row) }
                    },
                )
            },
        key = { it.index },
        label = columns.firstOrNull()?.title.orEmpty(),
        modifier = modifier.fillMaxWidth(),
        state = state,
        filterRow = false,
        empty = { EmptyState(emptyText) },
        mobile = TableMobile.Scroll,
    )
}
