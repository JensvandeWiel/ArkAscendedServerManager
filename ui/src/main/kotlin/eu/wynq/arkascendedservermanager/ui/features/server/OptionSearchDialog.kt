package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_count
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_empty
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_search_label
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_title
import arkascendedservermanager.ui.generated.resources.settings_changed
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiService
import eu.wynq.arkascendedservermanager.ui.components.SearchDialog
import eu.wynq.arkascendedservermanager.ui.features.server.search.OptionSearchEntry
import eu.wynq.arkascendedservermanager.ui.features.server.search.buildOptionSearchEntries
import eu.wynq.arkascendedservermanager.ui.features.server.search.filterOptionSearchEntries
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun OptionSearchDialog(
    onSelect: (OptionSearchEntry) -> Unit,
    onDismiss: () -> Unit,
    currentValue: (OptionSearchEntry) -> String? = { null },
    isChanged: (OptionSearchEntry) -> Boolean = { false },
) {
    var query by remember { mutableStateOf("") }
    val categories = settingsGroups.flatMap { it.categories }.associate { (tab, title) -> tab to stringResource(title) }
    val sections = ServerSection.entries.associateWith { stringResource(it.title) }
    val tabLabels =
        ServerDetailsTab.entries.associateWith { categories[it.shownOn] ?: sections.getValue(it.section) }
    val uiSchema = koinInject<ServerConfigUiService>().schema
    val stateLabels = powerEventStates.associateWith { getPowerStateLabel(it) }
    val entries = remember(uiSchema, stateLabels) { buildOptionSearchEntries(uiSchema, stateLabels) }
    val filtered =
        remember(query, tabLabels, entries, isChanged) {
            // Before anything is typed, the list starts with what this server changed.
            val ordered = if (query.isBlank()) entries.sortedByDescending(isChanged) else entries
            filterOptionSearchEntries(query, ordered, tabLabels)
        }
    val changed = stringResource(Res.string.settings_changed)
    SearchDialog(
        title = stringResource(Res.string.server_details_find_settings_title),
        query = query,
        onQueryChange = { query = it },
        searchLabel = stringResource(Res.string.server_details_find_settings_search_label),
        count =
            if (filtered.isEmpty()) {
                stringResource(Res.string.server_details_find_settings_empty)
            } else {
                stringResource(Res.string.server_details_find_settings_count, filtered.size, entries.size)
            },
        onClose = onDismiss,
        actions = { Button(stringResource(Res.string.action_cancel), onDismiss, variant = ButtonVariant.Outline) },
        onSubmit = { filtered.firstOrNull()?.let(onSelect) },
    ) {
        items(filtered, key = { "${it.tab}:${it.group}:${it.label}" }) { entry ->
            ListItem(
                title = entry.context?.let { "${entry.label} ($it)" } ?: entry.label,
                description = entry.hint,
                onClick = { onSelect(entry) },
                end = {
                    val where = tabLabels[entry.tab] ?: entry.tab.name
                    val mark = changed.takeIf { isChanged(entry) }
                    Text(
                        listOfNotNull(mark, currentValue(entry), where).joinToString(" · "),
                        variant = TextVariant.Muted,
                    )
                },
            )
        }
    }
}
