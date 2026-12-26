@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.repositories

import com.oblac.nomen.Nomen
import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.ClusterEntity
import org.jetbrains.exposed.v1.dao.load
import org.jetbrains.exposed.v1.dao.with
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object ClustersRepository {
    fun createCluster(): Result<Cluster> =
        runCatching {
            val name =
                Nomen
                    .est()
                    .adjective()
                    .color()
                    .get()

            transaction {
                Cluster.fromEntity(
                    ClusterEntity.new {
                        this.name = name
                    },
                )
            }
        }

    fun getCluster(clusterId: Uuid): Result<Cluster> =
        runCatching {
            transaction {
                val entity =
                    ClusterEntity.findById(clusterId)
                        ?: throw NoSuchElementException("Cluster not found: $clusterId")
                Cluster.fromEntity(entity.load(ClusterEntity::servers))
            }
        }

    fun getClusters(): Result<List<Cluster>> =
        runCatching {
            transaction {
                ClusterEntity.all().with(ClusterEntity::servers).map(Cluster::fromEntity)
            }
        }

    fun deleteCluster(cluster: Cluster): Result<Unit> =
        runCatching {
            if (cluster.servers.isNotEmpty()) {
                throw IllegalStateException("Cannot delete cluster with associated servers")
            }

            transaction {
                ClusterEntity.findById(cluster.id)?.delete()
            }
        }

    fun saveCluster(cluster: Cluster): Result<Unit> =
        runCatching {
            transaction {
                ClusterEntity.findById(cluster.id)?.let { entity ->
                    Cluster.applyToEntity(cluster, entity)
                } ?: throw IllegalStateException("Cluster not found")
            }
        }
}
