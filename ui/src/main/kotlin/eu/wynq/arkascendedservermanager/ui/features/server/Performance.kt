package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.performance_cores
import arkascendedservermanager.ui.generated.resources.performance_cpu
import arkascendedservermanager.ui.generated.resources.performance_hour
import arkascendedservermanager.ui.generated.resources.performance_memory
import arkascendedservermanager.ui.generated.resources.performance_of
import arkascendedservermanager.ui.generated.resources.performance_players
import arkascendedservermanager.ui.generated.resources.performance_quarter
import arkascendedservermanager.ui.generated.resources.performance_range
import arkascendedservermanager.ui.generated.resources.performance_rcon_off
import arkascendedservermanager.ui.generated.resources.performance_stopped
import arkascendedservermanager.ui.generated.resources.performance_title
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.Sparkline
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.ui.helpers.formatGigabytes
import eu.wynq.arkascendedservermanager.ui.helpers.formatPercent
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val CHART_HEIGHT = 3.5f
private const val MILLIS_PER_MINUTE = 60_000L
private const val QUARTER_MINUTES = 15
private const val HOUR_MINUTES = 60

private enum class Range(
    val minutes: Int,
) {
    QUARTER(QUARTER_MINUTES),
    HOUR(HOUR_MINUTES),
}

/** Players, CPU and memory of the server while it runs, as far back as the manager has watched it. */
@Composable
internal fun Performance(component: ServerComponent) {
    val server =
        component.model
            .subscribeAsState()
            .value.initialServer ?: return
    val history by remember(server) { component.power.metrics(server) }.collectAsState()
    var range by rememberSaveable { mutableStateOf(Range.QUARTER) }
    val title = stringResource(Res.string.performance_title)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading(title, Modifier.weight(1f), HeadingScale.Sm)
            if (history.isNotEmpty()) {
                SegmentedControl(
                    listOf(
                        Option(Range.QUARTER, stringResource(Res.string.performance_quarter)),
                        Option(Range.HOUR, stringResource(Res.string.performance_hour)),
                    ),
                    range,
                    { range = it },
                    stringResource(Res.string.performance_range),
                    hideLabel = true,
                    size = ControlSize.Sm,
                )
            }
        }
        val latest = history.lastOrNull()
        if (latest == null) {
            Text(stringResource(Res.string.performance_stopped), variant = TextVariant.Muted)
        } else {
            val since = latest.timeMillis - range.minutes * MILLIS_PER_MINUTE
            Figures(component, latest, history.filter { it.timeMillis >= since })
        }
    }
}

@Composable
private fun Figures(
    component: ServerComponent,
    latest: MetricsSample,
    shown: List<MetricsSample>,
) {
    val administration =
        component.model
            .subscribeAsState()
            .value.initialServer
            ?.settings
            ?.administration ?: return
    val capacity = component.power.capacity

    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
        Figure(
            stringResource(Res.string.performance_players),
            latest.players?.toString() ?: "—",
            if (administration.rconEnabled) {
                stringResource(Res.string.performance_of, administration.slots.toString())
            } else {
                stringResource(Res.string.performance_rcon_off)
            },
            shown.mapNotNull { it.players?.toDouble() },
            Modifier.weight(1f),
        )
        Figure(
            stringResource(Res.string.performance_cpu),
            formatPercent(latest.cpuPercent),
            stringResource(Res.string.performance_cores, capacity.logicalProcessors),
            shown.map { it.cpuPercent },
            Modifier.weight(1f),
        )
        Figure(
            stringResource(Res.string.performance_memory),
            formatGigabytes(latest.memoryBytes),
            stringResource(Res.string.performance_of, formatGigabytes(capacity.memoryBytes)),
            shown.map { it.memoryBytes.toDouble() },
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun Figure(
    label: String,
    value: String,
    against: String,
    values: List<Double>,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(label, variant = TextVariant.Muted)
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Heading(value, scale = HeadingScale.Lg)
            Text(against, variant = TextVariant.Muted)
        }
        // Held open, so that the page does not move when the second sample arrives.
        Box(Modifier.fillMaxWidth().height(rem(CHART_HEIGHT))) { Sparkline(values, label = label) }
    }
}
