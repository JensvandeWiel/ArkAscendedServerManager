@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.clusters_error_create_failed
import arkascendedservermanager.ui.generated.resources.clusters_error_delete_failed
import arkascendedservermanager.ui.generated.resources.clusters_error_delete_has_servers
import arkascendedservermanager.ui.generated.resources.error_unknown
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.uuid.ExperimentalUuidApi

class ClustersComponent(
    componentContext: ComponentContext,
) : ComponentContext by componentContext,
    KoinComponent {
    val clustersService: ClustersApi by inject()
    private val appScope: CoroutineScope by inject()
    private val _model: MutableValue<ClustersModel> = MutableValue(ClustersModel())
    val model: Value<ClustersModel> get() = _model

    val clusters = clustersService.clusters

    init {
        clustersService.loadClusters()
    }

    fun renameCluster(
        clusterId: String,
        name: String,
    ) {
        clustersService.renameCluster(clusterId, name)
    }

    fun createCluster() {
        val res = clustersService.createCluster()
        if (res.isFailure) {
            appScope.launch {
                val error =
                    res.exceptionOrNull()?.message
                        ?: res.exceptionOrNull()?.javaClass?.simpleName
                        ?: getString(Res.string.error_unknown)
                ToastBannerManager.show(
                    ToastBannerType.ERROR,
                    getString(Res.string.clusters_error_create_failed, error),
                )
            }
        }
    }

    private fun deleteCluster(cluster: ClusterSummaryDto) {
        val res = clustersService.deleteCluster(cluster.id)
        if (res.isFailure) {
            appScope.launch {
                val cause = res.exceptionOrNull()
                if (cause is IllegalStateException &&
                    cause.message == "Cannot delete cluster with associated servers"
                ) {
                    ToastBannerManager.show(
                        ToastBannerType.ERROR,
                        getString(Res.string.clusters_error_delete_has_servers),
                    )
                } else {
                    val error =
                        cause?.message
                            ?: cause?.javaClass?.simpleName
                            ?: getString(Res.string.error_unknown)
                    ToastBannerManager.show(
                        ToastBannerType.ERROR,
                        getString(Res.string.clusters_error_delete_failed, error),
                    )
                }
            }
        }
    }

    fun onDeleteClusterClicked(cluster: ClusterSummaryDto) {
        _model.update { it.copy(isDeleteClusterDialogOpen = cluster) }
    }

    fun onDeletionDialogConfirmed() {
        val target = model.value.isDeleteClusterDialogOpen ?: return
        deleteCluster(target)
        _model.update { it.copy(isDeleteClusterDialogOpen = null) }
    }

    fun onDeletionDialogDismissed() {
        _model.update { it.copy(isDeleteClusterDialogOpen = null) }
    }
}
