@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.isValidGameClusterId
import eu.wynq.arkascendedservermanager.core.db.repositories.ClusterStore
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.ExperimentalUuidApi

class ClustersServiceImpl(
    private val repository: ClusterStore,
    private val eventBus: DomainEventBus = DomainEventBus(),
    loadOnInit: Boolean = true,
    private val onClusterDeleted: (String) -> Unit = {},
) : ClustersApi {
    private val logger = KotlinLogging.logger {}
    private var domain: Map<String, Cluster> = emptyMap()
    private val _clusters = MutableStateFlow<Map<String, ClusterSummaryDto>>(emptyMap())
    override val clusters: StateFlow<Map<String, ClusterSummaryDto>> = _clusters.asStateFlow()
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
                publish(list.associateBy { it.id.toString() })
                logger.debug {
                    "Loaded ${list.size} clusters: ${list.joinToString { "${it.name}(${it.servers.size})" }}"
                }
            }.onFailure { cause -> fail("load", null, cause) }
    }

    override fun createCluster(): Result<ClusterSummaryDto> =
        repository
            .createCluster()
            .onSuccess { publish(domain + (it.id.toString() to it)) }
            .onFailure { fail("create", null, it) }
            .map { it.toSummaryDto() }

    override fun findCluster(clusterId: String): Cluster? = domain[clusterId]

    override fun renameCluster(
        clusterId: String,
        name: String,
    ): Result<Unit> =
        withCluster(clusterId, "update") { cluster ->
            val renamed = cluster.copy(name = name)
            repository.saveCluster(renamed).onSuccess { publish(domain + (clusterId to renamed)) }
        }

    override fun deleteCluster(clusterId: String): Result<Unit> =
        withCluster(clusterId, "delete") { cluster ->
            repository.deleteCluster(cluster).onSuccess {
                publish(domain - clusterId)
                onClusterDeleted(clusterId)
            }
        }

    override fun updateCluster(
        clusterId: String,
        gameId: String,
        folder: String?,
    ): Result<Unit> =
        withCluster(clusterId, "update") { cluster ->
            if (!isValidGameClusterId(gameId) || domain.values.any { it.id != cluster.id && it.gameId == gameId }) {
                Result.failure(IllegalArgumentException("The cluster ID is not usable or already taken: $gameId"))
            } else {
                // Read again, as the folder in effect depends on the data path.
                repository.saveCluster(cluster.copy(gameId = gameId, folder = folder)).onSuccess { loadClusters() }
            }
        }

    override fun sharedSettings(clusterId: String): SharedSettings? {
        val cluster = findCluster(clusterId) ?: return null
        return repository.getShared(cluster.id).onFailure { fail("read", clusterId, it) }.getOrNull()
    }

    override fun saveSharedSettings(
        clusterId: String,
        shared: SharedSettings,
    ): Result<Unit> = withCluster(clusterId, "update") { repository.saveShared(it.id, shared) }

    private fun withCluster(
        clusterId: String,
        operation: String,
        action: (Cluster) -> Result<Unit>,
    ): Result<Unit> {
        val result =
            findCluster(clusterId)?.let(action)
                ?: Result.failure(NoSuchElementException("Cluster not found: $clusterId"))
        return result.onFailure { fail(operation, clusterId, it) }
    }

    private fun publish(updated: Map<String, Cluster>) {
        domain = updated
        _clusters.value = updated.mapValues { it.value.toSummaryDto() }
        _error.value = null
    }

    private fun fail(
        operation: String,
        clusterId: String?,
        cause: Throwable,
    ) {
        logger.error(cause) { "Failed to $operation cluster ${clusterId.orEmpty()}" }
        _error.value = cause.message
        eventBus.emit(DomainEvent.ClusterOperationFailed(operation, clusterId, cause.message))
    }
}
