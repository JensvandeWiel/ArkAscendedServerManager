package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_action_format
import arkascendedservermanager.ui.generated.resources.console_ban
import arkascendedservermanager.ui.generated.resources.console_ban_all
import arkascendedservermanager.ui.generated.resources.console_ban_by_id
import arkascendedservermanager.ui.generated.resources.console_bans_add_invalid
import arkascendedservermanager.ui.generated.resources.console_bans_add_label
import arkascendedservermanager.ui.generated.resources.console_confirm_ban
import arkascendedservermanager.ui.generated.resources.console_confirm_ban_all
import arkascendedservermanager.ui.generated.resources.console_confirm_ban_all_message
import arkascendedservermanager.ui.generated.resources.console_confirm_ban_message
import arkascendedservermanager.ui.generated.resources.console_confirm_kick
import arkascendedservermanager.ui.generated.resources.console_confirm_kick_message
import arkascendedservermanager.ui.generated.resources.console_confirm_kill
import arkascendedservermanager.ui.generated.resources.console_confirm_kill_message
import arkascendedservermanager.ui.generated.resources.console_confirm_unban_message
import arkascendedservermanager.ui.generated.resources.console_kick
import arkascendedservermanager.ui.generated.resources.console_kill
import arkascendedservermanager.ui.generated.resources.console_players_format
import arkascendedservermanager.ui.generated.resources.console_unban
import arkascendedservermanager.ui.generated.resources.console_unban_here
import com.rotaros.rui.components.Input
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.isPlayerId
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ConfirmAction(
    console: ConsoleController,
    action: PlayerAction,
    onClose: () -> Unit,
) {
    val players = action.players
    val who =
        players.singleOrNull()?.name ?: stringResource(Res.string.console_players_format, players.size)
    val implant =
        console.directory.players.value
            .firstOrNull { it.eosId == players.first().eosId }
            ?.playerIdOn(console.serverId)
    if (action.kind == PlayerActionKind.KILL) {
        KillDialog(console, players.first(), implant, onClose)
        return
    }
    val (title, message, verb) =
        when (action.kind) {
            PlayerActionKind.KICK ->
                Triple(
                    stringResource(Res.string.console_confirm_kick, who),
                    stringResource(Res.string.console_confirm_kick_message),
                    stringResource(Res.string.console_kick),
                )
            PlayerActionKind.BAN ->
                Triple(
                    stringResource(Res.string.console_confirm_ban, who),
                    stringResource(Res.string.console_confirm_ban_message),
                    stringResource(Res.string.console_ban),
                )
            else ->
                Triple(
                    stringResource(Res.string.console_confirm_ban_all, who),
                    stringResource(Res.string.console_confirm_ban_all_message),
                    stringResource(Res.string.console_ban_all),
                )
        }
    val label = "$verb $who"
    ConfirmationDialog(
        onConfirm = {
            if (action.kind == PlayerActionKind.KICK) {
                console.send(label, players.map { PlayerCommands.kick(it.eosId) })
            } else {
                console.ban(label, players, everywhere = action.kind == PlayerActionKind.BAN_ALL)
            }
            onClose()
        },
        onDismiss = onClose,
        title = title,
        message = message,
        confirmLabel = verb,
    )
}

@Composable
internal fun UnbanDialog(
    console: ConsoleController,
    action: PlayerAction,
    onClose: () -> Unit,
) {
    val player = action.players.first()
    val everywhere = action.kind == PlayerActionKind.UNBAN_ALL
    val verb = stringResource(if (everywhere) Res.string.console_unban else Res.string.console_unban_here)
    val label = "$verb ${player.name}"
    ConfirmationDialog(
        onConfirm = {
            console.unban(label, player, everywhere)
            onClose()
        },
        onDismiss = onClose,
        title = "$label?",
        message = stringResource(Res.string.console_confirm_unban_message),
        confirmLabel = verb,
    )
}

@Composable
internal fun BanByIdDialog(
    console: ConsoleController,
    onClose: () -> Unit,
) {
    var eosId by remember { mutableStateOf("") }
    val banAll = stringResource(Res.string.console_ban_all)
    val valid = isPlayerId(eosId)
    val label = stringResource(Res.string.console_action_format, banAll, eosId)
    SendDialog(
        title = stringResource(Res.string.console_ban_by_id),
        confirmLabel = banAll,
        canSend = valid,
        onSend = { console.ban(label, listOf(OnlinePlayer(eosId, eosId)), everywhere = true) },
        onClose = onClose,
    ) {
        Input(
            eosId,
            { eosId = it.trim() },
            stringResource(Res.string.console_bans_add_label),
            error = stringResource(Res.string.console_bans_add_invalid).takeIf { eosId.isNotEmpty() && !valid },
        )
    }
}

@Composable
private fun KillDialog(
    console: ConsoleController,
    player: OnlinePlayer,
    implant: Long?,
    onClose: () -> Unit,
) {
    val kill = stringResource(Res.string.console_kill).removeSuffix("…")
    val title = stringResource(Res.string.console_confirm_kill, player.name)
    if (implant != null) {
        ConfirmationDialog(
            onConfirm = {
                console.send("$kill ${player.name}", listOf(PlayerCommands.kill(implant)))
                onClose()
            },
            onDismiss = onClose,
            title = title,
            message = stringResource(Res.string.console_confirm_kill_message),
            confirmLabel = kill,
        )
    } else {
        ImplantDialog(
            console,
            player,
            kill,
            kill,
            canSend = true,
            onSend = { console.send("$kill ${player.name}", listOf(PlayerCommands.kill(it))) },
            onClose = onClose,
        ) {}
    }
}
