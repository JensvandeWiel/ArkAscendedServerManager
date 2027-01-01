@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server.tables

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_add_from_catalog
import arkascendedservermanager.ui.generated.resources.server_details_tables_add_row
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_title
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.ui.components.ClassPickerDialog
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.optionSearchAnchor
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SearchableGroupHeader(title: String) {
    Box(Modifier.fillMaxWidth().optionSearchAnchor(title)) {
        Heading(title, scale = HeadingScale.Md)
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

/** What the table is about, with the ways to add a row to it. */
@Composable
internal fun AddRowButtons(
    hint: String,
    onAddDefault: () -> Unit,
    entries: List<CatalogEntry> = emptyList(),
    onAddFromCatalog: (CatalogEntry) -> Unit = {},
) {
    var pickerOpen by remember { mutableStateOf(false) }
    val addRow = stringResource(Res.string.server_details_tables_add_row)
    val fromCatalog = stringResource(Res.string.server_details_tables_add_from_catalog)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(hint, Modifier.weight(1f), variant = TextVariant.Muted)
        if (entries.isEmpty()) {
            Button(addRow, onAddDefault, variant = ButtonVariant.Accent, size = ControlSize.Sm)
        } else {
            ButtonGroup(fromCatalog, variant = ButtonVariant.Accent, size = ControlSize.Sm) {
                Button(fromCatalog, { pickerOpen = true })
                Menu(
                    trigger = {
                        IconButton(RuiIcons.ChevronDown, addRow, it::toggle, variant = ButtonVariant.Accent)
                    },
                ) {
                    MenuItem(addRow, onAddDefault)
                }
            }
        }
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
