package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.server_details_admin_and_security_tab
import arkascendedservermanager.ui.generated.resources.server_details_advanced_and_launch_tab
import arkascendedservermanager.ui.generated.resources.server_details_chat_and_hud_tab
import arkascendedservermanager.ui.generated.resources.server_details_dino_settings_tab
import arkascendedservermanager.ui.generated.resources.server_details_environment_tab
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_count
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_empty
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_search_label
import arkascendedservermanager.ui.generated.resources.server_details_find_settings_title
import arkascendedservermanager.ui.generated.resources.server_details_general_tab
import arkascendedservermanager.ui.generated.resources.server_details_info_tab
import arkascendedservermanager.ui.generated.resources.server_details_management_tab
import arkascendedservermanager.ui.generated.resources.server_details_player_tab
import arkascendedservermanager.ui.generated.resources.server_details_profile_tab
import arkascendedservermanager.ui.generated.resources.server_details_rules_tab
import arkascendedservermanager.ui.generated.resources.server_details_structures_and_items_tab
import arkascendedservermanager.ui.generated.resources.server_details_tables_tab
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
) {
    var query by remember { mutableStateOf("") }
    val tabLabels =
        ServerDetailsTab.entries.associateWith { tab ->
            when (tab) {
                ServerDetailsTab.INFO -> stringResource(Res.string.server_details_info_tab)
                ServerDetailsTab.GENERAL -> stringResource(Res.string.server_details_general_tab)
                ServerDetailsTab.PROFILE -> stringResource(Res.string.server_details_profile_tab)
                ServerDetailsTab.MANAGEMENT -> stringResource(Res.string.server_details_management_tab)
                ServerDetailsTab.ENVIRONMENT -> stringResource(Res.string.server_details_environment_tab)
                ServerDetailsTab.RULES -> stringResource(Res.string.server_details_rules_tab)
                ServerDetailsTab.PLAYER -> stringResource(Res.string.server_details_player_tab)
                ServerDetailsTab.DINO_SETTINGS -> stringResource(Res.string.server_details_dino_settings_tab)
                ServerDetailsTab.TABLES -> stringResource(Res.string.server_details_tables_tab)
                ServerDetailsTab.STRUCTURES_AND_ITEMS ->
                    stringResource(
                        Res.string.server_details_structures_and_items_tab,
                    )
                ServerDetailsTab.ADMIN_AND_SECURITY -> stringResource(Res.string.server_details_admin_and_security_tab)
                ServerDetailsTab.ADVANCED_AND_LAUNCH ->
                    stringResource(
                        Res.string.server_details_advanced_and_launch_tab,
                    )
                ServerDetailsTab.CHAT_AND_HUD -> stringResource(Res.string.server_details_chat_and_hud_tab)
                ServerDetailsTab.CONFIG_EDITOR -> "Config Editor"
            }
        }
    val uiSchema = koinInject<ServerConfigUiService>().schema
    val stateLabels = powerEventStates.associateWith { getPowerStateLabel(it) }
    val entries = remember(uiSchema, stateLabels) { buildOptionSearchEntries(uiSchema, stateLabels) }
    val filtered =
        remember(query, tabLabels, entries) {
            filterOptionSearchEntries(query, entries, tabLabels)
        }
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
    ) {
        items(filtered, key = { "${it.tab}:${it.group}:${it.label}" }) { entry ->
            ListItem(
                title = entry.context?.let { "${entry.label} ($it)" } ?: entry.label,
                description = entry.hint,
                onClick = { onSelect(entry) },
                end = { Text(tabLabels[entry.tab] ?: entry.tab.name, variant = TextVariant.Muted) },
            )
        }
    }
}
