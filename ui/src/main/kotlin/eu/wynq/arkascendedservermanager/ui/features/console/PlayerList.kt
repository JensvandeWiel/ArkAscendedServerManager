package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_ban
import arkascendedservermanager.ui.generated.resources.console_ban_all
import arkascendedservermanager.ui.generated.resources.console_ban_by_id
import arkascendedservermanager.ui.generated.resources.console_banned_badge
import arkascendedservermanager.ui.generated.resources.console_bans_note
import arkascendedservermanager.ui.generated.resources.console_filter_banned
import arkascendedservermanager.ui.generated.resources.console_filter_label
import arkascendedservermanager.ui.generated.resources.console_filter_online
import arkascendedservermanager.ui.generated.resources.console_filter_recent
import arkascendedservermanager.ui.generated.resources.console_kick
import arkascendedservermanager.ui.generated.resources.console_list_empty
import arkascendedservermanager.ui.generated.resources.console_no_implant
import arkascendedservermanager.ui.generated.resources.console_players_empty
import arkascendedservermanager.ui.generated.resources.console_search
import arkascendedservermanager.ui.generated.resources.console_select_format
import arkascendedservermanager.ui.generated.resources.console_selected_badge
import com.rotaros.rui.components.Avatar
import com.rotaros.rui.components.Badge
import com.rotaros.rui.components.BulkActionBar
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Checkbox
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.foundation.Icon
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.rcon.KnownPlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val LIST_WEIGHT = 1.1f
private const val RECENT_SHOWN = 50

private enum class PlayerFilter { ONLINE, RECENT, BANNED }

/** The players on one side, and what can be done with the chosen one on the other. */
@Composable
internal fun Players(
    console: ConsoleController,
    state: ConsoleState,
) {
    val known by console.directory.players.collectAsState()
    var filter by remember { mutableStateOf(PlayerFilter.ONLINE) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<String?>(null) }
    var ticked by remember { mutableStateOf(emptySet<String>()) }
    var action by remember { mutableStateOf<PlayerAction?>(null) }

    val shown = listed(filter, state, known).filter { it.matches(query) }.take(RECENT_SHOWN)
    val chosen =
        selected?.let { id ->
            state.players.firstOrNull { it.eosId == id } ?: known.firstOrNull { it.eosId == id }?.asPlayer()
        } ?: shown.firstOrNull()
    val marked = state.players.filter { it.eosId in ticked }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Filters(
            filter,
            {
                filter = it
                ticked = emptySet()
            },
            state.players.size,
            known.count { it.banned },
            query,
        ) { query = it }
        if (marked.isNotEmpty()) Bulk(marked, { ticked = emptySet() }) { action = it }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Column(Modifier.weight(LIST_WEIGHT)) {
                if (filter == PlayerFilter.BANNED) BanNote { action = it }
                if (shown.isEmpty()) {
                    Empty(filter)
                } else {
                    ItemList(stringResource(Res.string.console_filter_label)) {
                        shown.forEach { player ->
                            PlayerRow(
                                player,
                                known.firstOrNull { it.eosId == player.eosId },
                                serverId = console.serverId,
                                isSelected = player.eosId == chosen?.eosId,
                                ticked = (player.eosId in ticked).takeIf { filter == PlayerFilter.ONLINE },
                                onTick = { ticked = if (it) ticked + player.eosId else ticked - player.eosId },
                                onSelect = { selected = player.eosId },
                            )
                        }
                    }
                }
            }
            chosen?.let {
                PlayerPane(console, it, known.firstOrNull { k -> k.eosId == it.eosId }, state, Modifier.weight(1f)) {
                    action = it
                }
            }
        }
    }

    action?.let { PlayerActionDialog(console, it) { action = null } }
}

