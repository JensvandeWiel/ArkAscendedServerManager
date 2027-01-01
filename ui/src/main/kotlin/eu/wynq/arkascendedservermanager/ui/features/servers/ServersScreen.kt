@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.action_import
import arkascendedservermanager.ui.generated.resources.delete_server_message
import arkascendedservermanager.ui.generated.resources.delete_server_title
import arkascendedservermanager.ui.generated.resources.page_servers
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
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.components.FormPathField
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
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
    if (model.newServerDialogOpen) {
        NewServerDialog(
            dataPath = component.dataPath,
            isTaken = component::isFolderTaken,
            onCreate = component::createServer,
            onDismiss = component::onNewServerDialogDismissed,
        )
    }
    model.serverToDelete?.let { server ->
        ConfirmationDialog(
            onConfirm = component::onDeleteConfirmed,
            onDismiss = component::onDeleteDismissed,
            stringResource(Res.string.delete_server_title, server.profileName),
            stringResource(Res.string.delete_server_message, server.installationLocation),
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
            ScrollArea(Modifier.weight(1f).fillMaxWidth()) {
                ServerTable(component, servers.values.toList(), statuses)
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
    var path by remember { mutableStateOf("") }
    val serverInfoService = koinInject<ServerInfoService>()
    val valid = remember(path) { isInstalledPath(serverInfoService, path) }
    val invalid = path.isNotEmpty() && !valid

    Dialog(
        open = true,
        onClose = onDismiss,
        title = stringResource(Res.string.server_import_dialog_title),
        description = stringResource(Res.string.server_import_select_root_folder),
        actions = {
            Button(stringResource(Res.string.action_cancel), onDismiss, variant = ButtonVariant.Outline)
            Button(
                stringResource(Res.string.action_import),
                { onImport(path) },
                variant = ButtonVariant.Accent,
                enabled = valid,
            )
        },
    ) {
        FormPathField(
            value = path,
            onValueChange = { path = it },
            label = stringResource(Res.string.server_import_installation_path_label),
            // The error stands where the hint was.
            hint =
                if (invalid) {
                    invalidInstallationPath
                } else {
                    stringResource(
                        Res.string.server_import_installation_path_hint,
                    )
                },
            error = invalid,
        )
    }
}
