package eu.wynq.arkascendedservermanager.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.rotaros.rui.components.Toast
import com.rotaros.rui.components.Tone
import eu.wynq.arkascendedservermanager.appapi.jobs.JobPhase
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import org.jetbrains.compose.resources.getString

/** One toast per job, which follows it: it can be cancelled while it runs, and says how it ended. */
@Composable
internal fun JobToasts(jobs: Jobs) {
    LaunchedEffect(jobs) {
        val shown = mutableMapOf<Scope, Pair<JobProgress, Toast>>()
        jobs.progress.collect { all ->
            all.filter { (scope, progress) -> shown[scope]?.first != progress }.forEach { (scope, progress) ->
                shown[scope]?.let { ToastBannerManager.toaster.dismiss(it.second) }
                shown[scope] = progress to show(progress) { jobs.cancel(scope) }
            }
        }
    }
}

private suspend fun show(
    progress: JobProgress,
    onCancel: () -> Unit,
): Toast =
    ToastBannerManager.toaster.show(
        title = title(progress),
        description = progress.detail.ifEmpty { null },
        tone =
            when (progress.phase) {
                JobPhase.DONE -> Tone.Success
                JobPhase.FAILED -> Tone.Error
                else -> Tone.Info
            },
        actionLabel = if (progress.isBusy) getString(Res.string.maintenance_cancel) else null,
        onAction = onCancel,
    )

private suspend fun title(progress: JobProgress): String =
    when (progress.phase) {
        JobPhase.WARNING -> getString(Res.string.maintenance_step_warning, progress.minutes)
        JobPhase.STOPPING -> getString(Res.string.maintenance_step_stopping, progress.server)
        JobPhase.UPDATING -> getString(Res.string.maintenance_step_updating, progress.server)
        JobPhase.STARTING -> getString(Res.string.maintenance_step_starting, progress.server)
        JobPhase.BACKING_UP -> getString(Res.string.maintenance_step_backing_up)
        JobPhase.RESTORING -> getString(Res.string.maintenance_step_restoring)
        JobPhase.DONE -> getString(Res.string.maintenance_step_done)
        JobPhase.CANCELLED -> getString(Res.string.maintenance_step_cancelled)
        JobPhase.FAILED -> getString(Res.string.maintenance_step_failed)
    }
