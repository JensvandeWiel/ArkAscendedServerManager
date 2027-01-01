package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_find_settings
import arkascendedservermanager.ui.generated.resources.server_section_config_files
import arkascendedservermanager.ui.generated.resources.server_section_overview
import arkascendedservermanager.ui.generated.resources.server_section_settings
import arkascendedservermanager.ui.generated.resources.server_section_tables
import arkascendedservermanager.ui.generated.resources.settings_category_access
import arkascendedservermanager.ui.generated.resources.settings_category_chat
import arkascendedservermanager.ui.generated.resources.settings_category_dinos
import arkascendedservermanager.ui.generated.resources.settings_category_installation
import arkascendedservermanager.ui.generated.resources.settings_category_management
import arkascendedservermanager.ui.generated.resources.settings_category_performance
import arkascendedservermanager.ui.generated.resources.settings_category_players
import arkascendedservermanager.ui.generated.resources.settings_category_rules
import arkascendedservermanager.ui.generated.resources.settings_category_server
import arkascendedservermanager.ui.generated.resources.settings_category_structures
import arkascendedservermanager.ui.generated.resources.settings_category_world
import arkascendedservermanager.ui.generated.resources.settings_group_gameplay
import arkascendedservermanager.ui.generated.resources.settings_group_server
import arkascendedservermanager.ui.generated.resources.settings_group_system
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.Radius
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.rem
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
}

val ServerDetailsTab.section: ServerSection
    get() =
        when (this) {
            ServerDetailsTab.INFO -> ServerSection.OVERVIEW
            ServerDetailsTab.TABLES -> ServerSection.TABLES
            ServerDetailsTab.CONFIG_EDITOR -> ServerSection.CONFIG_FILES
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
                ServerDetailsTab.MANAGEMENT to Res.string.settings_category_management,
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
private const val SELECTED_TINT = 0.22f

@Composable
internal fun SettingsNav(
    selected: ServerDetailsTab,
    onSelect: (ServerDetailsTab) -> Unit,
    onSearch: () -> Unit,
) {
    Column(
        Modifier
            .width(rem(NAV_WIDTH))
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
    ) {
        Button(
            stringResource(Res.string.server_details_find_settings),
            onSearch,
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
            fullWidth = true,
        )
        settingsGroups.forEach { group ->
            Text(
                stringResource(group.title),
                Modifier.padding(top = Spacing.small, start = Spacing.small),
                scale = TextScale.Sm,
                variant = TextVariant.Muted,
            )
            group.categories.forEach { (tab, title) ->
                val on = tab == selected
                Text(
                    stringResource(title),
                    Modifier
                        .fillMaxWidth()
                        .clip(Radius.md)
                        .background(
                            if (on) RuiTheme.colors.accent.copy(alpha = SELECTED_TINT) else Color.Transparent,
                        ).selectable(selected = on) { onSelect(tab) }
                        .padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
                    scale = TextScale.Sm,
                )
            }
        }
    }
}
