@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rotaros.rui.terminal.LogBuffer
import com.rotaros.rui.terminal.LogLine
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatLog
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatMessage
import eu.wynq.arkascendedservermanager.appapi.rcon.DinoSpec
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginPing
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginPlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginRconClient
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginServerInfo
import eu.wynq.arkascendedservermanager.appapi.rcon.PluginTribe
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.rcon.isSendable
import eu.wynq.arkascendedservermanager.appapi.rcon.parsePlayers
import eu.wynq.arkascendedservermanager.appapi.rcon.replyLines
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi

private val PLAYERS_EVERY = 5.seconds
private val CHAT_TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss")

private suspend fun fetchPluginState(
    pluginClient: PluginRconClient,
    directory: PlayerDirectory,
    server: Server,
    ping: PluginPing,
    current: ConsoleState,
): ConsoleState {
    val serverKey = server.id.toString()
    val richPlayers =
        if ("aasm.players" in ping.commands) {
            pluginClient.players(server).getOrNull()?.also { list ->
                list.forEach { p ->
                    if (p.playerId > 0) directory.setPlayerId(p.eosId, p.playerId, serverKey)
                }
            }
        } else {
            null
        }
    val info =
        if ("aasm.server" in ping.commands) pluginClient.serverInfo(server).getOrNull() else null
    val tribes =
        if ("aasm.tribes" in ping.commands) pluginClient.tribes(server).getOrNull() else null
    return current.copy(
        pluginServer = info ?: current.pluginServer,
        pluginPlayers = richPlayers?.associateBy { it.eosId } ?: current.pluginPlayers,
        tribes = tribes ?: current.tribes,
    )
}

enum class ConsoleTab { LIVE, CHAT, DINOS, COMMANDS }

// A busy server can miss a reply or two; the console only closes when it keeps being silent.
private const val FAILURES_BEFORE_CLOSING = 3

sealed interface RconConnection {
    data object Connecting : RconConnection

    data object Connected : RconConnection

    data class Failed(
        val reason: String,
    ) : RconConnection
}

data class ConsoleState(
    val tab: ConsoleTab = ConsoleTab.LIVE,
    val connection: RconConnection = RconConnection.Connecting,
    val players: List<OnlinePlayer> = emptyList(),
    /** When each online player was first seen by this console. */
    val onlineSince: Map<String, Long> = emptyMap(),
    /** Present when the optional `AasmRcon` AsaApi plugin answered `aasm.ping`. */
    val plugin: PluginPing? = null,
    val pluginServer: PluginServerInfo? = null,
    val pluginPlayers: Map<String, PluginPlayer> = emptyMap(),
    val tribes: List<PluginTribe> = emptyList(),
)

/** How a command went. [failed] holds the servers that did not take it, out of [total]. */
data class CommandOutcome(
    val action: String,
    val total: Int,
    val failed: List<String>,
    val reason: String?,
)

