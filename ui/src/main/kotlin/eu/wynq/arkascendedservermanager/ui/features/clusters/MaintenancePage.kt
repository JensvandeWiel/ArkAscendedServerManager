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
import arkascendedservermanager.ui.generated.resources.clusters_save_name
import arkascendedservermanager.ui.generated.resources.maintenance_backup_every
import arkascendedservermanager.ui.generated.resources.maintenance_backup_hint
import arkascendedservermanager.ui.generated.resources.maintenance_backup_now
import arkascendedservermanager.ui.generated.resources.maintenance_backups
import arkascendedservermanager.ui.generated.resources.maintenance_cancel
import arkascendedservermanager.ui.generated.resources.maintenance_keep
import arkascendedservermanager.ui.generated.resources.maintenance_last_backup
import arkascendedservermanager.ui.generated.resources.maintenance_never
import arkascendedservermanager.ui.generated.resources.maintenance_restart
import arkascendedservermanager.ui.generated.resources.maintenance_restart_hint
import arkascendedservermanager.ui.generated.resources.maintenance_rolling
import arkascendedservermanager.ui.generated.resources.maintenance_save_every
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
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterMaintenance
import eu.wynq.arkascendedservermanager.appapi.jobs.JobPhase
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val DEFAULT_WARNING = 10.0
private const val NUMBER_FIELD_WIDTH = 9f
private val WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@Composable
internal fun MaintenancePage(scope: Scope) {
    val maintenance = koinInject<ClusterMaintenance>()
    val jobs = koinInject<Jobs>()
    val all by jobs.progress.collectAsState()
    val progress = all[scope]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.large)) {
        progress?.let { Progress(it) { jobs.cancel(scope) } }
        RollingRestart(jobs, scope, progress?.isBusy == true)
        if (scope is Scope.Cluster) {
            Backups(maintenance, jobs, scope.id, progress)
        } else {
            val backup = stringResource(Res.string.maintenance_backup_now)
            Button(
                backup,
                { jobs.run(scope, listOf(Step.Backup())) },
                variant = ButtonVariant.Outline,
                size = ControlSize.Sm,
                enabled = progress?.isBusy != true,
            )
        }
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
    maintenance: ClusterMaintenance,
    jobs: Jobs,
    clusterId: String,
    progress: JobProgress?,
) {
    // Read again when a backup ends, for the time of the last one.
    val stored = remember(clusterId, progress?.phase) { maintenance.schedule(clusterId) }
    var saveEvery by remember(clusterId) { mutableStateOf(stored.saveEveryMinutes) }
    var backupEvery by remember(clusterId) { mutableStateOf(stored.backupEveryHours) }
    var kept by remember(clusterId) { mutableStateOf(stored.backupsKept) }
    val save = stringResource(Res.string.clusters_save_name)
    val last =
        if (stored.lastBackupMillis == 0L) {
            stringResource(Res.string.maintenance_never)
        } else {
            WHEN.format(Instant.ofEpochMilli(stored.lastBackupMillis).atZone(ZoneId.systemDefault()))
        }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Heading(stringResource(Res.string.maintenance_backups), scale = HeadingScale.Sm)
        Text(stringResource(Res.string.maintenance_backup_hint), variant = TextVariant.Muted, scale = TextScale.Sm)
        Count(saveEvery, stringResource(Res.string.maintenance_save_every)) { saveEvery = it }
        Count(backupEvery, stringResource(Res.string.maintenance_backup_every)) { backupEvery = it }
        Count(kept, stringResource(Res.string.maintenance_keep)) { kept = it.coerceAtLeast(1) }
        Text(stringResource(Res.string.maintenance_last_backup, last), scale = TextScale.Sm)
        ButtonGroup(save, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            Button(save, {
                val current = maintenance.schedule(clusterId)
                maintenance.saveSchedule(
                    clusterId,
                    current.copy(saveEveryMinutes = saveEvery, backupEveryHours = backupEvery, backupsKept = kept),
                )
                ToastBannerManager.show(ToastBannerType.SUCCESS, "Backup schedule saved")
            })
            Button(
                stringResource(Res.string.maintenance_backup_now),
                { maintenance.backupNow(clusterId) },
                enabled = progress?.isBusy != true,
            )
            Button(
                stringResource(Res.string.clusters_open),
                { openFolder(jobs.backupFolder(Scope.Cluster(clusterId))) },
            )
        }
    }
}

@Composable
private fun Count(
    value: Int,
    label: String,
    onChange: (Int) -> Unit,
) {
    NumberInput(
        value.toDouble(),
        { onChange(it?.toInt() ?: 0) },
        label,
        Modifier.width(rem(NUMBER_FIELD_WIDTH)),
        min = 0.0,
    )
}
