@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.repositories

import com.oblac.nomen.Nomen
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.ClusterEntity
import eu.wynq.arkascendedservermanager.core.db.models.applyTo
import eu.wynq.arkascendedservermanager.core.db.models.toCluster
import org.jetbrains.exposed.v1.dao.load
import org.jetbrains.exposed.v1.dao.with
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object ClustersRepository : ClusterStore {
    override fun createCluster(): Result<Cluster> =
        runCatching {
            val name =
                Nomen
                    .est()
                    .adjective()
                    .color()
                    .get()

            transaction {
                val id = Uuid.random()
                ClusterEntity
                    .new(id) {
                        this.name = name
                        gameId = id.toString()
                    }.toCluster()
            }
        }

    fun getCluster(clusterId: Uuid): Result<Cluster> =
        runCatching {
            transaction {
                val entity =
                    ClusterEntity.findById(clusterId)
                        ?: throw NoSuchElementException("Cluster not found: $clusterId")
                entity.load(ClusterEntity::servers).toCluster()
            }
        }

    override fun getClusters(): Result<List<Cluster>> =
        runCatching {
            transaction {
                ClusterEntity.all().with(ClusterEntity::servers).map { it.toCluster() }
            }
        }

    override fun deleteCluster(cluster: Cluster): Result<Unit> =
        runCatching {
            if (cluster.servers.isNotEmpty()) {
                throw IllegalStateException("Cannot delete cluster with associated servers")
            }

            transaction {
                ClusterEntity.findById(cluster.id)?.delete()
            }
        }

    override fun getShared(clusterId: Uuid): Result<SharedSettings?> =
        runCatching {
            transaction { ClusterEntity.findById(clusterId)?.shared }
        }

    override fun saveShared(
        clusterId: Uuid,
        shared: SharedSettings,
    ): Result<Unit> =
        runCatching {
            transaction {
                val entity = ClusterEntity.findById(clusterId) ?: error("Cluster not found")
                entity.shared = shared
            }
        }

    override fun saveCluster(cluster: Cluster): Result<Unit> =
        runCatching {
            transaction {
                ClusterEntity.findById(cluster.id)?.let { entity ->
                    cluster.applyTo(entity)
                } ?: throw IllegalStateException("Cluster not found")
            }
        }
}
