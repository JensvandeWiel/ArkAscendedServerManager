package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_apply
import arkascendedservermanager.ui.generated.resources.console_rename_tribe
import arkascendedservermanager.ui.generated.resources.console_speed
import arkascendedservermanager.ui.generated.resources.console_speed_action
import arkascendedservermanager.ui.generated.resources.console_speed_hint
import arkascendedservermanager.ui.generated.resources.console_time
import arkascendedservermanager.ui.generated.resources.console_time_action
import arkascendedservermanager.ui.generated.resources.console_time_dawn
import arkascendedservermanager.ui.generated.resources.console_time_dusk
import arkascendedservermanager.ui.generated.resources.console_time_night
import arkascendedservermanager.ui.generated.resources.console_time_noon
import arkascendedservermanager.ui.generated.resources.console_tribe_new
import arkascendedservermanager.ui.generated.resources.console_tribe_old
import arkascendedservermanager.ui.generated.resources.console_wild_dinos
import arkascendedservermanager.ui.generated.resources.console_wild_dinos_hint
import arkascendedservermanager.ui.generated.resources.console_wild_dinos_title
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Slider
import com.rotaros.rui.components.TimeInput
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.isSendableName
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import org.jetbrains.compose.resources.stringResource

private const val MINUTES = 60
private const val DAWN = 6 * MINUTES
private const val NOON = 12 * MINUTES
private const val DUSK = 19 * MINUTES
private const val NIGHT = 0
private const val SLOWEST = 0.5
private const val FASTEST = 16.0

@Composable
internal fun TimeDialog(
    console: ConsoleController,
    onClose: () -> Unit,
) {
    var time by remember { mutableStateOf<Int?>(NOON) }
    val title = stringResource(Res.string.console_time)
    val action = stringResource(Res.string.console_time_action)
    val presets =
        listOf(
            stringResource(Res.string.console_time_dawn) to DAWN,
            stringResource(Res.string.console_time_noon) to NOON,
            stringResource(Res.string.console_time_dusk) to DUSK,
            stringResource(Res.string.console_time_night) to NIGHT,
        )

    SendDialog(
        title = title,
        confirmLabel = action,
        canSend = time != null,
        onSend = {
            time?.let { console.send(action, listOf(RconCommands.setTimeOfDay(it / MINUTES, it % MINUTES))) }
        },
        onClose = onClose,
    ) {
        ButtonGroup(title, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            presets.forEach { (name, minutes) -> Button(name, { time = minutes }) }
        }
        TimeInput(time, { time = it }, title)
    }
}

@Composable
internal fun SpeedDialog(
    console: ConsoleController,
    onClose: () -> Unit,
) {
    var speed by remember { mutableStateOf(1.0) }
    val action = stringResource(Res.string.console_speed_action)
    SendDialog(
        title = stringResource(Res.string.console_speed),
        confirmLabel = action,
        canSend = true,
        onSend = { console.send(action, listOf(RconCommands.slomo(speed))) },
        onClose = onClose,
    ) {
        Slider(
            speed,
            { speed = it },
            stringResource(Res.string.console_speed),
            hint = stringResource(Res.string.console_speed_hint),
            min = SLOWEST,
            max = FASTEST,
            step = SLOWEST,
        )
    }
}

@Composable
internal fun RenameTribeDialog(
    console: ConsoleController,
    onClose: () -> Unit,
) {
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    val title = stringResource(Res.string.console_rename_tribe)
    SendDialog(
        title = title,
        confirmLabel = stringResource(Res.string.console_apply),
        canSend = isSendableName(old) && isSendableName(new),
        onSend = { console.send(title, listOf(RconCommands.renameTribe(old.trim(), new.trim()))) },
        onClose = onClose,
    ) {
        Input(old, { old = it }, stringResource(Res.string.console_tribe_old), error = asciiError(old))
        Input(new, { new = it }, stringResource(Res.string.console_tribe_new), error = asciiError(new))
    }
}

@Composable
internal fun WipeDialog(
    console: ConsoleController,
    onClose: () -> Unit,
) {
    val wipe = stringResource(Res.string.console_wild_dinos)
    ConfirmationDialog(
        onConfirm = {
            console.send(wipe, listOf(RconCommands.DESTROY_WILD_DINOS))
            onClose()
        },
        onDismiss = onClose,
        title = stringResource(Res.string.console_wild_dinos_title),
        message = stringResource(Res.string.console_wild_dinos_hint),
        confirmLabel = wipe,
    )
}
