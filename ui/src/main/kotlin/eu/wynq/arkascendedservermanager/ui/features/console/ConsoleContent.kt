package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_ascii_only
import arkascendedservermanager.ui.generated.resources.console_commands_label
import arkascendedservermanager.ui.generated.resources.console_commands_no_answer
import arkascendedservermanager.ui.generated.resources.console_connecting
import arkascendedservermanager.ui.generated.resources.console_disabled_action
import arkascendedservermanager.ui.generated.resources.console_disabled_hint
import arkascendedservermanager.ui.generated.resources.console_disabled_title
import arkascendedservermanager.ui.generated.resources.console_tab_chat
import arkascendedservermanager.ui.generated.resources.console_tab_commands
import arkascendedservermanager.ui.generated.resources.console_tab_dinos
import arkascendedservermanager.ui.generated.resources.console_tab_live
import arkascendedservermanager.ui.generated.resources.console_unreachable
import arkascendedservermanager.ui.generated.resources.console_unreachable_hint
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Orientation
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.TabsVariant
import com.rotaros.rui.components.Terminal
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.terminal.Completion
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.ui.components.SidePanel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val NAV_WIDTH = 10f

@Composable
fun ConsoleContent(
    console: ConsoleController,
    rconEnabled: Boolean,
    metrics: StateFlow<List<MetricsSample>>,
    slots: Int,
    onOpenSettings: () -> Unit,
) {
    if (!rconEnabled) {
        Notice(
            stringResource(Res.string.console_disabled_title),
            stringResource(Res.string.console_disabled_hint),
        ) { Button(stringResource(Res.string.console_disabled_action), onOpenSettings) }
        return
    }

    val state by console.state.collectAsState()
    val history by metrics.collectAsState()
    LaunchedEffect(console) { console.watchPlayers() }
    LaunchedEffect(console) { console.followChat() }

    // Nothing of the console works without a connection, so none of it is shown.
    if (state.connection != RconConnection.Connected) {
        ConnectionNotice(state.connection)
        return
    }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        ConsoleNav(state.tab, state.plugin?.let { "${it.plugin} v${it.version}" }, console::selectTab)
        Column(Modifier.weight(1f).padding(top = Spacing.medium)) {
            when (state.tab) {
                ConsoleTab.LIVE -> LiveTab(console, state, history, slots)
                ConsoleTab.CHAT -> ChatTab(console, state.players)
                ConsoleTab.DINOS -> DinosTab(console)
                ConsoleTab.COMMANDS -> CommandsTab(console, state.plugin?.commands.orEmpty())
            }
        }
    }
}

@Composable
private fun Notice(
    title: String,
    hint: String? = null,
    action: @Composable () -> Unit = {},
) {
    Column(Modifier.padding(top = Spacing.medium), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Heading(title, scale = HeadingScale.Sm)
        hint?.let { Text(it, variant = TextVariant.Muted) }
        action()
    }
}

@Composable
private fun ConnectionNotice(connection: RconConnection) {
    if (connection is RconConnection.Failed) {
        Notice(
            stringResource(Res.string.console_unreachable),
            stringResource(Res.string.console_unreachable_hint, connection.reason),
        )
    } else {
        Notice(stringResource(Res.string.console_connecting))
    }
}

private val tabTitles =
    mapOf(
        ConsoleTab.LIVE to Res.string.console_tab_live,
        ConsoleTab.CHAT to Res.string.console_tab_chat,
        ConsoleTab.DINOS to Res.string.console_tab_dinos,
        ConsoleTab.COMMANDS to Res.string.console_tab_commands,
    )

@Composable
private fun ConsoleNav(
    selected: ConsoleTab,
    pluginBadge: String?,
    onSelect: (ConsoleTab) -> Unit,
) {
    SidePanel(NAV_WIDTH) {
        TabList(
            ConsoleTab.entries.map { Option(it, stringResource(tabTitles.getValue(it))) },
            selected,
            onSelect,
            Modifier.fillMaxWidth(),
            orientation = Orientation.Vertical,
            variant = TabsVariant.Ghost,
        )
        pluginBadge?.let {
            Text(it, Modifier.padding(top = Spacing.small), variant = TextVariant.Muted)
        }
    }
}

// The commands completed with Tab and offered as buttons.
private val knownCommands =
    listOf(
        "ListPlayers",
        "GetChat",
        "GetGameLog",
        "SaveWorld",
        "DoExit",
        "ServerChat",
        "Broadcast",
        "ServerChatTo",
        "KickPlayer",
        "BanPlayer",
        "UnbanPlayer",
        "KillPlayer",
        "GiveItemToPlayer",
        "GiveExpToPlayer",
        "DestroyWildDinos",
        "SetTimeOfDay",
        "Slomo",
        "RenamePlayer",
        "RenameTribe",
        "ForcePlayerToJoinTribe",
    )
private val shortcutCommands = listOf("ListPlayers", "GetChat", "GetGameLog", "SaveWorld")

@Composable
private fun CommandsTab(
    console: ConsoleController,
    pluginCommands: List<String>,
) {
    val scope = rememberCoroutineScope()
    val notAscii = stringResource(Res.string.console_ascii_only)
    val noAnswer = stringResource(Res.string.console_commands_no_answer)
    val label = stringResource(Res.string.console_commands_label)
    val completions = knownCommands + pluginCommands

    Column(
        Modifier.fillMaxSize().padding(bottom = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        ButtonGroup(label, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            shortcutCommands.forEach { command ->
                Button(
                    command,
                    {
                        scope.launch {
                            console.terminal.append("> $command")
                            console.type(command, notAscii, noAnswer)
                        }
                    },
                )
            }
        }
        Terminal(
            console.terminal,
            label,
            { command -> console.type(command, notAscii, noAnswer) },
            Modifier.weight(1f).fillMaxWidth(),
            history = console.history,
            onHistoryChange = { console.history = it },
            completer = { line, caret ->
                val word = line.take(caret)
                completions
                    .filter { word.isNotEmpty() && it.startsWith(word, ignoreCase = true) }
                    .map { Completion(it) }
            },
        )
    }
}
