package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.restart_pending_many
import arkascendedservermanager.ui.generated.resources.restart_pending_one
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Tone
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.changes.restartChanges
import eu.wynq.arkascendedservermanager.appapi.model.Server
import org.jetbrains.compose.resources.stringResource

/** How many saved changes the running server does not have yet; none while it is down. */
@Composable
internal fun pendingRestartCount(
    applied: Server?,
    saved: Server?,
    powerState: PowerState,
): Int {
    val up = powerState == PowerState.Running || powerState == PowerState.Starting
    if (!up || applied == null || saved == null) return 0
    return remember(applied, saved) { restartChanges(applied, saved).size }
}

@Composable
internal fun RestartPendingMessage(count: Int) {
    if (count == 0) return
    Message(restartPendingText(count), tone = Tone.Warning)
}

@Composable
internal fun restartPendingText(count: Int): String =
    if (count == 1) {
        stringResource(Res.string.restart_pending_one)
    } else {
        stringResource(Res.string.restart_pending_many, count)
    }
