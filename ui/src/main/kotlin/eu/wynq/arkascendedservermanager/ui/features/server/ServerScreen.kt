@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.delete_server_message
import arkascendedservermanager.ui.generated.resources.delete_server_title
import arkascendedservermanager.ui.generated.resources.server_details_error
import arkascendedservermanager.ui.generated.resources.server_details_error_format
import arkascendedservermanager.ui.generated.resources.server_details_not_found
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.Text
import eu.wynq.arkascendedservermanager.appapi.catalogue.settingCatalogue
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.validation.issues
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.components.LocalContentToEdge
import eu.wynq.arkascendedservermanager.ui.components.LocalIssues
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.components.OptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.features.automation.AutomationsPage
import eu.wynq.arkascendedservermanager.ui.features.backups.BackupList
import eu.wynq.arkascendedservermanager.ui.features.console.ConsoleContent
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun ServerScreen(component: ServerComponent) {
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

    ServerDialogs(model, component, optionSearchOpen, optionSearchNavigation) { optionSearchOpen = false }

    var settingsTab by remember { mutableStateOf(ServerDetailsTab.GENERAL) }
    if (selectedTab.section == ServerSection.SETTINGS) settingsTab = selectedTab

    // Not the preview key event: the config editor has a Ctrl+F of its own and gets it first.
    Column(
        modifier =
            Modifier.fillMaxSize().onKeyEvent { event ->
                val openSearch = event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.F
                if (openSearch) optionSearchOpen = true
                openSearch
            },
    ) {
        ServerHeader(component)
        Spacer(Modifier.height(Spacing.medium))
        ServerTabs(component, selectedTab, settingsTab)
        CompositionLocalProvider(LocalContentToEdge provides !model.isDirty()) {
            ServerBody(component, model, error, selectedTab, optionSearchNavigation, Modifier.weight(1f)) {
                optionSearchOpen = true
            }
        }
        ServerSaveBar(component)
    }
}

@Composable
private fun ServerTabs(
    component: ServerComponent,
    selectedTab: ServerDetailsTab,
    settingsTab: ServerDetailsTab,
) {
    TabList(
        ServerSection.entries.map { Option(it, stringResource(it.title)) },
        selectedTab.section,
        { section ->
            component.selectTab(
                when (section) {
                    ServerSection.OVERVIEW -> ServerDetailsTab.INFO
                    ServerSection.SETTINGS -> settingsTab
                    ServerSection.TABLES -> ServerDetailsTab.TABLES
                    ServerSection.CONFIG_FILES -> ServerDetailsTab.CONFIG_EDITOR
                    ServerSection.CONSOLE -> ServerDetailsTab.CONSOLE
                    ServerSection.BACKUPS -> ServerDetailsTab.BACKUPS
                    ServerSection.AUTOMATION -> ServerDetailsTab.AUTOMATION
                },
            )
        },
        Modifier.fillMaxWidth(),
    )
}

/** The side list of the settings, and what the chosen tab shows. */
@Composable
private fun ServerBody(
    component: ServerComponent,
    model: ServerModel,
    error: String?,
    selectedTab: ServerDetailsTab,
    optionSearchNavigation: OptionSearchNavigation,
    modifier: Modifier,
    onSearch: () -> Unit,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        if (selectedTab.section == ServerSection.SETTINGS) {
            SettingsNav(selectedTab, component::selectTab, onSearch)
        }
        // Tables and the console bring their own side list, which has to reach the tab line.
        val ownList = selectedTab.section == ServerSection.TABLES || selectedTab.section == ServerSection.CONSOLE
        val top = if (ownList) 0.dp else Spacing.medium
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(top = top)
                    .onGloballyPositioned {
                        optionSearchNavigation.viewportTop = it.positionInRoot().y.toInt()
                    },
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            val section = selectedTab.section
            val banner = section == ServerSection.SETTINGS || section == ServerSection.TABLES
            ClusterSharedSettings(component, banner) {
                val issues = remember(model.server) { model.server?.issues().orEmpty() }
                CompositionLocalProvider(LocalIssues provides issues) {
                    ServerActiveTabBody(component, model, error, selectedTab, optionSearchNavigation)
                }
            }
        }
    }
}

@Composable
private fun ServerDialogs(
    model: ServerModel,
    component: ServerComponent,
    optionSearchOpen: Boolean,
    optionSearchNavigation: OptionSearchNavigation,
    onDismissSearch: () -> Unit,
) {
    if (model.deleteDialogOpen) {
        ConfirmationDialog(
            onConfirm = component::onDeletionDialogConfirmed,
            onDismiss = component::onDeletionDialogDismissed,
            stringResource(Res.string.delete_server_title, model.initialServer?.profileName.orEmpty()),
            stringResource(Res.string.delete_server_message, model.initialServer?.installationLocation.orEmpty()),
        )
    }
    if (optionSearchOpen) {
        OptionSearchDialog(
            onSelect = { entry ->
                optionSearchNavigation.select(entry.tab.name, entry.label, entry.group)
                component.selectTab(entry.tab)
                onDismissSearch()
            },
            onDismiss = onDismissSearch,
            currentValue = currentValues(model.server),
            isChanged = changedSettings(model.server),
        )
    }
}

@Composable
private fun ServerActiveTabBody(
    component: ServerComponent,
    model: ServerModel,
    error: String?,
    selectedTab: ServerDetailsTab,
    optionSearchNavigation: OptionSearchNavigation,
) {
    val loadedServer = model.initialServer
    if (loadedServer != null) {
        CompositionLocalProvider(LocalOptionSearchNavigation provides optionSearchNavigation) {
            when (selectedTab) {
                ServerDetailsTab.INFO -> InfoTabContent(component)
                ServerDetailsTab.PROFILE -> ProfileTabContent(component)
                ServerDetailsTab.BACKUPS -> ServerPage { BackupList(Scope.Server(loadedServer.id.toString())) }
                ServerDetailsTab.AUTOMATION ->
                    ServerPage { AutomationsPage(Scope.Server(loadedServer.id.toString())) }
                ServerDetailsTab.TABLES -> TablesTabContent(component)
                ServerDetailsTab.CONFIG_EDITOR -> ConfigEditorTabContent(component)
                ServerDetailsTab.CONSOLE ->
                    ConsoleContent(
                        component.console,
                        rconEnabled = loadedServer.settings.administration.rconEnabled,
                        metrics = remember(loadedServer) { component.power.metrics(loadedServer) },
                        slots = loadedServer.settings.administration.slots,
                        onOpenSettings = component::selectGeneralTab,
                    )
                else ->
                    CategoryContent(
                        component,
                        selectedTab,
                        settingCatalogue.filter { ServerDetailsTab.valueOf(it.category.name) == selectedTab },
                    )
            }
        }
    } else if (error != null) {
        Text(
            stringResource(
                Res.string.server_details_error_format,
                stringResource(Res.string.server_details_error),
                error,
            ),
        )
    } else {
        Text(stringResource(Res.string.server_details_not_found))
    }
}

@Composable
private fun ServerPage(content: @Composable () -> Unit) {
    ScrollArea(Modifier.fillMaxSize()) {
        Column(Modifier.padding(end = Spacing.medium)) { content() }
    }
}
