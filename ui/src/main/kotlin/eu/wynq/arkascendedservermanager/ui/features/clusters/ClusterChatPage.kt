@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_chat_broadcast
import arkascendedservermanager.ui.generated.resources.console_chat_empty
import arkascendedservermanager.ui.generated.resources.console_chat_kind
import arkascendedservermanager.ui.generated.resources.console_chat_label
import arkascendedservermanager.ui.generated.resources.console_chat_server
import arkascendedservermanager.ui.generated.resources.console_message_label
import arkascendedservermanager.ui.generated.resources.console_send
import arkascendedservermanager.ui.generated.resources.shared_need_members
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.LogView
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.rememberLogViewState
import com.rotaros.rui.terminal.LogBuffer
import com.rotaros.rui.terminal.LogLine
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatLog
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.rcon.isSendable
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.uuid.ExperimentalUuidApi

private const val LOG_HEIGHT = 26f
private val TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss")

/** What is said on every member, and a line to all of them. */
@Composable
internal fun ClusterChatPage(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
) {
    val all by component.servers.collectAsState()
    val members = all.values.filter { it.cluster?.id?.toString() == cluster.id }
    if (members.isEmpty()) {
        Text(stringResource(Res.string.shared_need_members), variant = TextVariant.Muted)
        return
    }
    val chatLog = koinInject<ChatLog>()
    val buffer = remember(cluster.id) { LogBuffer(stamp = false) }
    val view = rememberLogViewState()

    LaunchedEffect(cluster.id, members.map { it.id }) {
        combine(members.map { chatLog.messages(it.id) }) { logs ->
            logs.flatMapIndexed { index, log -> log.map { members[index].profileName to it } }
        }.collect { messages ->
            buffer.clear()
            buffer.append(
                messages.sortedBy { it.second.timeMillis }.map { (server, message) ->
                    val time = Instant.ofEpochMilli(message.timeMillis).atZone(ZoneId.systemDefault())
                    LogLine("[$server] ${message.text}", time = TIME.format(time))
                },
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        LogView(
            buffer = buffer,
            label = stringResource(Res.string.console_chat_label),
            query = view.query,
            onQueryChange = { view.query = it },
            follow = view.follow,
            onFollowChange = { view.follow = it },
            modifier = Modifier.fillMaxWidth().height(rem(LOG_HEIGHT)),
            wrap = true,
            timestamps = true,
            empty = stringResource(Res.string.console_chat_empty),
        )
        Composer(members)
    }
}

@Composable
private fun Composer(members: List<Server>) {
    val rcon = koinInject<RconService>()
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var broadcast by remember { mutableStateOf(false) }
    val canSend = message.isNotBlank() && isSendable(message)

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SegmentedControl(
            listOf(
                Option(false, stringResource(Res.string.console_chat_server)),
                Option(true, stringResource(Res.string.console_chat_broadcast)),
            ),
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
            Modifier.weight(1f),
            size = ControlSize.Sm,
            hideLabel = true,
            placeholder = stringResource(Res.string.console_message_label),
        )
        Button(
            stringResource(Res.string.console_send),
            {
                val command =
                    if (broadcast) RconCommands.broadcast(message) else RconCommands.serverChat(message)
                members.filter { it.settings.administration.rconEnabled }.forEach { server ->
                    scope.launch { rcon.execute(server, command) }
                }
                message = ""
            },
            enabled = canSend,
            size = ControlSize.Sm,
        )
    }
}
