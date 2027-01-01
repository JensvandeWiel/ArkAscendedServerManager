@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_add_server
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.action_clone_server
import arkascendedservermanager.ui.generated.resources.action_import
import arkascendedservermanager.ui.generated.resources.action_import_server
import arkascendedservermanager.ui.generated.resources.action_kill_server
import arkascendedservermanager.ui.generated.resources.action_start_server
import arkascendedservermanager.ui.generated.resources.action_stop_server
import arkascendedservermanager.ui.generated.resources.page_servers
import arkascendedservermanager.ui.generated.resources.page_servers_empty_state
import arkascendedservermanager.ui.generated.resources.server_import_dialog_title
import arkascendedservermanager.ui.generated.resources.server_import_installation_path_hint
import arkascendedservermanager.ui.generated.resources.server_import_installation_path_label
import arkascendedservermanager.ui.generated.resources.server_import_invalid_installation_path
import arkascendedservermanager.ui.generated.resources.server_import_select_root_folder
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Badge
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Card
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.EmptyState
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Tone
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.ui.components.FormPathField
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.helpers.PreviewWrapper
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val logger = KotlinLogging.logger {}

@Composable
fun ServersScreen(component: ServersComponent) {
    val servers by component.servers.collectAsState()
    val model by component.model.subscribeAsState()

    if (model.importServersDialogOpen) {
        ImportServerDialog(
            onImport = component::importServer,
            onDismiss = component::onImportServersDialogDismissed,
        )
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(rem(1f))) {
        PageHeader(stringResource(Res.string.page_servers)) {
            val add = stringResource(Res.string.action_add_server)
            val import = stringResource(Res.string.action_import_server)
            Tooltip(add) { IconButton(RuiIcons.Plus, add, component::onServerAddClicked, size = ControlSize.Sm) }
            Tooltip(import) {
                IconButton(RuiIcons.Download, import, component::onImportServerClicked, size = ControlSize.Sm)
            }
        }
        if (servers.isEmpty()) {
            EmptyState(stringResource(Res.string.page_servers_empty_state))
        } else {
            val listState = rememberLazyListState()
            ScrollArea(listState, Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                    items(servers.values.toList(), key = { it.id.toString() }) { server ->
                        val powerState by component.getPowerState(server).collectAsState()
                        val installStatus by component.getInstallStatus(server).collectAsState()

                        ServerCard(
                            server = server,
                            powerState = powerState,
                            canStart = component.canStartServer(server, powerState, installStatus),
                            canStop = component.canStopServer(powerState, installStatus),
                            canKill = component.canKillServer(powerState, installStatus),
                            onStart = { component.startServer(server) },
                            onStop = { component.stopServer(server) },
                            onKill = { component.killServer(server) },
                            onClone = { component.cloneServer(server) },
                            onClick = { component.onServerClicked(server) },
                        )
                    }
                }
            }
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

private val PowerState.tone: Tone
    get() =
        when (this) {
            PowerState.Running -> Tone.Success
            PowerState.Starting, PowerState.Stopping -> Tone.Warning
            PowerState.Crashed -> Tone.Error
            PowerState.Stopped, PowerState.Unknown -> Tone.Neutral
        }

@Composable
fun ServerCard(
    server: Server,
    powerState: PowerState = PowerState.Unknown,
    canStart: Boolean = false,
    canStop: Boolean = false,
    canKill: Boolean = false,
    onStart: () -> Unit = {},
    onStop: () -> Unit = {},
    onKill: () -> Unit = {},
    onClone: () -> Unit = {},
    onClick: () -> Unit,
) {
    Card(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heading(server.profileName, Modifier.weight(1f), HeadingScale.Sm)
                Badge(getPowerStateLabel(powerState), tone = powerState.tone)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val clone = stringResource(Res.string.action_clone_server)
                Tooltip(clone) { IconButton(RuiIcons.Copy, clone, onClone, size = ControlSize.Sm) }
                Button(
                    stringResource(Res.string.action_start_server),
                    onStart,
                    variant = ButtonVariant.Accent,
                    size = ControlSize.Sm,
                    enabled = canStart,
                )
                Button(
                    stringResource(Res.string.action_stop_server),
                    onStop,
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                    enabled = canStop,
                )
                Button(
                    stringResource(Res.string.action_kill_server),
                    onKill,
                    variant = ButtonVariant.Danger,
                    size = ControlSize.Sm,
                    enabled = canKill,
                )
            }
        }
    }
}

@Composable
@Preview
private fun ServerCardPreview() {
    val server =
        Server(
            Uuid.random(),
            "Profile Name",
            "Installation Location",
            settings = Settings.createForNewServer(),
            gameUserSettings = GameUserSettings.createForNewServer("Profile Name"),
            game = Game.createForNewServer(),
        )
    PreviewWrapper {
        ServerCard(
            server = server,
            powerState = PowerState.Running,
            canStart = true,
            canStop = true,
            canKill = true,
            onClick = {},
        )
    }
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
