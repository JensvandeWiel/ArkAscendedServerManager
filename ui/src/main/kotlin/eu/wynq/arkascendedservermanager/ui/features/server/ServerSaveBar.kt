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
import arkascendedservermanager.ui.generated.resources.review_app_group
import arkascendedservermanager.ui.generated.resources.review_close
import arkascendedservermanager.ui.generated.resources.review_entries_format
import arkascendedservermanager.ui.generated.resources.review_revert
import arkascendedservermanager.ui.generated.resources.review_title
import arkascendedservermanager.ui.generated.resources.review_unset
import arkascendedservermanager.ui.generated.resources.save_bar_invalid
import arkascendedservermanager.ui.generated.resources.save_bar_invalid_in
import arkascendedservermanager.ui.generated.resources.save_bar_unsaved
import arkascendedservermanager.ui.generated.resources.save_bar_unsaved_many
import arkascendedservermanager.ui.generated.resources.save_bar_unsaved_one
import arkascendedservermanager.ui.generated.resources.server_section_settings
import arkascendedservermanager.ui.generated.resources.server_section_tables
import arkascendedservermanager.ui.generated.resources.settings_category_installation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.ResizableDialogs
import eu.wynq.arkascendedservermanager.ui.components.SaveBar
import eu.wynq.arkascendedservermanager.ui.components.dialogListHeight
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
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
                ?: invalidPlaces(edited)
                    .takeIf { !model.isValid() }
                    ?.let { places ->
                        if (places.isEmpty()) {
                            stringResource(Res.string.save_bar_invalid)
                        } else {
                            stringResource(
                                Res.string.save_bar_invalid_in,
                                places.map { stringResource(it) }.joinToString(),
                            )
                        }
                    },
        onReview = { reviewing = true },
    )

    if (reviewing) ReviewDialog(changes, component::revert) { reviewing = false }
    if (sharedChanges.isNotEmpty()) {
        SharedChangeDialog(
            cluster = edited.cluster?.name.orEmpty(),
            names = sharedChanges.map { it.name },
            onOverride = {
                component.saveServer()
                sharedChanges = emptyList()
            },
            onChangeCluster = {
                component.saveForCluster(sharedChanges)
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

/** The parts of the server page that hold something that cannot be saved. */
private fun invalidPlaces(server: Server): List<StringResource> =
    listOfNotNull(
        Res.string.settings_category_installation.takeIf {
            !server.validateProfileName() || !server.validateInstallationLocation()
        },
        Res.string.server_section_settings.takeIf {
            !server.settings.validate() || !server.gameUserSettings.validate()
        },
        Res.string.server_section_tables.takeIf { !server.game.validate() },
    )
