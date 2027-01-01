@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_clone_server
import arkascendedservermanager.ui.generated.resources.header_force_kill
import arkascendedservermanager.ui.generated.resources.header_more_actions
import arkascendedservermanager.ui.generated.resources.header_power_actions
import arkascendedservermanager.ui.generated.resources.header_start
import arkascendedservermanager.ui.generated.resources.header_stop
import arkascendedservermanager.ui.generated.resources.page_servers
import arkascendedservermanager.ui.generated.resources.server_details_open_directory
import arkascendedservermanager.ui.generated.resources.server_details_progress_busy
import arkascendedservermanager.ui.generated.resources.server_details_progress_format
import arkascendedservermanager.ui.generated.resources.server_details_version_value_format
import arkascendedservermanager.ui.generated.resources.servers_column_cluster
import arkascendedservermanager.ui.generated.resources.servers_column_port
import arkascendedservermanager.ui.generated.resources.servers_column_server
import arkascendedservermanager.ui.generated.resources.servers_column_state
import arkascendedservermanager.ui.generated.resources.servers_column_version
import arkascendedservermanager.ui.generated.resources.servers_delete
import arkascendedservermanager.ui.generated.resources.servers_install
import arkascendedservermanager.ui.generated.resources.servers_mods_format
import arkascendedservermanager.ui.generated.resources.servers_no_cluster
import arkascendedservermanager.ui.generated.resources.servers_not_installed
import arkascendedservermanager.ui.generated.resources.servers_update
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import com.rotaros.rui.components.Column as TableColumn

private const val NAME_WEIGHT = 2f
private const val PORT_WEIGHT = 0.6f
private const val VERSION_WEIGHT = 1.3f
private const val ACTION_WEIGHT = 1.6f

private data class ServerTableRow(
    val server: Server,
    val powerState: PowerState,
    val installStatus: InstallProgressSnapshot,
    val status: ServerStatus?,
)

@Composable
internal fun ServerTable(
    component: ServersComponent,
    servers: List<Server>,
    statuses: Map<Uuid, ServerStatus>,
    modifier: Modifier = Modifier,
) {
    val rows =
        servers.map { server ->
            key(server.id) {
                val powerState by component.getPowerState(server).collectAsState()
                val installStatus by component.getInstallStatus(server).collectAsState()
                LaunchedEffect(installStatus) {
                    if (installStatus is InstallProgressSnapshot.Done) component.refresh(server)
                }
                ServerTableRow(server, powerState, installStatus, statuses[server.id])
            }
        }
    val noCluster = stringResource(Res.string.servers_no_cluster)

    DataTable(
        rows = rows,
        columns =
            listOf(
                TableColumn(
                    id = "server",
                    header = stringResource(Res.string.servers_column_server),
                    value = { it.server.profileName },
                    weight = NAME_WEIGHT,
                    sortBy = { it.server.profileName.lowercase() },
                    cell = { NameCell(it.server) },
                ),
                TableColumn(
                    id = "state",
                    header = stringResource(Res.string.servers_column_state),
                    value = { it.powerState.name },
                    sortBy = { it.powerState.name },
                    cell = { StateCell(it) },
                ),
                TableColumn(
                    id = "port",
                    header = stringResource(Res.string.servers_column_port),
                    value = {
                        it.server.settings.administration.serverPort
                            .toString()
                    },
                    weight = PORT_WEIGHT,
                    sortBy = { it.server.settings.administration.serverPort },
                ),
                TableColumn(
                    id = "cluster",
                    header = stringResource(Res.string.servers_column_cluster),
                    value = { it.server.cluster?.name ?: noCluster },
                    sortBy = {
                        it.server.cluster
                            ?.name
                            .orEmpty()
                    },
                ),
                TableColumn(
                    id = "version",
                    header = stringResource(Res.string.servers_column_version),
                    value = { it.status?.version.orEmpty() },
                    weight = VERSION_WEIGHT,
                    cell = { VersionCell(it.status) },
                ),
                TableColumn(
                    id = "actions",
                    header = "",
                    value = { "" },
                    weight = ACTION_WEIGHT,
                    cell = { RowActions(component, it) },
                ),
            ),
        key = { it.server.id },
        label = stringResource(Res.string.page_servers),
        modifier = modifier.fillMaxWidth(),
        filterRow = false,
        onRowClick = { component.onServerClicked(it.server) },
        mobile = TableMobile.Scroll,
        rowTone = { it.powerState.tone },
    )
}

/** Stopped is the resting state, so only the others mark their row. */
private val PowerState.tone: Tone?
    get() =
        when (this) {
            PowerState.Running -> Tone.Success
            PowerState.Starting, PowerState.Stopping -> Tone.Warning
            PowerState.Crashed -> Tone.Error
            PowerState.Stopped, PowerState.Unknown -> null
        }

@Composable
private fun NameCell(server: Server) {
    val mods = server.gameUserSettings.serverSettings.activeMods.size
    Column {
        Text(server.profileName, scale = TextScale.Sm)
        Text(
            listOfNotNull(
                server.settings.administration.map,
                if (mods > 0) stringResource(Res.string.servers_mods_format, mods) else null,
            ).joinToString(" · "),
            variant = TextVariant.Muted,
        )
    }
}

@Composable
private fun StateCell(row: ServerTableRow) {
    val installing =
        row.installStatus !is InstallProgressSnapshot.Idle &&
            row.installStatus !is InstallProgressSnapshot.Done &&
            row.installStatus !is InstallProgressSnapshot.Failed
    Text(
        if (installing) installingLabel(row.installStatus) else getPowerStateLabel(row.powerState),
        scale = TextScale.Sm,
    )
}

@Composable
private fun VersionCell(status: ServerStatus?) {
    Column {
        when {
            status == null -> Unit
            !status.isInstalled ->
                Text(stringResource(Res.string.servers_not_installed), variant = TextVariant.Muted)
            else -> {
                status.version?.let {
                    Text(stringResource(Res.string.server_details_version_value_format, it), scale = TextScale.Sm)
                }
                if (status.hasUpdate) Message(stringResource(Res.string.servers_update), tone = Tone.Warning)
            }
        }
    }
}

@Composable
private fun RowActions(
    component: ServersComponent,
    row: ServerTableRow,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryAction(component, row.server, row.status, row.powerState, row.installStatus)
        RowMenu(component, row.server)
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
