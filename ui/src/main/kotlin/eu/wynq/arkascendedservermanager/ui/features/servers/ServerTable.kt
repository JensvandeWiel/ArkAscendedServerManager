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
import androidx.compose.runtime.remember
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
import arkascendedservermanager.ui.generated.resources.servers_column_memory
import arkascendedservermanager.ui.generated.resources.servers_column_players
import arkascendedservermanager.ui.generated.resources.servers_column_server
import arkascendedservermanager.ui.generated.resources.servers_column_state
import arkascendedservermanager.ui.generated.resources.servers_column_version
import arkascendedservermanager.ui.generated.resources.servers_delete
import arkascendedservermanager.ui.generated.resources.servers_install
import arkascendedservermanager.ui.generated.resources.servers_mods_format
import arkascendedservermanager.ui.generated.resources.servers_no_cluster
import arkascendedservermanager.ui.generated.resources.servers_not_installed
import arkascendedservermanager.ui.generated.resources.servers_players_format
import arkascendedservermanager.ui.generated.resources.servers_update
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.WarningMark
import eu.wynq.arkascendedservermanager.ui.features.server.pendingRestartCount
import eu.wynq.arkascendedservermanager.ui.features.server.restartPendingText
import eu.wynq.arkascendedservermanager.ui.helpers.formatGigabytes
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import com.rotaros.rui.components.Column as TableColumn

private const val NAME_WEIGHT = 2.5f
private const val METRIC_WEIGHT = 0.8f
private const val VERSION_WEIGHT = 1.3f
private const val ACTION_WEIGHT = 1.6f

private data class ServerTableRow(
    val server: Server,
    val powerState: PowerState,
    val installStatus: InstallProgressSnapshot,
    val status: ServerStatus?,
    val latest: MetricsSample?,
    val pendingRestart: Int,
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
                val history by remember(server) { component.metrics(server) }.collectAsState()
                LaunchedEffect(installStatus) {
                    if (installStatus is InstallProgressSnapshot.Done) component.refresh(server)
                }
                val applied by remember(server.id) { component.appliedConfig(server) }.collectAsState()
                val pending = pendingRestartCount(applied, server, powerState)
                ServerTableRow(server, powerState, installStatus, statuses[server.id], history.lastOrNull(), pending)
            }
        }
    DataTable(
        rows = rows,
        columns = serverColumns(component),
        key = { it.server.id },
        label = stringResource(Res.string.page_servers),
        modifier = modifier.fillMaxWidth(),
        filterRow = false,
        onRowClick = { component.onServerClicked(it.server) },
        mobile = TableMobile.Scroll,
        // Warnings have a mark of their own in their column, so the row only says what the server does.
        rowTone = { it.powerState.tone },
    )
}

@Composable
private fun serverColumns(component: ServersComponent): List<TableColumn<ServerTableRow>> {
    val noCluster = stringResource(Res.string.servers_no_cluster)
    return listOf(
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
        *metricColumns().toTypedArray(),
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
    )
}

@Composable
private fun metricColumns(): List<TableColumn<ServerTableRow>> =
    listOf(
        TableColumn(
            id = "players",
            header = stringResource(Res.string.servers_column_players),
            value = {
                it.latest
                    ?.players
                    ?.toString()
                    .orEmpty()
            },
            weight = METRIC_WEIGHT,
            sortBy = { it.latest?.players },
            cell = { PlayersCell(it) },
        ),
        TableColumn(
            id = "memory",
            header = stringResource(Res.string.servers_column_memory),
            value = { it.latest?.let { sample -> formatGigabytes(sample.memoryBytes) } ?: "—" },
            weight = METRIC_WEIGHT,
            sortBy = { it.latest?.memoryBytes },
        ),
    )

private val PowerState.tone: Tone
    get() =
        when (this) {
            PowerState.Running -> Tone.Success
            PowerState.Starting, PowerState.Stopping -> Tone.Info
            PowerState.Crashed -> Tone.Error
            PowerState.Stopped, PowerState.Unknown -> Tone.Neutral
        }

@Composable
private fun NameCell(server: Server) {
    val mods = server.gameUserSettings.serverSettings.activeMods.size
    Column {
        Text(server.profileName, scale = TextScale.Sm)
        Text(
            listOfNotNull(
                server.settings.administration.map,
                ":${server.settings.administration.serverPort}",
                if (mods > 0) stringResource(Res.string.servers_mods_format, mods) else null,
            ).joinToString(" · "),
            variant = TextVariant.Muted,
        )
    }
}

@Composable
private fun PlayersCell(row: ServerTableRow) {
    val players = row.latest?.players
    Text(
        if (players == null) {
            "—"
        } else {
            stringResource(
                Res.string.servers_players_format,
                players.toString(),
                row.server.settings.administration.slots,
            )
        },
        scale = TextScale.Sm,
    )
}

@Composable
private fun StateCell(row: ServerTableRow) {
    val installing =
        row.installStatus !is InstallProgressSnapshot.Idle &&
            row.installStatus !is InstallProgressSnapshot.Done &&
            row.installStatus !is InstallProgressSnapshot.Failed
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (installing) installingLabel(row.installStatus) else getPowerStateLabel(row.powerState),
            scale = TextScale.Sm,
        )
        if (row.pendingRestart > 0) WarningMark(restartPendingText(row.pendingRestart))
    }
}

@Composable
private fun VersionCell(status: ServerStatus?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            status == null -> Unit
            !status.isInstalled ->
                Text(stringResource(Res.string.servers_not_installed), variant = TextVariant.Muted)
            else -> {
                status.version?.let {
                    Text(stringResource(Res.string.server_details_version_value_format, it), scale = TextScale.Sm)
                }
                if (status.hasUpdate) WarningMark(stringResource(Res.string.servers_update))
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
