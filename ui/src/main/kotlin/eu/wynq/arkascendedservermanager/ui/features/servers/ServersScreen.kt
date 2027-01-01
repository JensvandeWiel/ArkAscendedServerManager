@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.action_import
import arkascendedservermanager.ui.generated.resources.page_servers
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_message
import arkascendedservermanager.ui.generated.resources.server_details_delete_dialog_title_format
import arkascendedservermanager.ui.generated.resources.server_import_dialog_title
import arkascendedservermanager.ui.generated.resources.server_import_installation_path_hint
import arkascendedservermanager.ui.generated.resources.server_import_installation_path_label
import arkascendedservermanager.ui.generated.resources.server_import_invalid_installation_path
import arkascendedservermanager.ui.generated.resources.server_import_select_root_folder
import arkascendedservermanager.ui.generated.resources.servers_add
import arkascendedservermanager.ui.generated.resources.servers_empty_description
import arkascendedservermanager.ui.generated.resources.servers_empty_title
import arkascendedservermanager.ui.generated.resources.servers_import
import arkascendedservermanager.ui.generated.resources.servers_more_ways
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.EmptyState
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.components.FormPathField
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.uuid.ExperimentalUuidApi

private val logger = KotlinLogging.logger {}

@Composable
fun ServersScreen(component: ServersComponent) {
    val servers by component.servers.collectAsState()
    val statuses by component.statuses.collectAsState()
    val model by component.model.subscribeAsState()

    if (model.importServersDialogOpen) {
        ImportServerDialog(
            onImport = component::importServer,
            onDismiss = component::onImportServersDialogDismissed,
        )
    }
    model.serverToDelete?.let { server ->
        ConfirmationDialog(
            onConfirm = component::onDeleteConfirmed,
            onDismiss = component::onDeleteDismissed,
            stringResource(Res.string.server_details_delete_dialog_title_format).format(server.profileName),
            stringResource(Res.string.server_details_delete_dialog_message),
        )
    }

    LaunchedEffect(servers.keys) { component.refreshStatuses() }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(rem(1f))) {
        PageHeader(stringResource(Res.string.page_servers)) { AddServerButton(component) }
        if (servers.isEmpty()) {
            EmptyState(
                stringResource(Res.string.servers_empty_title),
                description = stringResource(Res.string.servers_empty_description),
                actions = { AddServerButton(component) },
            )
        } else {
            val title = stringResource(Res.string.page_servers)
            ScrollArea(Modifier.weight(1f).fillMaxWidth()) {
                Column {
                    ItemList(title) {
                        val all = servers.values.toList()
                        all.forEachIndexed { index, server ->
                            key(server.id) {
                                ServerRow(component, server, statuses[server.id], divider = index < all.lastIndex)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddServerButton(component: ServersComponent) {
    val more = stringResource(Res.string.servers_more_ways)
    val import = stringResource(Res.string.servers_import)
    ButtonGroup(more, variant = ButtonVariant.Accent, size = ControlSize.Sm) {
        Button(stringResource(Res.string.servers_add), component::onServerAddClicked)
        Menu(trigger = { IconButton(RuiIcons.ChevronDown, more, it::toggle, variant = ButtonVariant.Accent) }) {
            MenuItem(import, component::onImportServerClicked)
        }
    }
}

private fun isInstalledPath(
    serverInfoService: ServerInfoService,
    path: String?,
): Boolean {
    val normalizedPath = path?.takeIf { it.isNotBlank() } ?: return false
    return serverInfoService
        .isInstalledAtPath(normalizedPath)
        .onFailure { logger.warn(it) { "Invalid installation path input: $normalizedPath" } }
        .getOrDefault(false)
}

@Composable
fun ImportServerDialog(
    onImport: (path: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val invalidInstallationPath = stringResource(Res.string.server_import_invalid_installation_path)
    var path by remember { mutableStateOf<String?>(null) }
    val serverInfoService = koinInject<ServerInfoService>()
    val pathIsInvalid by remember { derivedStateOf { !isInstalledPath(serverInfoService, path) } }

    Dialog(
        open = true,
        onClose = onDismiss,
        title = stringResource(Res.string.server_import_dialog_title),
        description = stringResource(Res.string.server_import_select_root_folder),
        actions = {
            Button(stringResource(Res.string.action_cancel), onDismiss, variant = ButtonVariant.Outline)
            Button(
                stringResource(Res.string.action_import),
                { path?.let(onImport) },
                variant = ButtonVariant.Accent,
                enabled = path != null && !pathIsInvalid,
            )
        },
    ) {
        FormPathField(
            value = path ?: "",
            onValueChange = {
                if (!isInstalledPath(serverInfoService, it)) {
                    ToastBannerManager.show(ToastBannerType.ERROR, invalidInstallationPath)
                } else {
                    path = it
                    onImport(it)
                }
            },
            label = stringResource(Res.string.server_import_installation_path_label),
            hint = stringResource(Res.string.server_import_installation_path_hint),
            error = path != null && pathIsInvalid,
        )
    }
}
