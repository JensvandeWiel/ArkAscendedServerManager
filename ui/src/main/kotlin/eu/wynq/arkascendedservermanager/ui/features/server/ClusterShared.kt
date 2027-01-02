@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.shared_banner
import arkascendedservermanager.ui.generated.resources.shared_banner_use
import arkascendedservermanager.ui.generated.resources.shared_dialog_cluster
import arkascendedservermanager.ui.generated.resources.shared_dialog_message
import arkascendedservermanager.ui.generated.resources.shared_dialog_override
import arkascendedservermanager.ui.generated.resources.shared_dialog_title
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiSchemaDto
import eu.wynq.arkascendedservermanager.ui.components.ClusterMark
import eu.wynq.arkascendedservermanager.ui.components.LocalClusterMarks
import eu.wynq.arkascendedservermanager.ui.features.clusters.applyShared
import eu.wynq.arkascendedservermanager.ui.features.clusters.overriddenSettings
import eu.wynq.arkascendedservermanager.ui.features.clusters.settingId
import eu.wynq.arkascendedservermanager.ui.features.clusters.shareableSettings
import eu.wynq.arkascendedservermanager.ui.features.copy.writes
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

/** Marks the shared settings on the server's pages, and says when it overrides any. */
@Composable
internal fun ClusterSharedSettings(
    component: ServerComponent,
    schema: ServerConfigUiSchemaDto,
    showBanner: Boolean,
    content: @Composable () -> Unit,
) {
    val model by component.model.subscribeAsState()
    val server = model.server
    val shared = remember(server?.cluster) { component.clusterShared() }
    if (server == null || shared == null || shared.keys.isEmpty()) {
        content()
        return
    }
    val overridden = remember(server, shared) { overriddenSettings(server, shared) }
    val ids = overridden.map { it.settingId }.toSet()
    val fields =
        remember(schema) {
            schema.tabs.flatMap { tab ->
                tab.sections.flatMap { listOfNotNull(it.toggle) + it.fields }
            }
        }
    val marks =
        remember(shared, ids) {
            shareableSettings(listOf(shared.template, server))
                .filter { it.settingId in shared.keys }
                .mapNotNull { setting ->
                    val field = fields.firstOrNull { it.writes(setting) } ?: return@mapNotNull null
                    val mark =
                        ClusterMark(setting.settingId in ids) {
                            component.updateServer { applyShared(it, shared, setOf(setting.settingId)) }
                        }
                    field.label to mark
                }.toMap()
        }

    if (showBanner && overridden.isNotEmpty()) {
        val use = stringResource(Res.string.shared_banner_use)
        Alert(
            stringResource(Res.string.shared_banner),
            description = overridden.joinToString { it.name },
            tone = Tone.Warning,
            actions = {
                Button(
                    use,
                    { component.updateServer { applyShared(it, shared) } },
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                )
            },
        )
    }
    CompositionLocalProvider(LocalClusterMarks provides marks, content = content)
}

/** Asked before saving a server that newly differs from what its cluster shares. */
@Composable
internal fun SharedChangeDialog(
    cluster: String,
    names: List<String>,
    onOverride: () -> Unit,
    onChangeCluster: () -> Unit,
    onClose: () -> Unit,
) {
    val cancel = stringResource(Res.string.action_cancel)
    val override = stringResource(Res.string.shared_dialog_override)
    val everywhere = stringResource(Res.string.shared_dialog_cluster)
    Dialog(
        open = true,
        onClose = onClose,
        title = stringResource(Res.string.shared_dialog_title, cluster),
        description = stringResource(Res.string.shared_dialog_message, names.joinToString()),
        actions = {
            Button(cancel, onClose, variant = ButtonVariant.Outline)
            Button(override, onOverride, variant = ButtonVariant.Outline)
            Button(everywhere, onChangeCluster)
        },
    )
}
