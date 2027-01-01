@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server.tables

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_add_from_catalog
import arkascendedservermanager.ui.generated.resources.server_details_tables_add_row
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_title
import arkascendedservermanager.ui.generated.resources.server_details_tables_duplicate
import arkascendedservermanager.ui.generated.resources.server_details_tables_move_down
import arkascendedservermanager.ui.generated.resources.server_details_tables_move_up
import arkascendedservermanager.ui.generated.resources.server_details_tables_remove
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.ui.components.ClassPickerDialog
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.optionSearchAnchor
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SearchableGroupHeader(title: String) {
    Box(Modifier.fillMaxWidth().optionSearchAnchor(title)) {
        SectionHeader(title)
    }
}

@Composable
internal fun TableNumberField(
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    FormTextField(
        value = value.toString(),
        onValueChange = { text -> text.toFloatOrNull()?.let(onValueChange) },
        label = null,
    )
}

@Composable
internal fun TableIntField(
    value: Int,
    onValueChange: (Int) -> Unit,
) {
    FormTextField(
        value = value.toString(),
        onValueChange = { text -> text.toIntOrNull()?.let(onValueChange) },
        label = null,
    )
}

@Composable
internal fun TableCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    FormCheckboxField(
        checked = checked,
        onCheckedChange = onCheckedChange,
        label = "",
    )
}

@Composable
internal fun <T> RowActions(
    rows: List<T>,
    index: Int,
    onChange: (List<T>) -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                icon = RuiIcons.ArrowUp,
                label = stringResource(Res.string.server_details_tables_move_up),
                onClick = { onChange(rows.moving(index, index - 1)) },
                size = ControlSize.Sm,
                enabled = index > 0,
            )
            IconButton(
                icon = RuiIcons.ArrowDown,
                label = stringResource(Res.string.server_details_tables_move_down),
                onClick = { onChange(rows.moving(index, index + 1)) },
                size = ControlSize.Sm,
                enabled = index < rows.lastIndex,
            )
            IconButton(
                icon = RuiIcons.Copy,
                label = stringResource(Res.string.server_details_tables_duplicate),
                onClick = { onChange(rows.duplicating(index)) },
                size = ControlSize.Sm,
            )
            val remove = stringResource(Res.string.server_details_tables_remove)
            Tooltip(remove) {
                IconButton(RuiIcons.Trash2, remove, { onChange(rows.removing(index)) }, size = ControlSize.Sm)
            }
        }
    }
}

@Composable
internal fun AddRowButtons(
    entries: List<CatalogEntry>,
    hint: String,
    onAddDefault: () -> Unit,
    onAddFromCatalog: (CatalogEntry) -> Unit,
) {
    var pickerOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                stringResource(Res.string.server_details_tables_add_row),
                onAddDefault,
                variant = ButtonVariant.Accent,
                size = ControlSize.Sm,
            )
            Button(stringResource(Res.string.server_details_tables_add_from_catalog), {
                pickerOpen = true
            }, variant = ButtonVariant.Outline, size = ControlSize.Sm)
        }
        Text(hint, variant = TextVariant.Muted)
    }
    if (pickerOpen) {
        ClassPickerDialog(
            title = stringResource(Res.string.server_details_tables_catalog_title),
            entries = entries,
            onSelect = { entry ->
                onAddFromCatalog(entry)
                pickerOpen = false
            },
            onDismiss = { pickerOpen = false },
        )
    }
}

internal fun <T> List<T>.replacing(
    index: Int,
    value: T,
): List<T> = toMutableList().also { it[index] = value }

internal fun <T> List<T>.removing(index: Int): List<T> = toMutableList().also { it.removeAt(index) }

internal fun <T> List<T>.moving(
    from: Int,
    to: Int,
): List<T> {
    if (from == to) return this
    return toMutableList().also { it.add(to, it.removeAt(from)) }
}

internal fun <T> List<T>.duplicating(index: Int): List<T> = toMutableList().also { it.add(index + 1, it[index]) }
