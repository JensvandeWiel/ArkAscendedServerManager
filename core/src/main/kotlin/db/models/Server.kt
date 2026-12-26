@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.models

import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.ClusterEntity
import eu.wynq.arkascendedservermanager.core.db.models.ClustersTable
import eu.wynq.arkascendedservermanager.core.ini.Game
import eu.wynq.arkascendedservermanager.core.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.core.server.Settings
import eu.wynq.arkascendedservermanager.core.support.Constants
import eu.wynq.arkascendedservermanager.core.support.isValidPath
import io.ktor.http.quote
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.dao.UuidEntity
import org.jetbrains.exposed.v1.dao.UuidEntityClass
import org.jetbrains.exposed.v1.json.json
import serialization.IniSerializer
import java.nio.file.Path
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

data class Server(
    val id: Uuid,
    val profileName: String,
    val installationLocation: String,
    val asaApi: Boolean = false,
    val settings: Settings,
    val gameUserSettings: GameUserSettings,
    val game: Game,
    val cluster: Cluster? = null,
) {
    companion object {
        fun fromEntity(entity: ServerEntity): Server =
            Server(
                id = entity.id.value,
                profileName = entity.profile_name,
                installationLocation = entity.installation_location,
                settings = entity.settings,
                asaApi = entity.asa_api,
                gameUserSettings = entity.game_user_settings,
                game = entity.game,
                cluster = entity.cluster?.let { Cluster.fromEntity(it, includeServers = false) },
            )

        fun applyToEntity(
            server: Server,
            entity: ServerEntity,
        ) {
            entity.profile_name = server.profileName
            entity.settings = server.settings
            entity.installation_location = server.installationLocation
            entity.asa_api = server.asaApi
            entity.game_user_settings = server.gameUserSettings
            entity.game = server.game
            entity.cluster = server.cluster?.let { ClusterEntity.findById(it.id) }
        }
    }

    fun validate() =
        validateProfileName() &&
            settings.validate() &&
            validateInstallationLocation() &&
            gameUserSettings.validate() &&
            game.validate()

    fun validateProfileName() = profileName.isNotBlank()

    fun validateInstallationLocation() = isValidPath(installationLocation)

    fun makeStartupScriptString(): String {
        val executableName = if (asaApi) Constants.OVERSEER_EXECUTABLE_NAME else Constants.SERVER_EXECUTABLE_NAME
        val sb = StringBuilder()
        sb.append("start ")
        sb.append("$profileName (Managed by Ark Ascended Server Manager)".quote())
        sb.append(" ")
        sb.append(
            Path
                .of(
                    installationLocation,
                    Constants.SERVER_BINARY_PATH,
                    executableName,
                ).toAbsolutePath()
                .toString()
                .quote(),
        )
        sb.append(" ")
        val arguments = settings.toStartupScriptArguments().toMutableList()
        // Keep the INI list and the launch-line list identical. ActiveMods is the
        // source of truth; -mods is always emitted so both ASA routes agree.
        val mods = gameUserSettings.serverSettings.activeMods
        arguments.add("-mods=${mods.joinToString(",")}")
        sb.append(arguments.joinToString(" "))
        return sb.toString()
    }

    fun getGusFromInstall(): Result<GameUserSettings?> =
        runCatching {
            val path = Path.of(installationLocation, Constants.GAME_USER_SETTINGS_PATH)
            if (path.toFile().exists()) {
                val text = path.toFile().readText()
                IniSerializer.deserialize<GameUserSettings>(text)
            } else {
                null
            }
        }

    fun getGameFromInstall(): Result<Game?> =
        runCatching {
            val path = Path.of(installationLocation, Constants.GAME_PATH)
            if (path.toFile().exists()) {
                IniSerializer.deserialize<Game>(path.toFile().readText())
            } else {
                null
            }
        }

    fun getSettingsFromInstall(): Result<Settings?> =
        runCatching {
            val path = Path.of(installationLocation, Constants.STARTUP_SCRIPT_PATH)
            if (path.toFile().exists()) {
                Settings.fromStartupScriptString(path.toFile().readText())
            } else {
                null
            }
        }

    fun saveGusToInstall(): Result<Unit> =
        runCatching {
            val iniContent = IniSerializer.serialize(gameUserSettings)
            val path = Path.of(installationLocation, Constants.GAME_USER_SETTINGS_PATH)
            if (!path.parent.toFile().exists()) {
                path.parent.toFile().mkdirs()
            }
            path.toFile().writeText(iniContent)
        }

    fun saveGameToInstall(): Result<Unit> =
        runCatching {
            val iniContent = IniSerializer.serialize(game)
            val path = Path.of(installationLocation, Constants.GAME_PATH)
            if (!path.parent.toFile().exists()) {
                path.parent.toFile().mkdirs()
            }
            path.toFile().writeText(iniContent)
        }
}