private fun listed(
    filter: PlayerFilter,
    state: ConsoleState,
    known: List<KnownPlayer>,
): List<OnlinePlayer> {
    val online = state.players.map { it.eosId }.toSet()
    return when (filter) {
        PlayerFilter.ONLINE -> state.players
        PlayerFilter.RECENT ->
            known.filter { it.eosId !in online }.sortedByDescending { it.lastSeenMillis }.map { it.asPlayer() }
        PlayerFilter.BANNED -> known.filter { it.banned }.map { it.asPlayer() }
    }
}

private fun OnlinePlayer.matches(query: String) =
    name.contains(query, ignoreCase = true) || eosId.contains(query, ignoreCase = true)

private fun KnownPlayer.asPlayer() = OnlinePlayer(name, eosId)

@Composable
private fun Filters(
    filter: PlayerFilter,
    onFilter: (PlayerFilter) -> Unit,
    online: Int,
    banned: Int,
    query: String,
    onQuery: (String) -> Unit,
) {
    val search = stringResource(Res.string.console_search)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SegmentedControl(
            listOf(
                Option(PlayerFilter.ONLINE, stringResource(Res.string.console_filter_online, online)),
                Option(PlayerFilter.RECENT, stringResource(Res.string.console_filter_recent)),
                Option(PlayerFilter.BANNED, stringResource(Res.string.console_filter_banned, banned)),
            ),
            filter,
            onFilter,
            stringResource(Res.string.console_filter_label),
            size = ControlSize.Sm,
            hideLabel = true,
        )
        Input(
            query,
            onQuery,
            search,
            Modifier.weight(1f),
            size = ControlSize.Sm,
            hideLabel = true,
            placeholder = search,
        )
    }
}

@Composable
private fun Bulk(
    players: List<OnlinePlayer>,
    onClear: () -> Unit,
    onAction: (PlayerAction) -> Unit,
) {
    val kick = stringResource(Res.string.console_kick)
    val ban = stringResource(Res.string.console_ban)
    val banAll = stringResource(Res.string.console_ban_all)
    BulkActionBar(players.size, onClear) {
        ButtonGroup(kick, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            listOf(
                kick to PlayerActionKind.KICK,
                ban to PlayerActionKind.BAN,
                banAll to PlayerActionKind.BAN_ALL,
            ).forEach { (title, kind) -> Button(title, { onAction(PlayerAction(kind, players)) }) }
        }
    }
}

@Composable
private fun PlayerRow(
    player: OnlinePlayer,
    known: KnownPlayer?,
    serverId: String?,
    isSelected: Boolean,
    ticked: Boolean?,
    onTick: (Boolean) -> Unit,
    onSelect: () -> Unit,
) {
    val select = stringResource(Res.string.console_select_format, player.name)
    ListItem(
        title = player.name,
        description =
            known?.playerIdOn(serverId)?.toString() ?: stringResource(Res.string.console_no_implant),
        onClick = onSelect,
        start = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ticked?.let { Checkbox(it, onTick, select, hideLabel = true) }
                Avatar(player.name, decorative = true)
            }
        },
        end = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
                if (known?.banned == true) {
                    Badge(stringResource(Res.string.console_banned_badge), tone = Tone.Error)
                }
                // rui's list has no selected row, so the chosen one is marked.
                if (isSelected) Icon(RuiIcons.ChevronRight, label = stringResource(Res.string.console_selected_badge))
            }
        },
    )
}

@Composable
private fun BanNote(onAction: (PlayerAction) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.console_bans_note),
            Modifier.weight(1f),
            variant = TextVariant.Muted,
            scale = TextScale.Sm,
        )
        Button(
            stringResource(Res.string.console_ban_by_id),
            { onAction(PlayerAction(PlayerActionKind.BAN_BY_ID, emptyList())) },
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
        )
    }
}

@Composable
private fun Empty(filter: PlayerFilter) {
    Text(
        stringResource(
            if (filter == PlayerFilter.ONLINE) Res.string.console_players_empty else Res.string.console_list_empty,
        ),
        Modifier.padding(Spacing.medium),
        variant = TextVariant.Muted,
    )
}
