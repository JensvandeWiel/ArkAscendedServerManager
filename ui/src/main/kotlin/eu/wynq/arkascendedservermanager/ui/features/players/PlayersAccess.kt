@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.players

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.access_add
import arkascendedservermanager.ui.generated.resources.access_admin
import arkascendedservermanager.ui.generated.resources.access_banned
import arkascendedservermanager.ui.generated.resources.access_empty
import arkascendedservermanager.ui.generated.resources.access_excluded
import arkascendedservermanager.ui.generated.resources.access_global
import arkascendedservermanager.ui.generated.resources.access_hint_cluster
import arkascendedservermanager.ui.generated.resources.access_hint_global
import arkascendedservermanager.ui.generated.resources.access_join
import arkascendedservermanager.ui.generated.resources.access_online
import arkascendedservermanager.ui.generated.resources.access_player
import arkascendedservermanager.ui.generated.resources.access_whitelist
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Column
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.access.effectiveIds
import eu.wynq.arkascendedservermanager.appapi.access.set
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.rcon.parsePlayers
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi

private const val NAME_WEIGHT = 1.4f
private const val ID_WEIGHT = 2f
private val ONLINE_EVERY = 10.seconds

private const val ACCESS_TABLE_HEIGHT = 32f

private val lists =
    listOf(
        AccessKind.ADMIN to Res.string.access_admin,
        AccessKind.JOIN_WHEN_FULL to Res.string.access_join,
        AccessKind.WHITELIST to Res.string.access_whitelist,
        AccessKind.BAN to Res.string.access_banned,
    )

private data class PlayerRow(
    val eosId: String,
    val name: String,
    val onlineOn: String,
)

/** Every known player and the lists they are on; for one cluster, or for all servers when [clusterId] is null. */
@Composable
fun PlayersAccess(clusterId: String?) {
    val access = koinInject<AccessLists>()
    val directory = koinInject<PlayerDirectory>()
    val entries by access.entries.collectAsState()
    val known by directory.players.collectAsState()
    val online = onlinePlayers(clusterId)
    var adding by remember { mutableStateOf(false) }

    val names = entries.associate { it.eosId to it.name } + known.associate { it.eosId to it.name }
    val rows =
        names
            .map { (id, name) -> PlayerRow(id, name, online[id].orEmpty()) }
            .sortedWith(compareBy<PlayerRow> { it.onlineOn.isEmpty() }.thenBy { it.name.lowercase() })

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(
                    if (clusterId == null) Res.string.access_hint_global else Res.string.access_hint_cluster,
                ),
                Modifier.weight(1f),
                variant = TextVariant.Muted,
                scale = TextScale.Sm,
            )
            Button(
                stringResource(Res.string.access_add),
                { adding = true },
                variant = ButtonVariant.Outline,
                size = ControlSize.Sm,
            )
        }
        AccessTable(rows, entries, clusterId) { kind, row, listed ->
            access.set(kind, row.eosId, row.name, clusterId, listed)
        }
    }
    if (adding) AddPlayerDialog(access, clusterId) { adding = false }
}

/** Who is on which of the running servers, by EOS ID. */
@Composable
private fun onlinePlayers(clusterId: String?): Map<String, String> {
    val servers = koinInject<ServersService>()
    val power = koinInject<PowerCoordinator>()
    val rcon = koinInject<RconService>()
    val directory = koinInject<PlayerDirectory>()
    val all by servers.servers.collectAsState()
    val members: List<Server> =
        all.values.filter { clusterId == null || it.cluster?.id?.toString() == clusterId }
    val online by produceState(emptyMap<String, String>(), members) {
        while (true) {
            value =
                members
                    .filter { it.settings.administration.rconEnabled }
                    .filter { power.getPowerState(it).value == PowerState.Running }
                    .flatMap { server ->
                        val reply = rcon.execute(server, RconCommands.LIST_PLAYERS).getOrNull()
                        val players = reply?.let(::parsePlayers).orEmpty()
                        directory.seen(players)
                        players.map { it.eosId to server.profileName }
                    }.toMap()
            delay(ONLINE_EVERY)
        }
    }
    return online
}

@Composable
private fun AccessTable(
    rows: List<PlayerRow>,
    entries: List<AccessEntry>,
    clusterId: String?,
    onChange: (AccessKind, PlayerRow, Boolean) -> Unit,
) {
    val empty = stringResource(Res.string.access_empty)
    val listColumns =
        lists.map { (kind, title) ->
            listColumn(kind, title, entries, clusterId, onChange)
        }
    DataTable(
        rows = rows,
        columns =
            listOf(
                Column<PlayerRow>("name", stringResource(Res.string.access_player), { it.name }, NAME_WEIGHT),
                Column<PlayerRow>("eos", "EOS ID", { it.eosId }, ID_WEIGHT),
                Column<PlayerRow>("online", stringResource(Res.string.access_online), { it.onlineOn }),
            ) + listColumns,
        key = { it.eosId },
        label = stringResource(Res.string.access_player),
        modifier = Modifier.fillMaxWidth(),
        searchable = true,
        filterRow = false,
        empty = { Text(empty, Modifier.padding(Spacing.medium), variant = TextVariant.Muted) },
        mobile = TableMobile.Scroll,
        maxHeight = rem(ACCESS_TABLE_HEIGHT),
    )
}

@Composable
private fun listColumn(
    kind: AccessKind,
    title: StringResource,
    entries: List<AccessEntry>,
    clusterId: String?,
    onChange: (AccessKind, PlayerRow, Boolean) -> Unit,
): Column<PlayerRow> {
    val header = stringResource(title)
    val global = stringResource(Res.string.access_global)
    val excluded = stringResource(Res.string.access_excluded)
    val listed = effectiveIds(entries, kind, clusterId)
    return Column(
        kind.name,
        header,
        { "" },
        cell = { row ->
            val mine = entries.filter { it.kind == kind && it.eosId == row.eosId }
            Column {
                Switch(
                    row.eosId in listed,
                    { onChange(kind, row, it) },
                    "$header: ${row.name}",
                    hideLabel = true,
                    size = ControlSize.Sm,
                )
                // In a cluster, say where the global list has a hand in it.
                val note =
                    when {
                        clusterId == null -> null
                        mine.any { it.clusterId == clusterId && it.excluded } -> excluded
                        mine.any { it.clusterId == null } -> global
                        else -> null
                    }
                note?.let { Text(it, variant = TextVariant.Muted, scale = TextScale.Sm) }
            }
        },
    )
}
