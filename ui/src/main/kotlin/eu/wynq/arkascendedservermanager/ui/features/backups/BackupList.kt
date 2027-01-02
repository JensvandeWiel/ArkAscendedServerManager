@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.backups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.backup_before_restore
import arkascendedservermanager.ui.generated.resources.backup_delete
import arkascendedservermanager.ui.generated.resources.backup_delete_message
import arkascendedservermanager.ui.generated.resources.backup_delete_title
import arkascendedservermanager.ui.generated.resources.backup_keep
import arkascendedservermanager.ui.generated.resources.backup_kept
import arkascendedservermanager.ui.generated.resources.backup_restore
import arkascendedservermanager.ui.generated.resources.backup_restore_message
import arkascendedservermanager.ui.generated.resources.backup_restore_title
import arkascendedservermanager.ui.generated.resources.backup_server
import arkascendedservermanager.ui.generated.resources.backup_shared
import arkascendedservermanager.ui.generated.resources.backup_size
import arkascendedservermanager.ui.generated.resources.backup_taken
import arkascendedservermanager.ui.generated.resources.backup_unkeep
import arkascendedservermanager.ui.generated.resources.clusters_open
import arkascendedservermanager.ui.generated.resources.maintenance_backup_hint
import arkascendedservermanager.ui.generated.resources.maintenance_backup_now
import arkascendedservermanager.ui.generated.resources.maintenance_backups
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Table
import com.rotaros.rui.components.TableColumn
import com.rotaros.rui.components.TableRow
import com.rotaros.rui.components.TableScope
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.jobs.Automations
import eu.wynq.arkascendedservermanager.appapi.jobs.Backup
import eu.wynq.arkascendedservermanager.appapi.jobs.Backups
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.backupsKept
import eu.wynq.arkascendedservermanager.appapi.jobs.includes
import eu.wynq.arkascendedservermanager.appapi.jobs.markBackedUp
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.features.clusters.openFolder
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.uuid.ExperimentalUuidApi

private const val BYTES_PER_MEGABYTE = 1024.0 * 1024.0
private const val ACTIONS_WEIGHT = 2f
private val TAKEN = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

private data class Entry(
    val server: Server,
    val backup: Backup,
) {
    val taken: String get() = TAKEN.format(Instant.ofEpochMilli(backup.takenAtMillis).atZone(ZoneId.systemDefault()))
}

/** What is waiting for the user to confirm it. */
private data class Pending(
    val entry: Entry,
    val delete: Boolean,
)

/** The backups of the servers of [scope]: take one, put one back, keep or delete it. */
@Composable
internal fun BackupList(scope: Scope) {
    val jobs = koinInject<Jobs>()
    val backups = koinInject<Backups>()
    val automations = koinInject<Automations>()
    val all by koinInject<ServersService>().servers.collectAsState()
    val progress by jobs.progress.collectAsState()
    val members = all.values.filter { scope.includes(it) }.sortedBy { it.profileName.lowercase() }
    var changes by remember { mutableIntStateOf(0) }
    var pending by remember(scope) { mutableStateOf<Pending?>(null) }
    val entries by produceState(emptyList<Entry>(), members, progress, changes) {
        value =
            withContext(Dispatchers.IO) {
                members
                    .flatMap { server -> backups.list(server).map { Entry(server, it) } }
                    .sortedByDescending { it.backup.takenAtMillis }
            }
    }
    val busy = { server: Server ->
        progress[scope]?.isBusy == true || progress[Scope.Server(server.id.toString())]?.isBusy == true
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Header(scope, enabled = members.isNotEmpty() && members.none(busy)) {
            val kept = members.maxOf { automations.all.value.backupsKept(it) }
            jobs.run(scope, listOf(Step.Backup(kept))) { ok ->
                if (ok) automations.markBackedUp(scope, System.currentTimeMillis())
            }
        }
        BackupTable(entries, members.size > 1, busy, { pending = Pending(it, delete = false) }, {
            reportingFailure { backups.keep(it.backup, !it.backup.kept) }
            changes++
        }) { pending = Pending(it, delete = true) }
    }

    pending?.let { asked ->
        Confirm(asked, { pending = null }) {
            val entry = asked.entry
            if (asked.delete) {
                reportingFailure { backups.delete(entry.backup) }
                changes++
            } else {
                jobs.run(Scope.Server(entry.server.id.toString()), listOf(Step.Restore(entry.backup.id)))
            }
            pending = null
        }
    }
}

// A file that is open elsewhere cannot be renamed or removed.
private fun reportingFailure(change: () -> Unit) {
    try {
        change()
    } catch (e: IOException) {
        ToastBannerManager.show(ToastBannerType.ERROR, e.message ?: e.toString(), timeoutMillis = null)
    }
}

