package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_rename_tribe_action
import arkascendedservermanager.ui.generated.resources.console_save_world
import arkascendedservermanager.ui.generated.resources.console_save_world_all
import arkascendedservermanager.ui.generated.resources.console_speed_open
import arkascendedservermanager.ui.generated.resources.console_time_open
import arkascendedservermanager.ui.generated.resources.console_wild_dinos
import arkascendedservermanager.ui.generated.resources.console_world_actions
import arkascendedservermanager.ui.generated.resources.performance_cpu
import arkascendedservermanager.ui.generated.resources.performance_memory
import arkascendedservermanager.ui.generated.resources.performance_players
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Sparkline
import com.rotaros.rui.components.StatCard
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.ui.helpers.formatGigabytes
import eu.wynq.arkascendedservermanager.ui.helpers.formatPercent
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val CHART_HEIGHT = 2f
private const val SHOWN_SAMPLES = 90

/** What is going on now: how busy the server is, who is on it, and what can be done to the world. */
@Composable
internal fun LiveTab(
    console: ConsoleController,
    state: ConsoleState,
    history: List<MetricsSample>,
    slots: Int,
) {
    ScrollArea(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().padding(end = Spacing.medium, bottom = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            Figures(state.players.size, slots, history.takeLast(SHOWN_SAMPLES))
            WorldActions(console)
            Players(console, state)
        }
    }
}

@Composable
private fun Figures(
    online: Int,
    slots: Int,
    history: List<MetricsSample>,
) {
    val latest = history.lastOrNull()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Figure(
            stringResource(Res.string.performance_players),
            "$online / $slots",
            history.mapNotNull { it.players?.toDouble() },
            Modifier.weight(1f),
        )
        Figure(
            stringResource(Res.string.performance_cpu),
            latest?.let { formatPercent(it.cpuPercent) } ?: "-",
            history.map { it.cpuPercent },
            Modifier.weight(1f),
        )
        Figure(
            stringResource(Res.string.performance_memory),
            latest?.let { formatGigabytes(it.memoryBytes) } ?: "-",
            history.map { it.memoryBytes.toDouble() },
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun Figure(
    label: String,
    value: String,
    values: List<Double>,
    modifier: Modifier,
) {
    StatCard(label, value, modifier) {
        Sparkline(values, Modifier.fillMaxWidth().height(rem(CHART_HEIGHT)), label = label)
    }
}

private enum class WorldDialog { TIME, SPEED, TRIBE, WIPE }

@Composable
private fun WorldActions(console: ConsoleController) {
    var dialog by remember { mutableStateOf<WorldDialog?>(null) }
    val save = stringResource(Res.string.console_save_world)
    val saveAll = stringResource(Res.string.console_save_world_all)

    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        ButtonGroup(save, variant = ButtonVariant.Accent, size = ControlSize.Sm) {
            Button(save, { console.send(save, listOf(RconCommands.SAVE_WORLD)) })
            Button(saveAll, { console.send(saveAll, listOf(RconCommands.SAVE_WORLD), everywhere = true) })
        }
        ButtonGroup(
            stringResource(Res.string.console_world_actions),
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
        ) {
            Button(stringResource(Res.string.console_time_open), { dialog = WorldDialog.TIME })
            Button(stringResource(Res.string.console_speed_open), { dialog = WorldDialog.SPEED })
            Button(stringResource(Res.string.console_rename_tribe_action), { dialog = WorldDialog.TRIBE })
            Button(stringResource(Res.string.console_wild_dinos), { dialog = WorldDialog.WIPE })
        }
    }

    val close = { dialog = null }
    when (dialog) {
        WorldDialog.TIME -> TimeDialog(console, close)
        WorldDialog.SPEED -> SpeedDialog(console, close)
        WorldDialog.TRIBE -> RenameTribeDialog(console, close)
        WorldDialog.WIPE -> WipeDialog(console, close)
        null -> Unit
    }
}
