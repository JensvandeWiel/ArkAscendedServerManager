package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.clusters_open
import arkascendedservermanager.ui.generated.resources.maintenance_backup_hint
import arkascendedservermanager.ui.generated.resources.maintenance_backup_now
import arkascendedservermanager.ui.generated.resources.maintenance_backups
import arkascendedservermanager.ui.generated.resources.maintenance_cancel
import arkascendedservermanager.ui.generated.resources.maintenance_restart
import arkascendedservermanager.ui.generated.resources.maintenance_restart_hint
import arkascendedservermanager.ui.generated.resources.maintenance_rolling
import arkascendedservermanager.ui.generated.resources.maintenance_step_backing_up
import arkascendedservermanager.ui.generated.resources.maintenance_step_cancelled
import arkascendedservermanager.ui.generated.resources.maintenance_step_done
import arkascendedservermanager.ui.generated.resources.maintenance_step_failed
import arkascendedservermanager.ui.generated.resources.maintenance_step_starting
import arkascendedservermanager.ui.generated.resources.maintenance_step_stopping
import arkascendedservermanager.ui.generated.resources.maintenance_step_updating
import arkascendedservermanager.ui.generated.resources.maintenance_step_warning
import arkascendedservermanager.ui.generated.resources.maintenance_update
import arkascendedservermanager.ui.generated.resources.maintenance_warning_minutes
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.NumberInput
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.jobs.Automations
import eu.wynq.arkascendedservermanager.appapi.jobs.JobPhase
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.backupsKept
import eu.wynq.arkascendedservermanager.appapi.jobs.markBackedUp
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val DEFAULT_WARNING = 10.0
private const val NUMBER_FIELD_WIDTH = 9f

@Composable
internal fun MaintenancePage(scope: Scope) {
    val automations = koinInject<Automations>()
    val jobs = koinInject<Jobs>()
    val all by jobs.progress.collectAsState()
    val progress = all[scope]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.large)) {
        progress?.let { Progress(it) { jobs.cancel(scope) } }
        RollingRestart(jobs, scope, progress?.isBusy == true)
        Backups(jobs, automations, scope, progress?.isBusy == true)
    }
}

@Composable
private fun Progress(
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

@Composable
private fun RollingRestart(
    jobs: Jobs,
    scope: Scope,
    busy: Boolean,
) {
    var warning by remember(scope) { mutableStateOf<Double?>(DEFAULT_WARNING) }
    val restart = stringResource(Res.string.maintenance_restart)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Heading(stringResource(Res.string.maintenance_rolling), scale = HeadingScale.Sm)
        Text(stringResource(Res.string.maintenance_restart_hint), variant = TextVariant.Muted, scale = TextScale.Sm)
        NumberInput(
            warning,
            { warning = it },
            stringResource(Res.string.maintenance_warning_minutes),
            Modifier.width(rem(NUMBER_FIELD_WIDTH)),
            min = 0.0,
        )
        ButtonGroup(restart, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            fun restartAll(update: Boolean) = jobs.run(scope, listOf(Step.Restart(warning?.toInt() ?: 0, update)))
            Button(restart, { restartAll(false) }, enabled = !busy)
            Button(
                stringResource(Res.string.maintenance_update),
                { restartAll(true) },
                enabled = !busy,
            )
        }
    }
}

@Composable
private fun Backups(
    jobs: Jobs,
    automations: Automations,
    scope: Scope,
    busy: Boolean,
) {
    val backup = stringResource(Res.string.maintenance_backup_now)
    val all by automations.all.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Heading(stringResource(Res.string.maintenance_backups), scale = HeadingScale.Sm)
        Text(stringResource(Res.string.maintenance_backup_hint), variant = TextVariant.Muted, scale = TextScale.Sm)
        ButtonGroup(backup, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            fun backUp() =
                jobs.run(scope, listOf(Step.Backup(all.backupsKept(scope)))) { ok ->
                    if (ok) automations.markBackedUp(scope, System.currentTimeMillis())
                }
            Button(backup, { backUp() }, enabled = !busy)
            Button(stringResource(Res.string.clusters_open), { openFolder(jobs.backupFolder(scope)) })
        }
    }
}
