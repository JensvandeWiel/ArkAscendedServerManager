package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rotaros.rui.components.Column
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.EmptyState
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.Tone

private val MAX_HEIGHT = 420.dp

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
                    cell = { (index, row) -> column.cell(index, row) },
                )
            },
        key = { it.index },
        label = columns.firstOrNull()?.title.orEmpty(),
        modifier = modifier.fillMaxWidth(),
        filterRow = false,
        empty = { EmptyState(emptyText) },
        mobile = TableMobile.Scroll,
        rowTone = { (_, row) -> Tone.Error.takeIf { rowError?.invoke(row) == true } },
        maxHeight = MAX_HEIGHT,
    )
}
