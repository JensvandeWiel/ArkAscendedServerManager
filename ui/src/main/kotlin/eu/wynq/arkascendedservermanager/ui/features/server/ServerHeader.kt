@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_clone_server
import arkascendedservermanager.ui.generated.resources.action_delete_server
import arkascendedservermanager.ui.generated.resources.action_refresh_info
import arkascendedservermanager.ui.generated.resources.action_validate_server
import arkascendedservermanager.ui.generated.resources.copy_action_to
import arkascendedservermanager.ui.generated.resources.header_force_kill
import arkascendedservermanager.ui.generated.resources.header_more_actions
import arkascendedservermanager.ui.generated.resources.header_power_actions
import arkascendedservermanager.ui.generated.resources.header_start
import arkascendedservermanager.ui.generated.resources.header_stop
import arkascendedservermanager.ui.generated.resources.header_switch_server
import arkascendedservermanager.ui.generated.resources.header_update_available
import arkascendedservermanager.ui.generated.resources.page_servers
import arkascendedservermanager.ui.generated.resources.server_details_open_directory
import arkascendedservermanager.ui.generated.resources.server_details_version_value_format
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.UpdateStatus
import eu.wynq.arkascendedservermanager.ui.components.StatusDot
import eu.wynq.arkascendedservermanager.ui.components.color
import eu.wynq.arkascendedservermanager.ui.features.copy.CopySettingsDialog
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

/** Where the server is, how it is doing and what can be done with it, above every one of its tabs. */
@Composable
internal fun ServerHeader(component: ServerComponent) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
            Button(
                stringResource(Res.string.page_servers),
                component::showServers,
                icon = RuiIcons.ChevronLeft,
                variant = ButtonVariant.Ghost,
                size = ControlSize.Xs,
            )
            ServerTitle(component)
            ServerState(component)
        }
        PowerButtons(component)
        MoreMenu(component)
    }
}

@Composable
private fun ServerTitle(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val servers by component.servers.collectAsState()
    val name = model.initialServer?.profileName.orEmpty()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Heading(name, scale = HeadingScale.Lg)
        if (servers.size > 1) {
            val switch = stringResource(Res.string.header_switch_server)
            Menu(trigger = { IconButton(RuiIcons.ChevronDown, switch, it::toggle, size = ControlSize.Xs) }) {
                servers.values.forEach { server ->
                    MenuItem(server.profileName, { component.showServer(server.id) })
                }
            }
        }
    }
}

@Composable
private fun ServerState(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val powerState by component.power.serverPowerState.collectAsState()
    val hasUpdate =
        model.isInstalled == true &&
            UpdateStatus.Available in
            listOf(model.hasUpdateAvailable, model.apiUpdateStatus, model.overseerUpdateStatus)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(powerState.color)
        Text(getPowerStateLabel(powerState), scale = TextScale.Sm, variant = TextVariant.Muted)
        model.version?.let {
            Text("·", scale = TextScale.Sm, variant = TextVariant.Muted)
            Text(
                stringResource(Res.string.server_details_version_value_format, it),
                scale = TextScale.Sm,
                variant = TextVariant.Muted,
            )
        }
        if (hasUpdate) {
            Message(stringResource(Res.string.header_update_available), tone = Tone.Warning)
        }
        model.initialServer?.let { saved ->
            val applied by remember(saved.id) { component.power.appliedConfig(saved) }.collectAsState()
            RestartPendingMessage(pendingRestartCount(applied, saved, powerState))
        }
    }
}

@Composable
private fun PowerButtons(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val powerState by component.power.serverPowerState.collectAsState()
    val installStatus by component.installation.installStatus.collectAsState()
    val server = model.server ?: model.initialServer ?: return
    val canStart = component.power.canStartServer(server, powerState, installStatus)
    val canStop = component.power.canStopServer(powerState, installStatus)
    val canKill = component.power.canKillServer(powerState, installStatus)
    val up = powerState in listOf(PowerState.Running, PowerState.Starting, PowerState.Stopping)
    val variant = if (up) ButtonVariant.Outline else ButtonVariant.Accent
    val actions = stringResource(Res.string.header_power_actions)
    val stop = stringResource(Res.string.header_stop)
    val kill = stringResource(Res.string.header_force_kill)
    ButtonGroup(actions, variant = variant, size = ControlSize.Sm) {
        if (up) {
            Button(stop, component.power::stopServer, enabled = canStop)
        } else {
            Button(stringResource(Res.string.header_start), component.power::startServer, enabled = canStart)
        }
        Menu(trigger = { IconButton(RuiIcons.ChevronDown, actions, it::toggle, variant = variant) }) {
            if (!up) MenuItem(stop, component.power::stopServer, enabled = canStop)
            MenuItem(kill, component.power::killServer, enabled = canKill, tone = Tone.Error)
        }
    }
}

@Composable
private fun MoreMenu(component: ServerComponent) {
    val powerState by component.power.serverPowerState.collectAsState()
    val installStatus by component.installation.installStatus.collectAsState()
    val more = stringResource(Res.string.header_more_actions)
    val openFolder = stringResource(Res.string.server_details_open_directory)
    val clone = stringResource(Res.string.action_clone_server)
    val validate = stringResource(Res.string.action_validate_server)
    val refresh = stringResource(Res.string.action_refresh_info)
    val delete = stringResource(Res.string.action_delete_server)
    val copy = stringResource(Res.string.copy_action_to)
    val model by component.model.subscribeAsState()
    val servers by component.servers.collectAsState()
    var copying by remember { mutableStateOf(false) }
    val source = model.initialServer
    if (copying && source != null) CopySettingsDialog(source.id, emptySet()) { copying = false }
    Menu(trigger = { IconButton(RuiIcons.Ellipsis, more, it::toggle, size = ControlSize.Sm) }) {
        MenuItem(openFolder, { component.installation.openServerDir() })
        MenuItem(clone, component::cloneServer)
        // Saving an edited page afterwards would undo what was copied onto it.
        MenuItem(copy, { copying = true }, enabled = servers.size > 1 && !model.isDirty())
        MenuItem(
            validate,
            component.installation::startInstall,
            enabled = component.installation.canUpdateOrInstallServer(powerState, installStatus),
        )
        MenuItem(refresh, { component.installation.refreshInfo() })
        MenuSeparator()
        MenuItem(delete, component::openDeleteDialog, tone = Tone.Error)
    }
}
