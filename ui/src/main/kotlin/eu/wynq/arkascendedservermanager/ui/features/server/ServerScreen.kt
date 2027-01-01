@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import arkascendedservermanager.ui.generated.resources.action_delete_server
import arkascendedservermanager.ui.generated.resources.action_save_server
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_message
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_target_default
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_title_format
import arkascendedservermanager.ui.generated.resources.server_details_error
import arkascendedservermanager.ui.generated.resources.server_details_error_format
import arkascendedservermanager.ui.generated.resources.server_details_find_settings
import arkascendedservermanager.ui.generated.resources.server_details_not_found
import arkascendedservermanager.ui.generated.resources.server_details_open_directory
import arkascendedservermanager.ui.generated.resources.server_details_title
import arkascendedservermanager.ui.generated.resources.server_details_title_separator
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiSchemaDto
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiService
import eu.wynq.arkascendedservermanager.appapi.TabRendererDto
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.components.OptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.theme.AasmIcons
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun ServerScreen(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val error by component.error.collectAsState()
    val selectedTab by component.selectedTab.subscribeAsState()
    var optionSearchOpen by remember { mutableStateOf(false) }
    val optionSearchNavigation = remember { OptionSearchNavigation() }
    val uiSchema = koinInject<ServerConfigUiService>().schema

    LaunchedEffect(selectedTab) {
        optionSearchNavigation.scrollState.scrollTo(0)
        if (optionSearchNavigation.targetTabName != selectedTab.name) {
            optionSearchNavigation.clear()
        }
    }

    val tabs =
        uiSchema.tabs.mapNotNull { tabSchema ->
            val tab = ServerDetailsTab.entries.firstOrNull { it.name == tabSchema.id } ?: return@mapNotNull null
            Option(tab, tabSchema.label)
        }

    ServerDialogs(model, component, optionSearchOpen, optionSearchNavigation) { optionSearchOpen = false }

    // Not the preview key event: the config editor has a Ctrl+F of its own and gets it first.
    Column(
        modifier =
            Modifier.onKeyEvent { event ->
                val openSearch = event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.F
                if (openSearch) optionSearchOpen = true
                openSearch
            },
    ) {
        ServerHeaderBar(component, model, onOpenSearch = { optionSearchOpen = true })
        TabList(tabs, selectedTab, component::selectTab, Modifier.fillMaxWidth())
        Column(
            modifier =
                Modifier
                    .padding(8.dp)
                    .weight(1f)
                    .onGloballyPositioned { optionSearchNavigation.viewportTop = it.positionInRoot().y.toInt() },
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            ServerActiveTabBody(component, model, error, selectedTab, uiSchema, optionSearchNavigation)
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
        val defaultTarget = stringResource(Res.string.server_details_delete_dialog_target_default)
        ConfirmationDialog(
            onConfirm = component::onDeletionDialogConfirmed,
            onDismiss = component::onDeletionDialogDismissed,
            stringResource(Res.string.server_details_delete_dialog_title_format)
                .format(model.initialServer?.profileName ?: defaultTarget),
            stringResource(Res.string.server_details_delete_dialog_message),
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
        )
    }
}

@Composable
private fun ServerHeaderBar(
    component: ServerComponent,
    model: ServerModel,
    onOpenSearch: () -> Unit,
) {
    val title =
        listOf(
            stringResource(Res.string.server_details_title),
            stringResource(Res.string.server_details_title_separator),
            model.initialServer?.profileName.orEmpty(),
        ).joinToString(" ")
    PageHeader(title, Modifier.padding(bottom = Spacing.small)) {
        val openDirectory = stringResource(Res.string.server_details_open_directory)
        Tooltip(openDirectory) {
            IconButton(AasmIcons.ExternalLink, openDirectory, component::openServerDir, size = ControlSize.Sm)
        }
        Button(
            stringResource(Res.string.server_details_find_settings),
            onOpenSearch,
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
        )
        Button(
            stringResource(Res.string.action_save_server),
            component::saveServer,
            variant = ButtonVariant.Accent,
            size = ControlSize.Sm,
            enabled = model.canSave(),
        )
        Button(
            stringResource(Res.string.action_delete_server),
            component::openDeleteDialog,
            variant = ButtonVariant.Danger,
            size = ControlSize.Sm,
        )
    }
}

@Composable
private fun ServerActiveTabBody(
    component: ServerComponent,
    model: ServerModel,
    error: String?,
    selectedTab: ServerDetailsTab,
    uiSchema: ServerConfigUiSchemaDto,
    optionSearchNavigation: OptionSearchNavigation,
) {
    val loadedServer = model.initialServer
    if (loadedServer != null) {
        CompositionLocalProvider(LocalOptionSearchNavigation provides optionSearchNavigation) {
            val activeSchema = uiSchema.tabs.firstOrNull { it.id == selectedTab.name }
            if (activeSchema != null && activeSchema.renderer == TabRendererDto.SCHEMA) {
                SchemaTabContent(component, activeSchema)
            } else {
                when (selectedTab) {
                    ServerDetailsTab.INFO -> InfoTabContent(component)
                    ServerDetailsTab.GENERAL -> GeneralTabContent(component)
                    ServerDetailsTab.PROFILE -> ProfileTabContent(component)
                    ServerDetailsTab.TABLES -> TablesTabContent(component)
                    ServerDetailsTab.CONFIG_EDITOR -> ConfigEditorTabContent(component)
                    else -> Text("Missing tab schema for $selectedTab")
                }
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
