package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.page_all_servers
import arkascendedservermanager.ui.generated.resources.review_app_group
import arkascendedservermanager.ui.generated.resources.review_close
import arkascendedservermanager.ui.generated.resources.review_entries_format
import arkascendedservermanager.ui.generated.resources.review_revert
import arkascendedservermanager.ui.generated.resources.review_title
import arkascendedservermanager.ui.generated.resources.review_unset
import arkascendedservermanager.ui.generated.resources.save_bar_invalid_in
import arkascendedservermanager.ui.generated.resources.save_bar_unsaved
import arkascendedservermanager.ui.generated.resources.save_bar_unsaved_many
import arkascendedservermanager.ui.generated.resources.save_bar_unsaved_one
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.changes.ServerChange
import eu.wynq.arkascendedservermanager.appapi.changes.humanize
import eu.wynq.arkascendedservermanager.appapi.changes.serverChanges
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.validation.errors
import eu.wynq.arkascendedservermanager.appapi.validation.issues
import eu.wynq.arkascendedservermanager.ui.components.ResizableDialogs
import eu.wynq.arkascendedservermanager.ui.components.SaveBar
import eu.wynq.arkascendedservermanager.ui.components.dialogListHeight
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val REVIEW_WIDTH = 44f

// The title and the button around the list, in rem.
private const val AROUND_REVIEW = 12f

@Composable
internal fun ServerSaveBar(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    var reviewing by remember { mutableStateOf(false) }
    var sharedChanges by remember { mutableStateOf(emptyList<ServerChange>()) }
    val saved = model.initialServer
    val edited = model.server
    if (saved == null || edited == null || !model.isDirty()) return
    val changes = remember(saved, edited) { serverChanges(saved, edited) }

    SaveBar(
        label =
            when (changes.size) {
                0 -> stringResource(Res.string.save_bar_unsaved)
                1 -> stringResource(Res.string.save_bar_unsaved_one)
                else -> stringResource(Res.string.save_bar_unsaved_many, changes.size)
            },
        canSave = model.canSave(),
        onSave = {
            sharedChanges = component.newOverrides()
            if (sharedChanges.isEmpty()) component.saveServer()
        },
        onDiscard = component::discardChanges,
        problem =
            model.iniError()
                ?: edited
                    .issues()
                    .errors
                    .map { humanize(it.property.name) }
                    .distinct()
                    .takeIf { it.isNotEmpty() }
                    ?.let { stringResource(Res.string.save_bar_invalid_in, it.joinToString()) },
        onReview = { reviewing = true },
    )

    if (reviewing) ReviewDialog(changes, component::revert) { reviewing = false }
    if (sharedChanges.isNotEmpty()) {
        val inCluster = sharedChanges.any { component.sharedBy(it) is Scope.Cluster }
        SharedChangeDialog(
            sharedBy = edited.cluster?.name.takeIf { inCluster } ?: stringResource(Res.string.page_all_servers),
            names = sharedChanges.map { it.name },
            onOverride = {
                component.saveServer()
                sharedChanges = emptyList()
            },
            onChangeShared = {
                component.saveShared(sharedChanges)
                sharedChanges = emptyList()
            },
            onClose = { sharedChanges = emptyList() },
        )
    }
}

@Composable
private fun ReviewDialog(
    changes: List<ServerChange>,
    onRevert: (ServerChange) -> Unit,
    onClose: () -> Unit,
) {
    val unset = stringResource(Res.string.review_unset)
    val appGroup = stringResource(Res.string.review_app_group)
    val close = stringResource(Res.string.review_close)
    ResizableDialogs {
        Dialog(
            open = true,
            onClose = onClose,
            title = stringResource(Res.string.review_title),
            maxWidth = rem(REVIEW_WIDTH),
            actions = { Button(close, onClose) },
        ) {
            val revert = stringResource(Res.string.review_revert)
            ScrollArea(Modifier.heightIn(max = dialogListHeight(AROUND_REVIEW))) {
                Column(Modifier.padding(end = Spacing.medium)) {
                    changes.forEach { change ->
                        val old =
                            change.oldCount?.let { stringResource(Res.string.review_entries_format, it) }
                                ?: shown(change.old, unset)
                        val new =
                            change.newCount?.let { stringResource(Res.string.review_entries_format, it) }
                                ?: shown(change.new, unset)
                        ListItem(
                            title = change.name,
                            description = "${change.file ?: appGroup}: $old → $new",
                            end = {
                                Button(
                                    revert,
                                    { onRevert(change) },
                                    variant = ButtonVariant.Outline,
                                    size = ControlSize.Sm,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun shown(
    value: String?,
    unset: String,
): String =
    when (value?.lowercase()) {
        null, "" -> unset
        "true" -> "on"
        "false" -> "off"
        else -> value
    }
