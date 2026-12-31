@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.clusters_add_cluster
import arkascendedservermanager.ui.generated.resources.clusters_delete_dialog_message
import arkascendedservermanager.ui.generated.resources.clusters_delete_dialog_title
import arkascendedservermanager.ui.generated.resources.clusters_name_hint
import arkascendedservermanager.ui.generated.resources.clusters_name_label
import arkascendedservermanager.ui.generated.resources.clusters_remove_cluster
import arkascendedservermanager.ui.generated.resources.clusters_title
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Card
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun ClustersScreen(component: ClustersComponent) {
    val clusters by component.clusters.collectAsState()
    val model by component.model.subscribeAsState()

    if (model.isDeleteClusterDialogOpen != null) {
        ConfirmationDialog(
            component::onDeletionDialogConfirmed,
            component::onDeletionDialogDismissed,
            title = stringResource(Res.string.clusters_delete_dialog_title),
            message =
                stringResource(
                    Res.string.clusters_delete_dialog_message,
                    model.isDeleteClusterDialogOpen?.name ?: "",
                ),
        )
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(rem(1f))) {
        PageHeader(stringResource(Res.string.clusters_title)) {
            val add = stringResource(Res.string.clusters_add_cluster)
            Tooltip(add) {
                IconButton(RuiIcons.Plus, add, component::createCluster, size = ControlSize.Sm)
            }
        }
        val listState = rememberLazyListState()
        ScrollArea(listState, Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                items(clusters.values.toList(), key = { it.id }) { cluster ->
                    ClusterCard(
                        cluster = cluster,
                        onClusterRename = component::renameCluster,
                        onClusterDeleteClicked = component::onDeleteClusterClicked,
                    )
                }
            }
        }
    }
}

@Composable
fun ClusterCard(
    cluster: ClusterSummaryDto,
    onClusterRename: (String, String) -> Unit,
    onClusterDeleteClicked: (ClusterSummaryDto) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Heading(cluster.name, scale = HeadingScale.Sm)
                    Text(cluster.id, variant = TextVariant.Muted)
                }
                val remove = stringResource(Res.string.clusters_remove_cluster)
                Tooltip(remove) {
                    IconButton(
                        RuiIcons.Trash2,
                        remove,
                        { onClusterDeleteClicked(cluster) },
                        size = ControlSize.Sm,
                        enabled = cluster.serverIds.isEmpty(),
                    )
                }
            }
            FormTextField(
                value = cluster.name,
                onValueChange = { onClusterRename(cluster.id, it) },
                label = stringResource(Res.string.clusters_name_label),
                hint = stringResource(Res.string.clusters_name_hint),
            )
        }
    }
}
