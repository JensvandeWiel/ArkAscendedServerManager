@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.clusters_configuration_group
import arkascendedservermanager.ui.generated.resources.clusters_none
import arkascendedservermanager.ui.generated.resources.server_details_cluster_dir_override_hint
import arkascendedservermanager.ui.generated.resources.server_details_cluster_dir_override_label
import arkascendedservermanager.ui.generated.resources.server_details_cluster_id_hint
import arkascendedservermanager.ui.generated.resources.server_details_cluster_id_label
import arkascendedservermanager.ui.generated.resources.server_details_cluster_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import eu.wynq.arkascendedservermanager.ui.components.FormSelectField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.SettingRow
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun ClusterSection(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val clusterLabel = stringResource(Res.string.server_details_cluster_label)
    val clusterIdLabel = stringResource(Res.string.server_details_cluster_id_label)
    val clusterIdHint = stringResource(Res.string.server_details_cluster_id_hint)
    val clusterDirOverrideLabel = stringResource(Res.string.server_details_cluster_dir_override_label)
    val clusterDirOverrideHint = stringResource(Res.string.server_details_cluster_dir_override_hint)
    val clustersConfigurationGroup = stringResource(Res.string.clusters_configuration_group)
    val clustersNoneLabel = stringResource(Res.string.clusters_none)
    val clusters by component.clusters.collectAsState()

    model.server?.run {
        SectionHeader(clustersConfigurationGroup)
        FormSelectField(
            value = clusters[cluster?.id?.toString()],
            onValueChange = component::updateServerCluster,
            options = clusters.values.toList(),
            optionLabel = { clusterOption -> clusterOption?.name ?: clustersNoneLabel },
            label = clusterLabel,
            compareWith = { a, b -> a?.id == b?.id },
        )
        if (cluster != null) {
            SettingRow(clusterIdLabel, hint = clusterIdHint) {
                Text(settings.administration.clusterId.orEmpty(), scale = TextScale.Sm)
            }
            SettingRow(clusterDirOverrideLabel, hint = clusterDirOverrideHint) {
                Text(settings.administration.clusterDirOverride.orEmpty(), scale = TextScale.Sm)
            }
        }
    }
}
