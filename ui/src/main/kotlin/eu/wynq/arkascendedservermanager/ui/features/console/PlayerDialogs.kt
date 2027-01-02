package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.console_add_to_tribe
import arkascendedservermanager.ui.generated.resources.console_apply
import arkascendedservermanager.ui.generated.resources.console_as_blueprint
import arkascendedservermanager.ui.generated.resources.console_ascii_only
import arkascendedservermanager.ui.generated.resources.console_give_item
import arkascendedservermanager.ui.generated.resources.console_give_xp
import arkascendedservermanager.ui.generated.resources.console_implant_hint
import arkascendedservermanager.ui.generated.resources.console_implant_label
import arkascendedservermanager.ui.generated.resources.console_item_hint
import arkascendedservermanager.ui.generated.resources.console_item_label
import arkascendedservermanager.ui.generated.resources.console_item_placeholder
import arkascendedservermanager.ui.generated.resources.console_message
import arkascendedservermanager.ui.generated.resources.console_message_label
import arkascendedservermanager.ui.generated.resources.console_new_name
import arkascendedservermanager.ui.generated.resources.console_quality
import arkascendedservermanager.ui.generated.resources.console_quantity
import arkascendedservermanager.ui.generated.resources.console_rename
import arkascendedservermanager.ui.generated.resources.console_send
import arkascendedservermanager.ui.generated.resources.console_tribe_name
import arkascendedservermanager.ui.generated.resources.console_xp_amount
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.NumberInput
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.isSendable
import eu.wynq.arkascendedservermanager.appapi.rcon.isSendableName
import eu.wynq.arkascendedservermanager.ui.components.ClassNameCell
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

internal enum class PlayerActionKind {
    KICK,
    BAN,
    BAN_ALL,
    BAN_BY_ID,
    UNBAN,
    UNBAN_ALL,
    KILL,
    MESSAGE,
    GIVE_ITEM,
    GIVE_XP,
    RENAME,
    TRIBE,
}

internal data class PlayerAction(
    val kind: PlayerActionKind,
    val players: List<OnlinePlayer>,
)

@Composable
internal fun PlayerActionDialog(
    console: ConsoleController,
    action: PlayerAction,
    onClose: () -> Unit,
) {
    if (action.kind == PlayerActionKind.BAN_BY_ID) {
        BanByIdDialog(console, onClose)
        return
    }
    val player = action.players.firstOrNull() ?: return
    when (action.kind) {
        PlayerActionKind.KICK, PlayerActionKind.BAN, PlayerActionKind.BAN_ALL, PlayerActionKind.KILL ->
            ConfirmAction(console, action, onClose)
        PlayerActionKind.UNBAN, PlayerActionKind.UNBAN_ALL -> UnbanDialog(console, action, onClose)
        PlayerActionKind.BAN_BY_ID -> Unit
        PlayerActionKind.MESSAGE -> MessageDialog(console, player, onClose)
        PlayerActionKind.GIVE_ITEM -> GiveItemDialog(console, player, onClose)
        PlayerActionKind.GIVE_XP -> GiveExperienceDialog(console, player, onClose)
        PlayerActionKind.RENAME -> RenameDialog(console, player, onClose)
        PlayerActionKind.TRIBE -> TribeDialog(console, player, onClose)
    }
}

/** A dialog that sends something; its button is off until what was filled in can be sent. */
@Composable
internal fun SendDialog(
    title: String,
    confirmLabel: String,
    canSend: Boolean,
    onSend: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val cancel = stringResource(Res.string.action_cancel)
    Dialog(
        open = true,
        onClose = onClose,
        title = title,
        actions = {
            Button(cancel, onClose, variant = ButtonVariant.Outline)
            Button(
                confirmLabel,
                {
                    onSend()
                    onClose()
                },
                enabled = canSend,
            )
        },
    ) {
        content()
    }
}

/** The implant number is asked where it is needed and remembered for the next time. */
@Composable
internal fun ImplantDialog(
    console: ConsoleController,
    player: OnlinePlayer,
    title: String,
    confirmLabel: String,
    canSend: Boolean,
    onSend: (Long) -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    var text by remember {
        mutableStateOf(
            console.directory.players.value
                .firstOrNull { it.eosId == player.eosId }
                ?.playerIdOn(console.serverId)
                ?.toString()
                .orEmpty(),
        )
    }
    val implant = text.toLongOrNull()?.takeIf { it > 0 }
    SendDialog(
        title = "$title: ${player.name}",
        confirmLabel = confirmLabel,
        canSend = canSend && implant != null,
        onSend = {
            implant?.let {
                console.directory.setPlayerId(player.eosId, it, console.serverId)
                onSend(it)
            }
        },
        onClose = onClose,
    ) {
        Input(
            text,
            { value -> text = value.filter { it.isDigit() } },
            stringResource(Res.string.console_implant_label),
            hint = stringResource(Res.string.console_implant_hint),
        )
        content()
    }
}

