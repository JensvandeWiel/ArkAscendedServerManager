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
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import kotlin.uuid.ExperimentalUuidApi

class ClustersComponent(
    componentContext: ComponentContext,
) : ComponentContext by componentContext,
    KoinComponent {
    private val logger = KotlinLogging.logger {}
    private val clustersService: ClustersApi by inject()
    private val serversService: ServersService by inject()
    private val serverInfoService: ServerInfoService by inject()
    private val settingsService: SettingsApi by inject()
    private val powerCoordinator: PowerCoordinator by inject()
    private val appScope: CoroutineScope by inject()
    private val _model: MutableValue<ClustersModel> = MutableValue(ClustersModel())
    val model: Value<ClustersModel> get() = _model

    val clusters = clustersService.clusters
    val servers = serversService.servers

    /** Where cluster data is kept: ARK gets the manager's data path. */
    val dataPath: String get() =
        settingsService.settings.value
            ?.dataPath
            .orEmpty()

    init {
        clustersService.loadClusters()
    }

    fun getPowerState(server: Server): StateFlow<PowerState> = powerCoordinator.getPowerState(server)

    fun select(clusterId: String) = _model.update { it.copy(selected = clusterId) }

    fun onNewClicked() = _model.update { it.copy(naming = ClusterNaming()) }

    fun onRenameClicked(cluster: ClusterSummaryDto) = _model.update { it.copy(naming = ClusterNaming(cluster)) }

    fun onNamingDismissed() = _model.update { it.copy(naming = null) }

    fun onNamed(name: String) {
        val naming = _model.value.naming ?: return
        onNamingDismissed()
        val cluster = naming.cluster
        if (cluster != null) {
            clustersService.renameCluster(cluster.id, name)
        } else {
            createCluster(name)
        }
    }

    private fun createCluster(name: String) {
        clustersService
            .createCluster()
            .onSuccess {
                clustersService.renameCluster(it.id, name)
                select(it.id)
            }.onFailure { cause -> showError(cause) { Res.string.clusters_error_create_failed to it } }
    }

    fun addServer(
        cluster: ClusterSummaryDto,
        server: Server,
    ) {
        val found = clustersService.findCluster(cluster.id) ?: return
        val administration = server.settings.administration.copy(clusterId = cluster.id, clusterDirOverride = dataPath)
        move(server.copy(cluster = found, settings = server.settings.copy(administration = administration)))
    }

    fun removeServer(server: Server) {
        val administration = server.settings.administration.copy(clusterId = null, clusterDirOverride = null)
        move(server.copy(cluster = null, settings = server.settings.copy(administration = administration)))
    }

    private fun move(server: Server) {
        if (serversService.updateServer(server).isFailure) return
        clustersService.loadClusters()
        serverInfoService.createStartupScript(server).onFailure {
            logger.error(it) { "Failed to create startup script for ${server.profileName} (${server.id})" }
            ToastBannerManager.show(ToastBannerType.ERROR, "${server.profileName}: ${it.message}")
        }
    }

    fun copy(text: String) {
        runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
            .onFailure { logger.warn(it) { "Failed to copy to the clipboard" } }
    }

    fun openDataPath() {
        runCatching { Desktop.getDesktop().open(File(dataPath)) }
            .onFailure { logger.warn(it) { "Failed to open $dataPath" } }
    }

    fun onDeleteClusterClicked(cluster: ClusterSummaryDto) {
        _model.update { it.copy(isDeleteClusterDialogOpen = cluster) }
    }

    fun onDeletionDialogConfirmed() {
        val target = model.value.isDeleteClusterDialogOpen ?: return
        clustersService.deleteCluster(target.id).onFailure { cause ->
            if (cause is IllegalStateException && cause.message == "Cannot delete cluster with associated servers") {
                appScope.launch {
                    ToastBannerManager.show(
                        ToastBannerType.ERROR,
                        getString(Res.string.clusters_error_delete_has_servers),
                    )
                }
            } else {
                showError(cause) { Res.string.clusters_error_delete_failed to it }
            }
        }
        onDeletionDialogDismissed()
    }

    fun onDeletionDialogDismissed() {
        _model.update { it.copy(isDeleteClusterDialogOpen = null) }
    }

    private fun showError(
        cause: Throwable,
        message: (String) -> Pair<org.jetbrains.compose.resources.StringResource, String>,
    ) {
        appScope.launch {
            val error = cause.message ?: cause.javaClass.simpleName ?: getString(Res.string.error_unknown)
            val (resource, argument) = message(error)
            ToastBannerManager.show(ToastBannerType.ERROR, getString(resource, argument))
        }
    }
}
