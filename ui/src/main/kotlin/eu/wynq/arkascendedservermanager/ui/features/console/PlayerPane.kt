package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_action_format
import arkascendedservermanager.ui.generated.resources.console_add_to_tribe
import arkascendedservermanager.ui.generated.resources.console_allow
import arkascendedservermanager.ui.generated.resources.console_ban
import arkascendedservermanager.ui.generated.resources.console_ban_again
import arkascendedservermanager.ui.generated.resources.console_ban_all
import arkascendedservermanager.ui.generated.resources.console_copy_id
import arkascendedservermanager.ui.generated.resources.console_disallow
import arkascendedservermanager.ui.generated.resources.console_give_item
import arkascendedservermanager.ui.generated.resources.console_give_xp
import arkascendedservermanager.ui.generated.resources.console_kick
import arkascendedservermanager.ui.generated.resources.console_kill
import arkascendedservermanager.ui.generated.resources.console_message
import arkascendedservermanager.ui.generated.resources.console_moderate
import arkascendedservermanager.ui.generated.resources.console_more
import arkascendedservermanager.ui.generated.resources.console_offline
import arkascendedservermanager.ui.generated.resources.console_online_for
import arkascendedservermanager.ui.generated.resources.console_rename
import arkascendedservermanager.ui.generated.resources.console_unban
import arkascendedservermanager.ui.generated.resources.console_unban_here
import com.rotaros.rui.components.Badge
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Card
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.components.UserCard
import com.rotaros.rui.foundation.setText
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.rcon.KnownPlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerCommands
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.util.Locale

private const val MILLIS_PER_MINUTE = 60_000L

@Composable
internal fun PlayerPane(
    console: ConsoleController,
    player: OnlinePlayer,
    known: KnownPlayer?,
    state: ConsoleState,
    modifier: Modifier,
    onAction: (PlayerAction) -> Unit,
) {
    val online = state.players.any { it.eosId == player.eosId }
    val since = state.onlineSince[player.eosId]
    val pluginPlayer = state.pluginPlayers[player.eosId]
    val description =
        buildList {
            known?.playerIdOn(console.serverId)?.let { add(it.toString()) }
            pluginPlayer?.let { p ->
                if (p.tribeId > 0) add(p.tribeName.ifBlank { "Tribe ${p.tribeId}" })
            }
        }.joinToString(" · ").ifEmpty { null }

    fun ask(kind: PlayerActionKind) = onAction(PlayerAction(kind, listOf(player)))

    Card(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                UserCard(
                    player.name,
                    Modifier.weight(1f),
                    description = description,
                )
                if (online) {
                    val minutes = since?.let { (System.currentTimeMillis() - it) / MILLIS_PER_MINUTE } ?: 0
                    Badge(stringResource(Res.string.console_online_for, minutes.toInt()), tone = Tone.Success)
                } else {
                    Badge(stringResource(Res.string.console_offline))
                }
            }
            PlayerId(player)
            pluginPlayer?.takeIf { online }?.position?.let { pos ->
                Text(
                    String.format(Locale.ROOT, "XYZ %.0f, %.0f, %.0f", pos.x, pos.y, pos.z),
                    variant = TextVariant.Muted,
                    scale = TextScale.Sm,
                )
            }
            if (online) OnlineActions(console, player, ::ask)
            Moderation(online, known?.banned == true, ::ask)
        }
    }
}

@Composable
private fun PlayerId(player: OnlinePlayer) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(player.eosId, Modifier.weight(1f), variant = TextVariant.Muted, scale = TextScale.Sm)
        IconButton(
            RuiIcons.Copy,
            stringResource(Res.string.console_copy_id),
            { scope.launch { clipboard.setText(player.eosId) } },
            size = ControlSize.Sm,
        )
    }
}

@Composable
private fun OnlineActions(
    console: ConsoleController,
    player: OnlinePlayer,
    ask: (PlayerActionKind) -> Unit,
) {
    val more = stringResource(Res.string.console_more)
    val rename = stringResource(Res.string.console_rename)
    val tribe = stringResource(Res.string.console_add_to_tribe)
    val kill = stringResource(Res.string.console_kill)
    val allow = stringResource(Res.string.console_allow)
    val disallow = stringResource(Res.string.console_disallow)
    val allowLabel = stringResource(Res.string.console_action_format, allow, player.name)
    val disallowLabel = stringResource(Res.string.console_action_format, disallow, player.name)

    ButtonGroup(more, variant = ButtonVariant.Accent, size = ControlSize.Sm) {
        Button(stringResource(Res.string.console_message), { ask(PlayerActionKind.MESSAGE) })
        Button(stringResource(Res.string.console_give_item), { ask(PlayerActionKind.GIVE_ITEM) })
        Button(stringResource(Res.string.console_give_xp), { ask(PlayerActionKind.GIVE_XP) })
        Menu(
            trigger = {
                IconButton(
                    RuiIcons.Ellipsis,
                    more,
                    it::toggle,
                    variant = ButtonVariant.Accent,
                    size = ControlSize.Sm,
                )
            },
        ) {
            MenuItem(rename, { ask(PlayerActionKind.RENAME) })
            MenuItem(tribe, { ask(PlayerActionKind.TRIBE) })
            MenuSeparator()
            MenuItem(allow, { console.send(allowLabel, listOf(PlayerCommands.allowToJoin(player.eosId))) })
            MenuItem(disallow, { console.send(disallowLabel, listOf(PlayerCommands.disallowToJoin(player.eosId))) })
            MenuSeparator()
            MenuItem(kill, { ask(PlayerActionKind.KILL) }, tone = Tone.Error)
        }
    }
}

@Composable
private fun Moderation(
    online: Boolean,
    banned: Boolean,
    ask: (PlayerActionKind) -> Unit,
) {
    val actions =
        buildList {
            if (online) add(Res.string.console_kick to PlayerActionKind.KICK)
            if (banned) {
                add(Res.string.console_ban_again to PlayerActionKind.BAN_ALL)
                add(Res.string.console_unban_here to PlayerActionKind.UNBAN)
                add(Res.string.console_unban to PlayerActionKind.UNBAN_ALL)
            } else {
                add(Res.string.console_ban to PlayerActionKind.BAN)
                add(Res.string.console_ban_all to PlayerActionKind.BAN_ALL)
            }
        }
    ButtonGroup(
        stringResource(Res.string.console_moderate),
        variant = ButtonVariant.Outline,
        size = ControlSize.Sm,
    ) {
        actions.forEach { (title, kind) -> Button(stringResource(title), { ask(kind) }) }
    }
}
