@file:OptIn(ExperimentalUuidApi::class, ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_delete_server
import arkascendedservermanager.ui.generated.resources.action_save_server
import arkascendedservermanager.ui.generated.resources.server_details_admin_and_security_tab
import arkascendedservermanager.ui.generated.resources.server_details_advanced_and_launch_tab
import arkascendedservermanager.ui.generated.resources.server_details_chat_and_hud_tab
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_message
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_target_default
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_title_format
import arkascendedservermanager.ui.generated.resources.server_details_dino_settings_tab
import arkascendedservermanager.ui.generated.resources.server_details_environment_tab
import arkascendedservermanager.ui.generated.resources.server_details_error
import arkascendedservermanager.ui.generated.resources.server_details_error_format
import arkascendedservermanager.ui.generated.resources.server_details_find_settings
import arkascendedservermanager.ui.generated.resources.server_details_general_tab
import arkascendedservermanager.ui.generated.resources.server_details_info_tab
import arkascendedservermanager.ui.generated.resources.server_details_management_tab
import arkascendedservermanager.ui.generated.resources.server_details_not_found
import arkascendedservermanager.ui.generated.resources.server_details_player_tab
import arkascendedservermanager.ui.generated.resources.server_details_profile_tab
import arkascendedservermanager.ui.generated.resources.server_details_structures_and_items_tab
import arkascendedservermanager.ui.generated.resources.server_details_tables_tab
import arkascendedservermanager.ui.generated.resources.server_details_title
import arkascendedservermanager.ui.generated.resources.server_details_title_separator
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.components.OptionSearchNavigation
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.IconActionButton
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.SimpleTabContent
import org.jetbrains.jewel.ui.component.TabData
import org.jetbrains.jewel.ui.component.TabStrip
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.icons.AllIconsKeys
import org.jetbrains.jewel.ui.theme.defaultTabStyle
import org.jetbrains.jewel.ui.typography
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun ServerScreen(component: ServerComponent) {
    val title = stringResource(Res.string.server_details_title)
    val titleSeparator = stringResource(Res.string.server_details_title_separator)
    val notFoundLabel = stringResource(Res.string.server_details_not_found)
    val errorLabel = stringResource(Res.string.server_details_error)
    val infoTabLabel = stringResource(Res.string.server_details_info_tab)
    val generalTabLabel = stringResource(Res.string.server_details_general_tab)
    val profileTabLabel = stringResource(Res.string.server_details_profile_tab)
    val managementTabLabel = stringResource(Res.string.server_details_management_tab)
    val environmentTabLabel = stringResource(Res.string.server_details_environment_tab)
    val playerTabLabel = stringResource(Res.string.server_details_player_tab)
    val dinoSettingsTabLabel = stringResource(Res.string.server_details_dino_settings_tab)
    val tablesTabLabel = stringResource(Res.string.server_details_tables_tab)
    val chatAndHudTabLabel = stringResource(Res.string.server_details_chat_and_hud_tab)
    val structuresAndItemsTabLabel = stringResource(Res.string.server_details_structures_and_items_tab)
    val adminAndSecurityTabLabel = stringResource(Res.string.server_details_admin_and_security_tab)
    val advancedAndLaunchTabLabel = stringResource(Res.string.server_details_advanced_and_launch_tab)
    val saveServerLabel = stringResource(Res.string.action_save_server)
    val deleteServerLabel = stringResource(Res.string.action_delete_server)
    val findSettingsLabel = stringResource(Res.string.server_details_find_settings)
    val deleteDialogTitleFormat = stringResource(Res.string.server_details_delete_dialog_title_format)
    val deleteDialogMessage = stringResource(Res.string.server_details_delete_dialog_message)
    val deleteDialogDefaultTarget = stringResource(Res.string.server_details_delete_dialog_target_default)
    val model by component.model.subscribeAsState()
    val error by component.error.collectAsState()
    val selectedTab by component.selectedTab.subscribeAsState()
    var optionSearchOpen by remember { mutableStateOf(false) }
    val optionSearchNavigation = remember { OptionSearchNavigation() }

    LaunchedEffect(selectedTab) {
        optionSearchNavigation.scrollState.scrollTo(0)
        if (optionSearchNavigation.targetTabName != selectedTab.name) {
            optionSearchNavigation.clear()
        }
    }
    val tabs =
        remember(
            selectedTab,
            infoTabLabel,
            generalTabLabel,
            profileTabLabel,
            managementTabLabel,
            environmentTabLabel,
            playerTabLabel,
            dinoSettingsTabLabel,
            tablesTabLabel,
            chatAndHudTabLabel,
            structuresAndItemsTabLabel,
            adminAndSecurityTabLabel,
            advancedAndLaunchTabLabel,
        ) {
            listOf(
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.INFO,
                    content = { tabState ->
                        SimpleTabContent(label = infoTabLabel, state = tabState)
                    },
                    onClick = component::selectInfoTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.PROFILE,
                    content = { tabState ->
                        SimpleTabContent(label = profileTabLabel, state = tabState)
                    },
                    onClick = component::selectProfileTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.GENERAL,
                    content = { tabState ->
                        SimpleTabContent(label = generalTabLabel, state = tabState)
                    },
                    onClick = component::selectGeneralTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.MANAGEMENT,
                    content = { tabState ->
                        SimpleTabContent(label = managementTabLabel, state = tabState)
                    },
                    onClick = component::selectManagementTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.ENVIRONMENT,
                    content = { tabState ->
                        SimpleTabContent(label = environmentTabLabel, state = tabState)
                    },
                    onClick = component::selectEnvironmentTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.RULES,
                    content = { tabState ->
                        SimpleTabContent(label = "Rules", state = tabState)
                    },
                    onClick = component::selectRulesTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.PLAYER,
                    content = { tabState ->
                        SimpleTabContent(label = playerTabLabel, state = tabState)
                    },
                    onClick = component::selectPlayerTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.DINO_SETTINGS,
                    content = { tabState ->
                        SimpleTabContent(label = dinoSettingsTabLabel, state = tabState)
                    },
                    onClick = component::selectDinoSettingsTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.TABLES,
                    content = { tabState ->
                        SimpleTabContent(label = tablesTabLabel, state = tabState)
                    },
                    onClick = component::selectTablesTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.STRUCTURES_AND_ITEMS,
                    content = { tabState ->
                        SimpleTabContent(label = structuresAndItemsTabLabel, state = tabState)
                    },
                    onClick = component::selectStructuresAndItemsTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.ADMIN_AND_SECURITY,
                    content = { tabState ->
                        SimpleTabContent(label = adminAndSecurityTabLabel, state = tabState)
                    },
                    onClick = component::selectAdminAndSecurityTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.ADVANCED_AND_LAUNCH,
                    content = { tabState ->
                        SimpleTabContent(label = advancedAndLaunchTabLabel, state = tabState)
                    },
                    onClick = component::selectAdvancedAndLaunchTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.CHAT_AND_HUD,
                    content = { tabState ->
                        SimpleTabContent(label = chatAndHudTabLabel, state = tabState)
                    },
                    onClick = component::selectChatAndHudTab,
                    closable = false,
                ),
                TabData.Default(
                    selected = selectedTab == ServerDetailsTab.CONFIG_EDITOR,
                    content = { tabState ->
                        SimpleTabContent(label = "Config Editor", state = tabState)
                    },
                    onClick = component::selectConfigEditorTab,
                    closable = false,
                ),
            )
        }

    if (model.deleteDialogOpen) {
        ConfirmationDialog(
            onConfirm = component::onDeletionDialogConfirmed,
            onDismiss = component::onDeletionDialogDismissed,
            deleteDialogTitleFormat.format(model.initialServer?.profileName ?: deleteDialogDefaultTarget),
            deleteDialogMessage,
        )
    }

    if (optionSearchOpen) {
        OptionSearchDialog(
            onSelect = { entry ->
                optionSearchNavigation.select(entry.tab.name, entry.label)
                component.selectTab(entry.tab)
                optionSearchOpen = false
            },
            onDismiss = { optionSearchOpen = false },
        )
    }

    Column(
        modifier =
            Modifier.onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.F) {
                    optionSearchOpen = true
                    true
                } else {
                    false
                }
            },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = JewelTheme.typography.h2TextStyle)
            Text(titleSeparator, style = JewelTheme.typography.h2TextStyle)
            Text(model.initialServer?.profileName ?: "", style = JewelTheme.typography.h2TextStyle)
            IconActionButton(
                AllIconsKeys.Ide.External_link_arrow,
                null,
                onClick = component::openServerDir,
                focusable = false,
                tooltip = { Text("Open server directory") },
                tooltipPlacement =
                    TooltipPlacement.ComponentRect(
                        Alignment.CenterEnd,
                        Alignment.CenterEnd,
                        offset = DpOffset((6).dp, 0.dp),
                    ),
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { optionSearchOpen = true }) {
                Text(findSettingsLabel)
            }
            DefaultButton(onClick = component::saveServer, enabled = model.canSave()) {
                Text(saveServerLabel)
            }
            DefaultButton(onClick = component::openDeleteDialog) {
                Text(deleteServerLabel)
            }
        }
        TabStrip(
            tabs = tabs,
            style = JewelTheme.defaultTabStyle,
            modifier = Modifier.fillMaxWidth(),
        )
        Column(
            modifier =
                Modifier
                    .padding(8.dp)
                    .onGloballyPositioned { coordinates ->
                        optionSearchNavigation.viewportTop = coordinates.positionInRoot().y.toInt()
                    },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val loadedServer = model.initialServer
            if (loadedServer != null) {
                CompositionLocalProvider(LocalOptionSearchNavigation provides optionSearchNavigation) {
                    when (selectedTab) {
                        ServerDetailsTab.INFO -> {
                            InfoTabContent(component)
                        }

                        ServerDetailsTab.GENERAL -> {
                            GeneralTabContent(component)
                        }

                        ServerDetailsTab.PROFILE -> {
                            ProfileTabContent(component)
                        }

                        ServerDetailsTab.MANAGEMENT -> {
                            ManagementTabContent(component)
                        }

                        ServerDetailsTab.ENVIRONMENT -> {
                            EnvironmentTabContent(component)
                        }

                        ServerDetailsTab.RULES -> {
                            RulesTabContent(component)
                        }

                        ServerDetailsTab.PLAYER -> {
                            PlayerTabContent(component)
                        }

                        ServerDetailsTab.DINO_SETTINGS -> {
                            DinoSettingsTabContent(component)
                        }

                        ServerDetailsTab.TABLES -> {
                            TablesTabContent(component)
                        }

                        ServerDetailsTab.CHAT_AND_HUD -> {
                            ChatAndHudTabContent(component)
                        }

                        ServerDetailsTab.STRUCTURES_AND_ITEMS -> {
                            StructuresAndItemsTabContent(component)
                        }

                        ServerDetailsTab.ADMIN_AND_SECURITY -> {
                            AdminAndSecurityTabContent(component)
                        }

                        ServerDetailsTab.ADVANCED_AND_LAUNCH -> {
                            AdvancedAndLaunchTabContent(component)
                        }

                        ServerDetailsTab.CONFIG_EDITOR -> {
                            ConfigEditorTabContent(component)
                        }
                    }
                }
            } else if (error != null) {
                Text(stringResource(Res.string.server_details_error_format, errorLabel, error ?: ""))
            } else {
                Text(notFoundLabel)
            }
        }
    }
}
