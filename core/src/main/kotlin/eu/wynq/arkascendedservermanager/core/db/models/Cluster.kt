@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.models

import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.ServerEntity
import eu.wynq.arkascendedservermanager.core.db.models.ServersTable
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.dao.UuidEntity
import org.jetbrains.exposed.v1.dao.UuidEntityClass
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object ClustersTable : UuidTable("clusters") {
    val name = varchar("name", 255)
}

class ClusterEntity(
    id: EntityID<Uuid>,
) : UuidEntity(id) {
    companion object : UuidEntityClass<ClusterEntity>(ClustersTable)

    var name by ClustersTable.name
    val servers by ServerEntity optionalReferrersOn ServersTable.cluster
}

fun ClusterEntity.toCluster(includeServers: Boolean = true) =
    Cluster(
        id = id.value,
        name = name,
        servers = if (includeServers) servers.map { it.toServer() } else emptyList(),
    )

fun Cluster.applyTo(entity: ClusterEntity) {
    entity.name = name
}
