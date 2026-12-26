@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server.tables

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipPlacement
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
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_add_from_catalog
import arkascendedservermanager.ui.generated.resources.server_details_tables_add_row
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_title
import arkascendedservermanager.ui.generated.resources.server_details_tables_duplicate
import arkascendedservermanager.ui.generated.resources.server_details_tables_move_down
import arkascendedservermanager.ui.generated.resources.server_details_tables_move_up
import arkascendedservermanager.ui.generated.resources.server_details_tables_remove
import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.ui.components.ClassPickerDialog
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.optionSearchAnchor
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.GroupHeader
import org.jetbrains.jewel.ui.component.IconActionButton
import org.jetbrains.jewel.ui.component.InfoText
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.icons.AllIconsKeys

@Composable
internal fun SearchableGroupHeader(title: String) {
    Box(Modifier.fillMaxWidth().optionSearchAnchor(title)) {
        GroupHeader(title)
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
        smallCheckbox = true,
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
            IconActionButton(
                key = AllIconsKeys.General.ArrowUp,
                contentDescription = stringResource(Res.string.server_details_tables_move_up),
                onClick = { onChange(rows.moving(index, index - 1)) },
                focusable = false,
                enabled = index > 0,
            )
            IconActionButton(
                key = AllIconsKeys.General.ArrowDown,
                contentDescription = stringResource(Res.string.server_details_tables_move_down),
                onClick = { onChange(rows.moving(index, index + 1)) },
                focusable = false,
                enabled = index < rows.lastIndex,
            )
            IconActionButton(
                key = AllIconsKeys.General.Copy,
                contentDescription = stringResource(Res.string.server_details_tables_duplicate),
                onClick = { onChange(rows.duplicating(index)) },
                focusable = false,
            )
            IconActionButton(
                key = AllIconsKeys.General.Delete,
                contentDescription = stringResource(Res.string.server_details_tables_remove),
                onClick = { onChange(rows.removing(index)) },
                focusable = false,
                tooltip = { Text(stringResource(Res.string.server_details_tables_remove)) },
                tooltipPlacement =
                    TooltipPlacement.ComponentRect(
                        Alignment.CenterStart,
                        Alignment.CenterStart,
                        offset = DpOffset((-6).dp, 0.dp),
                    ),
            )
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
            DefaultButton(onClick = onAddDefault) {
                Text(stringResource(Res.string.server_details_tables_add_row))
            }
            OutlinedButton(onClick = { pickerOpen = true }) {
                Text(stringResource(Res.string.server_details_tables_add_from_catalog))
            }
        }
        InfoText(hint)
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
