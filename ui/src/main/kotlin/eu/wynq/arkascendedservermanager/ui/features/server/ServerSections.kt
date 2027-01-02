package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.automation_title
import arkascendedservermanager.ui.generated.resources.maintenance_backups
import arkascendedservermanager.ui.generated.resources.server_details_find_settings
import arkascendedservermanager.ui.generated.resources.server_section_config_files
import arkascendedservermanager.ui.generated.resources.server_section_console
import arkascendedservermanager.ui.generated.resources.server_section_overview
import arkascendedservermanager.ui.generated.resources.server_section_settings
import arkascendedservermanager.ui.generated.resources.server_section_tables
import arkascendedservermanager.ui.generated.resources.settings_category_access
import arkascendedservermanager.ui.generated.resources.settings_category_chat
import arkascendedservermanager.ui.generated.resources.settings_category_dinos
import arkascendedservermanager.ui.generated.resources.settings_category_installation
import arkascendedservermanager.ui.generated.resources.settings_category_map
import arkascendedservermanager.ui.generated.resources.settings_category_performance
import arkascendedservermanager.ui.generated.resources.settings_category_players
import arkascendedservermanager.ui.generated.resources.settings_category_rules
import arkascendedservermanager.ui.generated.resources.settings_category_server
import arkascendedservermanager.ui.generated.resources.settings_category_structures
import arkascendedservermanager.ui.generated.resources.settings_category_transfers
import arkascendedservermanager.ui.generated.resources.settings_category_world
import arkascendedservermanager.ui.generated.resources.settings_group_gameplay
import arkascendedservermanager.ui.generated.resources.settings_group_server
import arkascendedservermanager.ui.generated.resources.settings_group_system
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Orientation
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.TabsVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.components.SidePanel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class ServerSection(
    val title: StringResource,
) {
    OVERVIEW(Res.string.server_section_overview),
    SETTINGS(Res.string.server_section_settings),
    TABLES(Res.string.server_section_tables),
    CONFIG_FILES(Res.string.server_section_config_files),
    CONSOLE(Res.string.server_section_console),
    BACKUPS(Res.string.maintenance_backups),
    AUTOMATION(Res.string.automation_title),
}

val ServerDetailsTab.section: ServerSection
    get() =
        when (this) {
            ServerDetailsTab.INFO -> ServerSection.OVERVIEW
            ServerDetailsTab.TABLES -> ServerSection.TABLES
            ServerDetailsTab.CONFIG_EDITOR -> ServerSection.CONFIG_FILES
            ServerDetailsTab.CONSOLE -> ServerSection.CONSOLE
            ServerDetailsTab.BACKUPS -> ServerSection.BACKUPS
            ServerDetailsTab.AUTOMATION -> ServerSection.AUTOMATION
            else -> ServerSection.SETTINGS
        }

internal data class SettingsGroup(
    val title: StringResource,
    val categories: List<Pair<ServerDetailsTab, StringResource>>,
)

internal val settingsGroups =
    listOf(
        SettingsGroup(
            Res.string.settings_group_server,
            listOf(
                ServerDetailsTab.GENERAL to Res.string.settings_category_server,
                ServerDetailsTab.ADMIN_AND_SECURITY to Res.string.settings_category_access,
                ServerDetailsTab.MAP_AND_MODS to Res.string.settings_category_map,
                ServerDetailsTab.TRANSFERS to Res.string.settings_category_transfers,
            ),
        ),
        SettingsGroup(
            Res.string.settings_group_gameplay,
            listOf(
                ServerDetailsTab.ENVIRONMENT to Res.string.settings_category_world,
                ServerDetailsTab.RULES to Res.string.settings_category_rules,
                ServerDetailsTab.PLAYER to Res.string.settings_category_players,
                ServerDetailsTab.DINO_SETTINGS to Res.string.settings_category_dinos,
                ServerDetailsTab.STRUCTURES_AND_ITEMS to Res.string.settings_category_structures,
                ServerDetailsTab.CHAT_AND_HUD to Res.string.settings_category_chat,
            ),
        ),
        SettingsGroup(
            Res.string.settings_group_system,
            listOf(
                ServerDetailsTab.ADVANCED_AND_LAUNCH to Res.string.settings_category_performance,
                ServerDetailsTab.PROFILE to Res.string.settings_category_installation,
            ),
        ),
    )

private const val NAV_WIDTH = 12f

@Composable
internal fun SettingsNav(
    selected: ServerDetailsTab,
    onSelect: (ServerDetailsTab) -> Unit,
    onSearch: () -> Unit,
) {
    val scroll = rememberScrollState()
    // The last group is below the fold in a low window.
    LaunchedEffect(selected) {
        if (settingsGroups.last().categories.any { it.first == selected }) scroll.animateScrollTo(scroll.maxValue)
    }

    SidePanel(NAV_WIDTH) {
        Button(
            stringResource(Res.string.server_details_find_settings),
            onSearch,
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
            fullWidth = true,
        )
        ScrollArea(Modifier.weight(1f).padding(top = Spacing.small), vertical = scroll) {
            Column(
                Modifier.padding(end = Spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            ) {
                TabList(
                    settingsGroups.flatMap { group ->
                        val heading = stringResource(group.title)
                        group.categories.map { (tab, title) -> Option(tab, stringResource(title), group = heading) }
                    },
                    selected,
                    onSelect,
                    Modifier.fillMaxWidth(),
                    orientation = Orientation.Vertical,
                    variant = TabsVariant.Ghost,
                )
            }
        }
    }
}

/** Says which settings category is open. */
@Composable
internal fun CategoryTitle(
    tab: ServerDetailsTab,
    end: @Composable () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Heading(categoryTitle(tab), Modifier.weight(1f), HeadingScale.Md)
        end()
    }
}

@Composable
internal fun categoryTitle(tab: ServerDetailsTab): String =
    settingsGroups
        .flatMap { it.categories }
        .firstOrNull { it.first == tab }
        ?.let { stringResource(it.second) }
        .orEmpty()
