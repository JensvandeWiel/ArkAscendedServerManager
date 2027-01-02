package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.automation_title
import arkascendedservermanager.ui.generated.resources.cluster_page_chat
import arkascendedservermanager.ui.generated.resources.cluster_page_maintenance
import arkascendedservermanager.ui.generated.resources.cluster_page_overview
import arkascendedservermanager.ui.generated.resources.cluster_page_players
import arkascendedservermanager.ui.generated.resources.cluster_page_shared
import arkascendedservermanager.ui.generated.resources.cluster_page_transfers
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.ui.features.automation.AutomationsPage
import eu.wynq.arkascendedservermanager.ui.features.players.PlayersAccess
import org.jetbrains.compose.resources.StringResource

/**
 * One feature's page, for a cluster, for all servers, or both. A new one is added to [features] and nowhere else.
 */
class Feature(
    val id: String,
    val title: StringResource,
    val allServers: (@Composable (ClustersComponent) -> Unit)? = null,
    val cluster: (@Composable (ClustersComponent, ClusterSummaryDto) -> Unit)? = null,
)

val overviewFeature =
    Feature(
        "overview",
        Res.string.cluster_page_overview,
        cluster = { component, cluster -> ClusterOverview(component, cluster) },
    )

val features: List<Feature> =
    listOf(
        overviewFeature,
        Feature(
            "shared",
            Res.string.cluster_page_shared,
            allServers = { SharedSettingsPage(it, Scope.Manager) },
            cluster = { component, cluster -> SharedSettingsPage(component, Scope.Cluster(cluster.id)) },
        ),
        Feature(
            "transfers",
            Res.string.cluster_page_transfers,
            cluster = { component, cluster -> TransfersPage(component, cluster) },
        ),
        Feature(
            "players",
            Res.string.cluster_page_players,
            allServers = { PlayersAccess(clusterId = null) },
            cluster = { _, cluster -> PlayersAccess(cluster.id) },
        ),
        Feature(
            "chat",
            Res.string.cluster_page_chat,
            cluster = { component, cluster -> ClusterChatPage(component, cluster) },
        ),
        Feature(
            "automation",
            Res.string.automation_title,
            allServers = { AutomationsPage(Scope.Manager) },
            cluster = { _, cluster -> AutomationsPage(Scope.Cluster(cluster.id), inherited = listOf(Scope.Manager)) },
        ),
        Feature(
            "maintenance",
            Res.string.cluster_page_maintenance,
            allServers = { MaintenancePage(Scope.Manager) },
            cluster = { _, cluster -> MaintenancePage(Scope.Cluster(cluster.id)) },
        ),
    )
