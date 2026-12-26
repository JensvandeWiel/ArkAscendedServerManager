@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

interface ClustersService {
    val clusters: StateFlow<Map<Uuid, Cluster>>
    val error: StateFlow<String?>

    fun loadClusters()

    fun reloadClusters()

    fun createCluster(): Result<Cluster>

    fun getCluster(clusterId: Uuid): Result<Cluster>

    fun deleteCluster(cluster: Cluster): Result<Unit>

    fun updateCluster(cluster: Cluster): Result<Unit>
}

class ClustersServiceImpl(
    private val repository: ClusterRepositoryPort = ExposedClusterRepositoryPort(),
    private val eventBus: DomainEventBus = DomainEventBus(),
    loadOnInit: Boolean = true,
) : ClustersService {
    private val logger = KotlinLogging.logger {}
    private val _clusters = MutableStateFlow<Map<Uuid, Cluster>>(emptyMap())
    override val clusters: StateFlow<Map<Uuid, Cluster>> = _clusters.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    init {
        if (loadOnInit) {
            loadClusters()
        }
    }

    override fun loadClusters() {
        repository
            .getClusters()
            .onSuccess { list ->
                _clusters.value = list.associateBy { it.id }
                _error.value = null
                logger.debug {
                    "Loaded ${list.size} clusters: ${list.joinToString { "${it.name}(${it.servers.size})" }}"
                }
            }.onFailure { cause ->
                logger.error(cause) { "Failed to load clusters" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ClusterOperationFailed("load", null, cause.message))
            }
    }

    override fun reloadClusters() {
        loadClusters()
    }

    override fun createCluster(): Result<Cluster> =
        repository
            .createCluster()
            .onSuccess { cluster ->
                _clusters.value = _clusters.value + (cluster.id to cluster)
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to create cluster" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ClusterOperationFailed("create", null, cause.message))
            }

    override fun getCluster(clusterId: Uuid): Result<Cluster> {
        clusters.value[clusterId]?.let { return Result.success(it) }
        logger.warn { "Cluster not found: $clusterId" }
        return Result.failure(NoSuchElementException("Cluster not found: $clusterId"))
    }

    override fun deleteCluster(cluster: Cluster): Result<Unit> =
        repository
            .deleteCluster(cluster)
            .onSuccess {
                _clusters.value = _clusters.value - cluster.id
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to delete cluster ${cluster.name} (${cluster.id})" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ClusterOperationFailed("delete", cluster.id.toString(), cause.message))
            }

    override fun updateCluster(cluster: Cluster): Result<Unit> =
        repository
            .saveCluster(cluster)
            .onSuccess {
                _clusters.value = _clusters.value + (cluster.id to cluster)
                _error.value = null
            }.onFailure { cause ->
                logger.error(cause) { "Failed to save cluster ${cluster.name} (${cluster.id})" }
                _error.value = cause.message
                eventBus.emit(DomainEvent.ClusterOperationFailed("update", cluster.id.toString(), cause.message))
            }
}
