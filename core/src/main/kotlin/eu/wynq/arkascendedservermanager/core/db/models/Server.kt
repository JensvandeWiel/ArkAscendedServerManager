@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.models

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.db.models.ClusterEntity
import eu.wynq.arkascendedservermanager.core.db.models.ClustersTable
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.dao.UuidEntity
import org.jetbrains.exposed.v1.dao.UuidEntityClass
import org.jetbrains.exposed.v1.json.json
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val serverDbJson =
    Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

object ServersTable : UuidTable("servers") {
    val profile_name = varchar("profile_name", 255)
    val installation_location = varchar("installation_location", 255)
    val asa_api = bool("asa_api").default(false)
    val settings = json<Settings>("settings", serverDbJson)
    val game_user_settings = json<GameUserSettings>("game_user_settings", serverDbJson)
    val game = json<Game>("game", serverDbJson)
    val cluster = optReference("cluster", ClustersTable)
}

// Property names mirror SQL column names in Flyway migrations.
@Suppress("ktlint:standard:property-naming")
class ServerEntity(
    id: EntityID<Uuid>,
) : UuidEntity(id) {
    companion object : UuidEntityClass<ServerEntity>(ServersTable)

    var profile_name by ServersTable.profile_name
    var installation_location by ServersTable.installation_location
    var asa_api by ServersTable.asa_api
    var settings by ServersTable.settings
    var game_user_settings by ServersTable.game_user_settings
    var game by ServersTable.game
    var cluster by ClusterEntity optionalReferencedOn ServersTable.cluster
}

fun ServerEntity.toServer(): Server =
    Server(
        id = id.value,
        profileName = profile_name,
        installationLocation = installation_location,
        settings = settings,
        asaApi = asa_api,
        gameUserSettings = game_user_settings,
        game = game,
        cluster = cluster?.toCluster(includeServers = false),
    )

fun Server.applyTo(entity: ServerEntity) {
    entity.profile_name = profileName
    entity.settings = settings
    entity.installation_location = installationLocation
    entity.asa_api = asaApi
    entity.game_user_settings = gameUserSettings
    entity.game = game
    entity.cluster = cluster?.let { ClusterEntity.findById(it.id) }
}
