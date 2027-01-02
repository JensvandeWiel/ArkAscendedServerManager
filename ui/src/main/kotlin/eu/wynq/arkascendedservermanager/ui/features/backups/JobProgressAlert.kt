package eu.wynq.arkascendedservermanager.ui.features.backups

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.maintenance_cancel
import arkascendedservermanager.ui.generated.resources.maintenance_step_backing_up
import arkascendedservermanager.ui.generated.resources.maintenance_step_cancelled
import arkascendedservermanager.ui.generated.resources.maintenance_step_done
import arkascendedservermanager.ui.generated.resources.maintenance_step_failed
import arkascendedservermanager.ui.generated.resources.maintenance_step_restoring
import arkascendedservermanager.ui.generated.resources.maintenance_step_starting
import arkascendedservermanager.ui.generated.resources.maintenance_step_stopping
import arkascendedservermanager.ui.generated.resources.maintenance_step_updating
import arkascendedservermanager.ui.generated.resources.maintenance_step_warning
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.jobs.JobPhase
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import org.jetbrains.compose.resources.stringResource

/** Where a job is, with a way to stop it while it runs. */
@Composable
internal fun JobProgressAlert(
    progress: JobProgress,
    onCancel: () -> Unit,
) {
    val title =
        when (progress.phase) {
            JobPhase.WARNING -> stringResource(Res.string.maintenance_step_warning, progress.minutes)
            JobPhase.STOPPING -> stringResource(Res.string.maintenance_step_stopping, progress.server)
            JobPhase.UPDATING -> stringResource(Res.string.maintenance_step_updating, progress.server)
            JobPhase.STARTING -> stringResource(Res.string.maintenance_step_starting, progress.server)
            JobPhase.BACKING_UP -> stringResource(Res.string.maintenance_step_backing_up)
            JobPhase.RESTORING -> stringResource(Res.string.maintenance_step_restoring)
            JobPhase.DONE -> stringResource(Res.string.maintenance_step_done)
            JobPhase.CANCELLED -> stringResource(Res.string.maintenance_step_cancelled)
            JobPhase.FAILED -> stringResource(Res.string.maintenance_step_failed)
        }
    val cancel = stringResource(Res.string.maintenance_cancel)
    Alert(
        title,
        description = progress.detail.ifEmpty { null },
        tone =
            when (progress.phase) {
                JobPhase.DONE -> Tone.Success
                JobPhase.FAILED -> Tone.Error
                else -> Tone.Info
            },
        actions =
            if (progress.isBusy) {
                { Button(cancel, onCancel, variant = ButtonVariant.Outline, size = ControlSize.Sm) }
            } else {
                null
            },
    )
}