/** The RCON console of one server: what it shows and what it sends. */
class ConsoleController(
    private val rcon: RconService,
    val directory: PlayerDirectory,
    private val chatLog: ChatLog,
    val catalog: CatalogApi,
    private val access: AccessLists,
    private val scope: CoroutineScope,
    private val server: () -> Server?,
    private val allServers: () -> List<Server>,
    private val report: suspend (CommandOutcome) -> Unit,
) {
    private val _state = MutableStateFlow(ConsoleState())
    val state: StateFlow<ConsoleState> = _state.asStateFlow()

    private var failures = 0
    private var pluginProbed = false
    private val pluginClient = PluginRconClient(rcon)

    /** The commands typed before, for the arrow keys. */
    var history: List<String> by mutableStateOf(emptyList())

    /** The typed commands and their answers. */
    val terminal = LogBuffer()

    val chat = LogBuffer(stamp = false)

    /** The creature being designed, kept while other tabs are looked at. */
    val dino = MutableStateFlow(DinoSpec())
    private var lastChat: ChatMessage? = null

    fun selectTab(tab: ConsoleTab) = _state.update { it.copy(tab = tab) }

    /** Keeps the player list fresh for as long as it is collected. */
    suspend fun watchPlayers() {
        while (true) {
            refresh()
            delay(PLAYERS_EVERY)
        }
    }

    suspend fun refresh() {
        val server = server() ?: return
        rcon
            .execute(server, RconCommands.LIST_PLAYERS)
            .onSuccess { reply ->
                val players = parsePlayers(reply)
                directory.seen(players)
                failures = 0
                val now = System.currentTimeMillis()
                _state.update { state ->
                    val since = players.associate { it.eosId to (state.onlineSince[it.eosId] ?: now) }
                    state.copy(connection = RconConnection.Connected, players = players, onlineSince = since)
                }
                if (!pluginProbed) {
                    val detected = pluginClient.probe(server).getOrNull()
                    pluginProbed = true
                    _state.update { it.copy(plugin = detected) }
                }
                _state.value.plugin?.let { ping ->
                    val updated = fetchPluginState(pluginClient, directory, server, ping, _state.value)
                    _state.value = updated
                }
            }.onFailure { error ->
                failures++
                _state.update {
                    if (it.connection == RconConnection.Connected && failures < FAILURES_BEFORE_CLOSING) {
                        it
                    } else {
                        pluginProbed = false
                        ConsoleState(tab = it.tab, connection = RconConnection.Failed(error.message.orEmpty()))
                    }
                }
            }
    }

    suspend fun followChat() {
        val serverId = server()?.id ?: return
        chatLog.messages(serverId).collect(::show)
    }

    private fun show(messages: List<ChatMessage>) {
        val shown = messages.indexOfLast { it === lastChat }
        if (shown < 0) chat.clear()
        chat.append(
            messages.drop(shown + 1).map {
                val time = Instant.ofEpochMilli(it.timeMillis).atZone(ZoneId.systemDefault())
                LogLine(it.text, time = CHAT_TIME.format(time))
            },
        )
        lastChat = messages.lastOrNull()
    }

    fun clearChat() {
        server()?.let { chatLog.clear(it.id) }
    }

    /**
     * Sends [commands] to this server, or to every server with RCON when [everywhere]. [action] names it in the
     * message afterwards; [onSent] runs when at least one server took it.
     */
    fun send(
        action: String,
        commands: List<String>,
        everywhere: Boolean = false,
        onSent: () -> Unit = {},
    ) {
        val current = server() ?: return
        val targets =
            if (everywhere) {
                allServers().filter { it.settings.administration.rconEnabled }
            } else {
                listOf(current)
            }
        scope.launch {
            val results =
                coroutineScope {
                    targets.map { target -> async { target to sendAll(target, commands) } }.awaitAll()
                }
            val failed = results.filter { it.second.isFailure }
            if (failed.size < results.size) onSent()
            report(
                CommandOutcome(
                    action = action,
                    total = results.size,
                    failed = failed.map { it.first.profileName },
                    reason =
                        failed
                            .firstOrNull()
                            ?.second
                            ?.exceptionOrNull()
                            ?.message,
                ),
            )
            refresh()
        }
    }

    private suspend fun sendAll(
        target: Server,
        commands: List<String>,
    ): Result<Unit> {
        commands.forEach { command ->
            rcon.execute(target, command).onFailure { return Result.failure(it) }
        }
        return Result.success(Unit)
    }

    fun ban(
        action: String,
        players: List<OnlinePlayer>,
        everywhere: Boolean,
    ) {
        // On the global list, a server that is not running gets the ban when it starts.
        if (everywhere) {
            players.forEach {
                access.put(AccessEntry(AccessKind.BAN, it.eosId, it.name))
                directory.setBanned(it.eosId, it.name, true)
            }
        }
        send(action, players.map { PlayerCommands.ban(it.eosId) }, everywhere) {
            players.forEach { directory.setBanned(it.eosId, it.name, true) }
        }
    }

    fun unban(
        action: String,
        player: OnlinePlayer,
        everywhere: Boolean,
    ) {
        // Lifted on one server only, the ban still stands on the others.
        if (everywhere) {
            access.remove(AccessKind.BAN, player.eosId, null)
            directory.setBanned(player.eosId, player.name, false)
        }
        send(action, listOf(PlayerCommands.unban(player.eosId)), everywhere)
    }

    val serverId: String? get() = server()?.id?.toString()

    /** A command typed by hand; the answer goes to the [terminal]. */
    suspend fun type(
        command: String,
        notAscii: String,
        noAnswer: String,
    ) {
        val server = server() ?: return
        if (!isSendable(command)) {
            terminal.append(notAscii)
            return
        }
        rcon
            .execute(server, command)
            .onSuccess { reply -> terminal.append(replyLines(reply).ifEmpty { listOf(noAnswer) }.joinToString("\n")) }
            .onFailure { terminal.append("ERROR: ${it.message}") }
    }
}
