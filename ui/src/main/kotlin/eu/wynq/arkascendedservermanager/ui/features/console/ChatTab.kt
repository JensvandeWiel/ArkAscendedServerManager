package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_all_servers
import arkascendedservermanager.ui.generated.resources.console_chat_broadcast
import arkascendedservermanager.ui.generated.resources.console_chat_clear
import arkascendedservermanager.ui.generated.resources.console_chat_clear_message
import arkascendedservermanager.ui.generated.resources.console_chat_clear_title
import arkascendedservermanager.ui.generated.resources.console_chat_empty
import arkascendedservermanager.ui.generated.resources.console_chat_kind
import arkascendedservermanager.ui.generated.resources.console_chat_label
import arkascendedservermanager.ui.generated.resources.console_chat_note
import arkascendedservermanager.ui.generated.resources.console_chat_server
import arkascendedservermanager.ui.generated.resources.console_filter_online
import arkascendedservermanager.ui.generated.resources.console_message_label
import arkascendedservermanager.ui.generated.resources.console_more
import arkascendedservermanager.ui.generated.resources.console_players_empty
import arkascendedservermanager.ui.generated.resources.console_send
import com.rotaros.rui.components.Avatar
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.LogView
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Toggle
import com.rotaros.rui.components.Tone
import com.rotaros.rui.components.rememberLogViewState
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.isSendable
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val PLAYERS_WIDTH = 13f

@Composable
internal fun ChatTab(
    console: ConsoleController,
    players: List<OnlinePlayer>,
) {
    Column(
        Modifier.fillMaxSize().padding(bottom = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Log(console, Modifier.weight(1f).fillMaxHeight())
            Online(console, players)
        }
        ChatComposer(console)
    }
}

@Composable
private fun Log(
    console: ConsoleController,
    modifier: Modifier,
) {
    val view = rememberLogViewState()
    var clearing by remember { mutableStateOf(false) }
    val clear = stringResource(Res.string.console_chat_clear)
    val more = stringResource(Res.string.console_more)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.console_chat_note),
                Modifier.weight(1f),
                variant = TextVariant.Muted,
                scale = TextScale.Sm,
            )
            Menu({ open -> IconButton(RuiIcons.Ellipsis, more, open::toggle, size = ControlSize.Sm) }) {
                MenuItem(clear, { clearing = true }, tone = Tone.Error)
            }
        }
        LogView(
            buffer = console.chat,
            label = stringResource(Res.string.console_chat_label),
            query = view.query,
            onQueryChange = { view.query = it },
            follow = view.follow,
            onFollowChange = { view.follow = it },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            wrap = true,
            timestamps = true,
            empty = stringResource(Res.string.console_chat_empty),
        )
    }

    if (clearing) {
        ConfirmationDialog(
            onConfirm = {
                console.clearChat()
                clearing = false
            },
            onDismiss = { clearing = false },
            title = stringResource(Res.string.console_chat_clear_title),
            message = stringResource(Res.string.console_chat_clear_message),
            confirmLabel = clear,
        )
    }
}

/** Who can read along; picking one writes to them alone. */
@Composable
private fun Online(
    console: ConsoleController,
    players: List<OnlinePlayer>,
) {
    var writingTo by remember { mutableStateOf<OnlinePlayer?>(null) }
    ScrollArea(Modifier.width(rem(PLAYERS_WIDTH)).fillMaxHeight()) {
        Column(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.console_filter_online, players.size), scale = TextScale.Sm)
            if (players.isEmpty()) {
                Text(
                    stringResource(Res.string.console_players_empty),
                    variant = TextVariant.Muted,
                    scale = TextScale.Sm,
                )
            } else {
                ItemList(stringResource(Res.string.console_filter_online, players.size)) {
                    players.forEach { player ->
                        ListItem(
                            title = player.name,
                            onClick = { writingTo = player },
                            start = { Avatar(player.name, decorative = true) },
                        )
                    }
                }
            }
        }
    }
    writingTo?.let {
        PlayerActionDialog(console, PlayerAction(PlayerActionKind.MESSAGE, listOf(it))) { writingTo = null }
    }
}

@Composable
private fun ChatComposer(console: ConsoleController) {
    var message by remember { mutableStateOf("") }
    var broadcast by remember { mutableStateOf(false) }
    var everywhere by remember { mutableStateOf(false) }
    val chat = stringResource(Res.string.console_chat_server)
    val shout = stringResource(Res.string.console_chat_broadcast)
    val canSend = message.isNotBlank() && isSendable(message)

    fun send() {
        if (!canSend) return
        val command = if (broadcast) RconCommands.broadcast(message) else RconCommands.serverChat(message)
        console.send(if (broadcast) shout else chat, listOf(command), everywhere)
        message = ""
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SegmentedControl(
            listOf(Option(false, chat), Option(true, shout)),
            broadcast,
            { broadcast = it },
            stringResource(Res.string.console_chat_kind),
            size = ControlSize.Sm,
            hideLabel = true,
        )
        Input(
            message,
            { message = it },
            stringResource(Res.string.console_message_label),
            Modifier.weight(1f).onPreviewKeyEvent {
                val enter = it.type == KeyEventType.KeyDown && it.key == Key.Enter
                if (enter) send()
                enter
            },
            size = ControlSize.Sm,
            hideLabel = true,
            placeholder = stringResource(Res.string.console_message_label),
            error = asciiError(message),
        )
        Toggle(stringResource(Res.string.console_all_servers), everywhere, onCheckedChange = { everywhere = it })
        Button(stringResource(Res.string.console_send), ::send, enabled = canSend, size = ControlSize.Sm)
    }
}
