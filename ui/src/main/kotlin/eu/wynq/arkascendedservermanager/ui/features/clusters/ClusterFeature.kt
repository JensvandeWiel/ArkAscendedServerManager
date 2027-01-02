package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.cluster_page_chat
import arkascendedservermanager.ui.generated.resources.cluster_page_maintenance
import arkascendedservermanager.ui.generated.resources.cluster_page_overview
import arkascendedservermanager.ui.generated.resources.cluster_page_players
import arkascendedservermanager.ui.generated.resources.cluster_page_shared
import arkascendedservermanager.ui.generated.resources.cluster_page_transfers
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.ui.features.players.PlayersAccess
import org.jetbrains.compose.resources.StringResource

/** A part of a cluster's page. A new one is added here and nowhere else. */
class ClusterFeature(
    val id: String,
    val title: StringResource,
    val content: @Composable (ClustersComponent, ClusterSummaryDto) -> Unit,
)

val clusterOverview =
    ClusterFeature("overview", Res.string.cluster_page_overview) { component, cluster ->
        ClusterOverview(component, cluster)
    }

val clusterFeatures: List<ClusterFeature> =
    listOf(
        clusterOverview,
        ClusterFeature("shared", Res.string.cluster_page_shared) { component, cluster ->
            SharedSettingsPage(component, cluster)
        },
        ClusterFeature("transfers", Res.string.cluster_page_transfers) { component, cluster ->
            TransfersPage(component, cluster)
        },
        ClusterFeature("players", Res.string.cluster_page_players) { _, cluster -> PlayersAccess(cluster.id) },
        ClusterFeature("chat", Res.string.cluster_page_chat) { component, cluster ->
            ClusterChatPage(component, cluster)
        },
        ClusterFeature("maintenance", Res.string.cluster_page_maintenance) { _, cluster -> MaintenancePage(cluster) },
    )
