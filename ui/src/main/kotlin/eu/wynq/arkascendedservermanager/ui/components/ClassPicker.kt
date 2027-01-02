package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_cancel
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_custom
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_search
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_title
import arkascendedservermanager.ui.generated.resources.server_details_tables_class_required
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.InputGroup
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.appapi.catalog.searchCatalog
import org.jetbrains.compose.resources.stringResource

/**
 * A free-text class-name field with a catalog search button.  The text field is
 * always editable, so modded/custom class names are never blocked by the
 * catalog.
 */
@Composable
fun ClassNameCell(
    value: String,
    onValueChange: (String) -> Unit,
    entries: List<CatalogEntry>,
    modifier: Modifier = Modifier,
    entryValue: (CatalogEntry) -> String = { it.className },
    title: String = stringResource(Res.string.server_details_tables_catalog_title),
    placeholder: String = stringResource(Res.string.server_details_tables_class_required),
) {
    var dialogOpen by remember { mutableStateOf(false) }

    val search = stringResource(Res.string.server_details_tables_catalog_title)
    // The typed text is kept while the model catches up.
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (text != value) text = value }

    InputGroup(
        label = title,
        modifier = modifier.fillMaxWidth(),
        hideLabel = true,
    ) {
        Input(
            value = text,
            onValueChange = {
                text = it
                onValueChange(it)
            },
            label = title,
            modifier = Modifier.weight(1f),
            hideLabel = true,
            placeholder = placeholder,
            size = ControlSize.Sm,
        )
        IconButton(
            RuiIcons.Search,
            search,
            { dialogOpen = true },
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
        )
    }

    if (dialogOpen) {
        ClassPickerDialog(
            title = title,
            entries = entries,
            onSelect = { entry ->
                onValueChange(entryValue(entry))
                dialogOpen = false
            },
            onDismiss = { dialogOpen = false },
        )
    }
}

@Composable
fun ClassPickerDialog(
    title: String,
    entries: List<CatalogEntry>,
    onSelect: (CatalogEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, entries) { searchCatalog(entries, query) }

    SearchDialog(
        title = title,
        query = query,
        onQueryChange = { query = it },
        searchLabel = stringResource(Res.string.server_details_tables_catalog_search),
        count = "${filtered.size} / ${entries.size}",
        onClose = onDismiss,
        actions = {
            Button(
                text = stringResource(Res.string.server_details_tables_catalog_custom),
                onClick = { onSelect(CatalogEntry(name = query, className = query.trim(), category = null)) },
                variant = ButtonVariant.Outline,
                enabled = query.isNotBlank(),
            )
            Button(stringResource(Res.string.server_details_tables_catalog_cancel), onDismiss)
        },
    ) {
        items(filtered, key = { it.className }) { entry ->
            ListItem(
                title = entry.name,
                description = entry.className,
                onClick = { onSelect(entry) },
                end = { entry.category?.let { Text(it, variant = TextVariant.Muted) } },
            )
        }
    }
}
