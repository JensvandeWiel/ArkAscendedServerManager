@file:OptIn(ExperimentalUuidApi::class, ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_message
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_target_default
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_title_format
import arkascendedservermanager.ui.generated.resources.server_details_error
import arkascendedservermanager.ui.generated.resources.server_details_error_format
import arkascendedservermanager.ui.generated.resources.server_details_find_settings
import arkascendedservermanager.ui.generated.resources.server_details_not_found
import arkascendedservermanager.ui.generated.resources.server_details_title
import arkascendedservermanager.ui.generated.resources.server_details_title_separator
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiSchemaDto
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiService
import eu.wynq.arkascendedservermanager.appapi.TabRendererDto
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
import org.koin.compose.koinInject
import kotlin.uuid.ExperimentalUuidApi

private val TOOLTIP_OFFSET_X = 6.dp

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
        remember(selectedTab, uiSchema) {
            uiSchema.tabs.mapNotNull { tabSchema ->
                val tabEnum = ServerDetailsTab.entries.firstOrNull { it.name == tabSchema.id } ?: return@mapNotNull null
                TabData.Default(
                    selected = selectedTab == tabEnum,
                    content = { tabState -> SimpleTabContent(label = tabSchema.label, state = tabState) },
                    onClick = { component.selectTab(tabEnum) },
                    closable = false,
                )
            }
        }

    ServerDialogs(model, component, optionSearchOpen, optionSearchNavigation) { optionSearchOpen = false }

    Column(
        modifier =
            Modifier.onPreviewKeyEvent { event ->
                val openSearch = event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.F
                if (openSearch) optionSearchOpen = true
                openSearch
            },
    ) {
        ServerHeaderBar(component, model, onOpenSearch = { optionSearchOpen = true })
        TabStrip(tabs = tabs, style = JewelTheme.defaultTabStyle, modifier = Modifier.fillMaxWidth())
        Column(
            modifier =
                Modifier
                    .padding(8.dp)
                    .weight(1f)
                    .onGloballyPositioned { optionSearchNavigation.viewportTop = it.positionInRoot().y.toInt() },
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
    Row(
        Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(stringResource(Res.string.server_details_title), style = JewelTheme.typography.h2TextStyle)
        Text(stringResource(Res.string.server_details_title_separator), style = JewelTheme.typography.h2TextStyle)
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
                    offset = DpOffset(TOOLTIP_OFFSET_X, 0.dp),
                ),
        )
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onOpenSearch) { Text(stringResource(Res.string.server_details_find_settings)) }
        DefaultButton(onClick = component::saveServer, enabled = model.canSave()) {
            Text(stringResource(Res.string.action_save_server))
        }
        DefaultButton(onClick = component::openDeleteDialog) {
            Text(stringResource(Res.string.action_delete_server))
        }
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