@Composable
private fun MessageDialog(
    console: ConsoleController,
    player: OnlinePlayer,
    onClose: () -> Unit,
) {
    var message by remember { mutableStateOf("") }
    val title = stringResource(Res.string.console_message).removeSuffix("…")
    val send = stringResource(Res.string.console_send)
    SendDialog(
        title = "$title: ${player.name}",
        confirmLabel = send,
        canSend = message.isNotBlank() && isSendable(message),
        onSend = {
            console.send("$title: ${player.name}", listOf(PlayerCommands.privateMessage(player.eosId, message)))
        },
        onClose = onClose,
    ) {
        Input(
            message,
            { message = it },
            stringResource(Res.string.console_message_label),
            error = asciiError(message),
        )
    }
}

@Composable
private fun GiveItemDialog(
    console: ConsoleController,
    player: OnlinePlayer,
    onClose: () -> Unit,
) {
    var blueprint by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf<Double?>(1.0) }
    var quality by remember { mutableStateOf<Double?>(0.0) }
    var asBlueprint by remember { mutableStateOf(false) }
    val title = stringResource(Res.string.console_give_item).removeSuffix("…")
    val items = remember { console.catalog.items.filter { it.blueprint != null } }

    ImplantDialog(
        console,
        player,
        title,
        stringResource(Res.string.console_send),
        canSend = isSendableName(blueprint) && quantity != null && quality != null,
        onSend = { implant ->
            console.send(
                "$title: ${player.name}",
                listOf(
                    PlayerCommands.giveItem(
                        implant,
                        blueprint,
                        quantity?.toInt() ?: 1,
                        quality?.toInt() ?: 0,
                        asBlueprint,
                    ),
                ),
            )
        },
        onClose = onClose,
    ) {
        Text(stringResource(Res.string.console_item_label))
        ClassNameCell(
            value = blueprint,
            onValueChange = { blueprint = it },
            entries = items,
            entryValue = { it.blueprint ?: it.className },
            title = stringResource(Res.string.console_item_label),
            placeholder = stringResource(Res.string.console_item_placeholder),
        )
        Text(stringResource(Res.string.console_item_hint), variant = TextVariant.Muted, scale = TextScale.Sm)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            NumberInput(
                quantity,
                { quantity = it },
                stringResource(Res.string.console_quantity),
                Modifier.weight(1f),
                min = 1.0,
            )
            NumberInput(
                quality,
                { quality = it },
                stringResource(Res.string.console_quality),
                Modifier.weight(1f),
                min = 0.0,
            )
        }
        Switch(asBlueprint, { asBlueprint = it }, stringResource(Res.string.console_as_blueprint))
    }
}

private const val XP_WIDTH = 12f

@Composable
private fun GiveExperienceDialog(
    console: ConsoleController,
    player: OnlinePlayer,
    onClose: () -> Unit,
) {
    var amount by remember { mutableStateOf<Double?>(1000.0) }
    val title = stringResource(Res.string.console_give_xp).removeSuffix("…")
    ImplantDialog(
        console,
        player,
        title,
        stringResource(Res.string.console_send),
        canSend = amount != null,
        onSend = { implant ->
            val experience = amount?.toLong() ?: 0
            console.send("$title: ${player.name}", listOf(PlayerCommands.giveExperience(implant, experience)))
        },
        onClose = onClose,
    ) {
        NumberInput(
            amount,
            { amount = it },
            stringResource(Res.string.console_xp_amount),
            Modifier.width(rem(XP_WIDTH)),
            min = 1.0,
        )
    }
}

@Composable
private fun RenameDialog(
    console: ConsoleController,
    player: OnlinePlayer,
    onClose: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    val title = stringResource(Res.string.console_rename).removeSuffix("…")
    ImplantDialog(
        console,
        player,
        title,
        stringResource(Res.string.console_apply),
        canSend = isSendableName(name),
        onSend = { console.send("$title: ${player.name}", listOf(PlayerCommands.renamePlayer(it, name.trim()))) },
        onClose = onClose,
    ) {
        Input(name, { name = it }, stringResource(Res.string.console_new_name), error = asciiError(name))
    }
}

@Composable
private fun TribeDialog(
    console: ConsoleController,
    player: OnlinePlayer,
    onClose: () -> Unit,
) {
    var tribe by remember { mutableStateOf("") }
    val title = stringResource(Res.string.console_add_to_tribe).removeSuffix("…")
    ImplantDialog(
        console,
        player,
        title,
        stringResource(Res.string.console_apply),
        canSend = isSendableName(tribe),
        onSend = { console.send("$title: ${player.name}", listOf(PlayerCommands.joinTribe(it, tribe.trim()))) },
        onClose = onClose,
    ) {
        Input(tribe, { tribe = it }, stringResource(Res.string.console_tribe_name), error = asciiError(tribe))
    }
}

@Composable
internal fun asciiError(text: String): String? =
    if (isSendable(text)) null else stringResource(Res.string.console_ascii_only)
