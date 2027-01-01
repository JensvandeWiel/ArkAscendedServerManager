@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_clone_server
import arkascendedservermanager.ui.generated.resources.header_force_kill
import arkascendedservermanager.ui.generated.resources.header_more_actions
import arkascendedservermanager.ui.generated.resources.header_power_actions
import arkascendedservermanager.ui.generated.resources.header_start
import arkascendedservermanager.ui.generated.resources.header_stop
import arkascendedservermanager.ui.generated.resources.server_details_open_directory
import arkascendedservermanager.ui.generated.resources.server_details_progress_busy
import arkascendedservermanager.ui.generated.resources.server_details_progress_format
import arkascendedservermanager.ui.generated.resources.server_details_version_value_format
import arkascendedservermanager.ui.generated.resources.servers_delete
import arkascendedservermanager.ui.generated.resources.servers_install
import arkascendedservermanager.ui.generated.resources.servers_mods_format
import arkascendedservermanager.ui.generated.resources.servers_no_cluster
import arkascendedservermanager.ui.generated.resources.servers_not_installed
import arkascendedservermanager.ui.generated.resources.servers_port_format
import arkascendedservermanager.ui.generated.resources.servers_update
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.StatusDot
import eu.wynq.arkascendedservermanager.ui.components.color
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

private const val STATE_WIDTH = 10f
private const val ACTION_WIDTH = 8f
private const val PERCENT = 100

@Composable
internal fun ServerRow(
    component: ServersComponent,
    server: Server,
    status: ServerStatus?,
    divider: Boolean,
) {
    val powerState by component.getPowerState(server).collectAsState()
    val installStatus by component.getInstallStatus(server).collectAsState()

    LaunchedEffect(installStatus) {
        if (installStatus is InstallProgressSnapshot.Done) component.refresh(server)
    }

    ListItem(
        title = server.profileName,
        description = serverSummary(server),
        onClick = { component.onServerClicked(server) },
        divider = divider,
        start = { StatusDot(powerState.color) },
        end = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ServerStateColumn(powerState, installStatus, status)
                Box(Modifier.width(rem(ACTION_WIDTH)), contentAlignment = Alignment.CenterEnd) {
                    PrimaryAction(component, server, status, powerState, installStatus)
                }
                RowMenu(component, server)
            }
        },
    )
}

@Composable
private fun serverSummary(server: Server): String {
    val mods = server.gameUserSettings.serverSettings.activeMods.size
    return listOfNotNull(
        server.settings.administration.map,
        stringResource(Res.string.servers_port_format, server.settings.administration.serverPort),
        server.cluster?.name ?: stringResource(Res.string.servers_no_cluster),
        if (mods > 0) stringResource(Res.string.servers_mods_format, mods) else null,
    ).joinToString(" · ")
}

@Composable
private fun ServerStateColumn(
    powerState: PowerState,
    installStatus: InstallProgressSnapshot,
    status: ServerStatus?,
) {
    Column(Modifier.width(rem(STATE_WIDTH))) {
        val installing =
            installStatus !is InstallProgressSnapshot.Idle &&
                installStatus !is InstallProgressSnapshot.Done &&
                installStatus !is InstallProgressSnapshot.Failed
        Text(
            if (installing) installingLabel(installStatus) else getPowerStateLabel(powerState),
            scale = TextScale.Sm,
        )
        when {
            status == null -> Unit
            !status.isInstalled ->
                Text(stringResource(Res.string.servers_not_installed), variant = TextVariant.Muted)
            status.hasUpdate -> Message(stringResource(Res.string.servers_update), tone = Tone.Warning)
            status.version != null ->
                Text(
                    stringResource(Res.string.server_details_version_value_format, status.version),
                    variant = TextVariant.Muted,
                )
        }
    }
}

@Composable
private fun installingLabel(status: InstallProgressSnapshot): String {
    val busy = stringResource(Res.string.server_details_progress_busy)
    val percent = (status as? InstallProgressSnapshot.InstallingGame)?.progressPercent
    return percent?.let { stringResource(Res.string.server_details_progress_format, busy, it.toInt()) } ?: busy
}

@Composable
private fun PrimaryAction(
    component: ServersComponent,
    server: Server,
    status: ServerStatus?,
    powerState: PowerState,
    installStatus: InstallProgressSnapshot,
) {
    if (status == null) return
    if (!status.isInstalled) {
        Button(
            stringResource(Res.string.servers_install),
            { component.install(server) },
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
            enabled = component.canInstall(powerState, installStatus),
        )
        return
    }
    val up = powerState in listOf(PowerState.Running, PowerState.Starting, PowerState.Stopping)
    val actions = stringResource(Res.string.header_power_actions)
    val stop = stringResource(Res.string.header_stop)
    val kill = stringResource(Res.string.header_force_kill)
    val canStop = component.canStopServer(powerState, installStatus)
    val canKill = component.canKillServer(powerState, installStatus)
    ButtonGroup(actions, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
        if (up) {
            Button(stop, { component.stopServer(server) }, enabled = canStop)
        } else {
            Button(
                stringResource(Res.string.header_start),
                { component.startServer(server) },
                enabled = component.canStartServer(server, powerState, installStatus, status),
            )
        }
        Menu(
            trigger = { IconButton(RuiIcons.ChevronDown, actions, it::toggle, variant = ButtonVariant.Outline) },
        ) {
            if (!up) MenuItem(stop, { component.stopServer(server) }, enabled = canStop)
            MenuItem(kill, { component.killServer(server) }, enabled = canKill, tone = Tone.Error)
        }
    }
}

@Composable
private fun RowMenu(
    component: ServersComponent,
    server: Server,
) {
    val more = stringResource(Res.string.header_more_actions)
    val openFolder = stringResource(Res.string.server_details_open_directory)
    val clone = stringResource(Res.string.action_clone_server)
    val delete = stringResource(Res.string.servers_delete)
    Menu(trigger = { IconButton(RuiIcons.Ellipsis, more, it::toggle, size = ControlSize.Sm) }) {
        MenuItem(openFolder, { component.openServerDir(server) })
        MenuItem(clone, { component.cloneServer(server) })
        MenuSeparator()
        MenuItem(delete, { component.onDeleteClicked(server) }, tone = Tone.Error)
    }
}
