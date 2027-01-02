package eu.wynq.arkascendedservermanager.core.db.models

import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass
import org.jetbrains.exposed.v1.json.json

private val sharedJson =
    Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

object SettingsTable : IntIdTable("settings") {
    val data_path = varchar("data_path", 255).default("C:\\aasm")
    val steamcmd_path = varchar("steamcmd_path", 255).default("C:\\steamcmd")
    val shared = json<SharedSettings>("shared", sharedJson).nullable()
}

// Property names mirror SQL column names in Flyway migrations.
@Suppress("ktlint:standard:property-naming")
class SettingsEntity(
    id: EntityID<Int>,
) : IntEntity(id) {
    companion object : IntEntityClass<SettingsEntity>(SettingsTable)

    var data_path by SettingsTable.data_path
    var steamcmd_path by SettingsTable.steamcmd_path
    var shared by SettingsTable.shared
}

data class Settings(
    val dataPath: String = "C:\\aasm",
    val steamcmdPath: String = "C:\\steamcmd",
) {
    companion object {
        fun fromEntity(entity: SettingsEntity) =
            Settings(
                dataPath = entity.data_path,
                steamcmdPath = entity.steamcmd_path,
            )
    }
}