@Composable
private fun Header(
    scope: Scope,
    enabled: Boolean,
    onBackUp: () -> Unit,
) {
    val jobs = koinInject<Jobs>()
    val backUp = stringResource(Res.string.maintenance_backup_now)
    Heading(stringResource(Res.string.maintenance_backups), scale = HeadingScale.Sm)
    Text(stringResource(Res.string.maintenance_backup_hint), variant = TextVariant.Muted, scale = TextScale.Sm)
    ButtonGroup(backUp, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
        Button(backUp, onBackUp, enabled = enabled)
        Button(stringResource(Res.string.clusters_open), { openFolder(jobs.backupFolder(scope)) })
    }
}

@Composable
private fun BackupTable(
    entries: List<Entry>,
    withServer: Boolean,
    busy: (Server) -> Boolean,
    onRestore: (Entry) -> Unit,
    onKeep: (Entry) -> Unit,
    onDelete: (Entry) -> Unit,
) {
    val columns =
        listOfNotNull(
            TableColumn(stringResource(Res.string.backup_server)).takeIf { withServer },
            TableColumn(stringResource(Res.string.backup_taken)),
            TableColumn(stringResource(Res.string.backup_size), numeric = true),
            TableColumn("", ACTIONS_WEIGHT, numeric = true),
        )
    Table(stringResource(Res.string.maintenance_backups), columns) {
        entries.forEach { entry -> BackupRow(entry, withServer, busy(entry.server), onRestore, onKeep, onDelete) }
    }
}

@Composable
private fun TableScope.BackupRow(
    entry: Entry,
    withServer: Boolean,
    busy: Boolean,
    onRestore: (Entry) -> Unit,
    onKeep: (Entry) -> Unit,
    onDelete: (Entry) -> Unit,
) {
    val backup = entry.backup
    val notes =
        listOfNotNull(
            stringResource(Res.string.backup_kept).takeIf { backup.kept },
            stringResource(Res.string.backup_before_restore).takeIf { backup.beforeRestore },
            stringResource(Res.string.backup_shared).takeIf { backup.shared },
        )
    TableRow {
        if (withServer) TableCell { Text(entry.server.profileName, Modifier.padding(start = Spacing.medium)) }
        TableCell {
            Column(Modifier.padding(start = Spacing.medium)) {
                Text(entry.taken, scale = TextScale.Sm)
                if (notes.isNotEmpty()) {
                    Text(notes.joinToString(), variant = TextVariant.Muted, scale = TextScale.Sm)
                }
            }
        }
        TableCell {
            Text(String.format(Locale.ROOT, "%.1f MB", backup.bytes / BYTES_PER_MEGABYTE), scale = TextScale.Sm)
        }
        TableCell { Actions(entry, busy, { onRestore(entry) }, { onKeep(entry) }, { onDelete(entry) }) }
    }
}

@Composable
private fun Actions(
    entry: Entry,
    busy: Boolean,
    onRestore: () -> Unit,
    onKeep: () -> Unit,
    onDelete: () -> Unit,
) {
    val power = koinInject<PowerCoordinator>()
    val state by remember(entry.server) { power.getPowerState(entry.server) }.collectAsState()
    val stopped = state == PowerState.Stopped || state == PowerState.Crashed
    Row(Modifier.fillMaxWidth().padding(end = Spacing.small), horizontalArrangement = Arrangement.End) {
        val restore = stringResource(Res.string.backup_restore)
        ButtonGroup(restore, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            Button(restore, onRestore, enabled = stopped && !busy)
            if (!entry.backup.shared) {
                Button(
                    stringResource(if (entry.backup.kept) Res.string.backup_unkeep else Res.string.backup_keep),
                    onKeep,
                    enabled = !busy,
                )
                IconButton(
                    RuiIcons.Trash2,
                    stringResource(Res.string.backup_delete),
                    onDelete,
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                    enabled = !busy,
                )
            }
        }
    }
}

@Composable
private fun Confirm(
    pending: Pending,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val name = pending.entry.server.profileName
    val taken = pending.entry.taken
    ConfirmationDialog(
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        title =
            if (pending.delete) {
                stringResource(Res.string.backup_delete_title)
            } else {
                stringResource(Res.string.backup_restore_title, name)
            },
        message =
            if (pending.delete) {
                stringResource(Res.string.backup_delete_message, name, taken)
            } else {
                stringResource(Res.string.backup_restore_message, name, taken)
            },
        confirmLabel = stringResource(if (pending.delete) Res.string.backup_delete else Res.string.backup_restore),
    )
}
