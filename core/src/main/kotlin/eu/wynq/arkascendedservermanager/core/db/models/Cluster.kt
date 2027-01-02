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
    val gameId = varchar("game_id", 255)
    val folder = varchar("folder", 255).nullable()
}

class ClusterEntity(
    id: EntityID<Uuid>,
) : UuidEntity(id) {
    companion object : UuidEntityClass<ClusterEntity>(ClustersTable)

    var name by ClustersTable.name
    var gameId by ClustersTable.gameId
    var folder by ClustersTable.folder
    val servers by ServerEntity optionalReferrersOn ServersTable.cluster
}

fun ClusterEntity.toCluster(includeServers: Boolean = true) =
    Cluster(
        id = id.value,
        name = name,
        servers = if (includeServers) servers.map { it.toServer() } else emptyList(),
        gameId = gameId,
        folder = folder,
        directory = folder ?: SettingsEntity.all().firstOrNull()?.data_path,
    )

fun Cluster.applyTo(entity: ClusterEntity) {
    entity.name = name
    entity.gameId = gameId
    entity.folder = folder
}
