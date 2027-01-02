@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.repositories

import com.oblac.nomen.Nomen
import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.db.models.ClusterEntity
import eu.wynq.arkascendedservermanager.core.db.models.ServerEntity
import eu.wynq.arkascendedservermanager.core.db.models.applyTo
import eu.wynq.arkascendedservermanager.core.db.models.toServer
import eu.wynq.arkascendedservermanager.core.files.getGameFromInstall
import eu.wynq.arkascendedservermanager.core.files.getGusFromInstall
import eu.wynq.arkascendedservermanager.core.files.saveGameToInstall
import eu.wynq.arkascendedservermanager.core.files.saveGusToInstall
import eu.wynq.arkascendedservermanager.core.managers.InstallManager
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.dao.with
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.nio.file.Path
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object ServersRepository : ServerStore {
    private val logger = KotlinLogging.logger {}

    override fun createServer(new: NewServer): Result<Server> {
        val snakeCaseName =
            Nomen
                .est()
                .adjective()
                .color()
                .get()
        val name =
            new.name
                ?: snakeCaseName
                    .split('_')
                    .joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }

        val dataPath =
            SettingsRepository.getDataPath().getOrElse {
                return Result.failure(it)
            }

        val installLocation =
            Path
                .of(new.installationLocation ?: Path.of(dataPath, "servers", snakeCaseName).toString())
                .normalize()
                .toString()
        val defaults = Settings.createForNewServer()
        val withMap =
            new.map?.let { defaults.copy(administration = defaults.administration.copy(map = it)) } ?: defaults

        return runCatching {
            val newSettings = withFreePorts(withMap)
            val created =
                transaction {
                    ServerEntity
                        .new {
                            profile_name = name
                            settings = newSettings
                            installation_location = installLocation
                            asa_api = false
                            game_user_settings = GameUserSettings.createForNewServer(name)
                            game = Game.createForNewServer()
                        }.toServer()
                }
            try {
                created.saveGusToInstall().getOrThrow()
                created.saveGameToInstall().getOrThrow()
                InstallManager.createStartupScript(created).getOrThrow()
            } catch (e: Exception) {
                runCatching {
                    transaction { ServerEntity.findById(created.id)?.delete() }
                }.onFailure { rollbackError -> e.addSuppressed(rollbackError) }
                throw e
            }
            created
        }
    }

    override fun importServer(path: String): Result<Server> =
        runCatching {
            val installPath = Path.of(path).normalize()
            require(installPath.toFile().exists()) { "Server installation path does not exist" }
            val candidate = candidateFromInstall(installPath)

            transaction {
                ServerEntity
                    .new {
                        profile_name = candidate.profileName
                        settings = candidate.settings
                        installation_location = candidate.installationLocation
                        asa_api = candidate.asaApi
                        game_user_settings = candidate.gameUserSettings
                        game = candidate.game
                        cluster = candidate.cluster?.let { ClusterEntity.findById(it.id) }
                    }.toServer()
            }
        }

    fun getServer(serverId: Uuid): Result<Server> =
        runCatching {
            transaction {
                val entity =
                    ServerEntity.findById(serverId)
                        ?: throw NoSuchElementException("Server not found: $serverId")
                entity.toServer()
            }
        }

    override fun getServers(): Result<List<Server>> =
        runCatching {
            // Phase 1: snapshot DB rows inside a short, I/O-free transaction.
            val dbServers =
                transaction {
                    ServerEntity.all().with(ServerEntity::cluster).map { it.toServer() }
                }

            // Phase 2: perform disk INI sync outside the DB transaction.
            // A broken install keeps its database row and must not hide the other servers.
            val synced =
                dbServers.map { server ->
                    runCatching { syncFromInstall(server) }
                        .map { it to (it != server) }
                        .getOrElse { cause ->
                            logger.error(cause) {
                                "Failed to sync INI files for ${server.profileName} (${server.id}); " +
                                    "using the stored configuration"
                            }
                            server to false
                        }
                }

            // Phase 3: persist only changed rows in a short transaction.
            val changed = synced.filter { it.second }.map { it.first }
            if (changed.isNotEmpty()) {
                transaction {
                    changed.forEach { updated ->
                        ServerEntity.findById(updated.id)?.let { entity ->
                            updated.applyTo(entity)
                        }
                    }
                }
            }

            synced.map { it.first }
        }

    private fun syncFromInstall(server: Server): Server {
        val installGus = server.getGusFromInstall().getOrThrow()
        val installGame = server.getGameFromInstall().getOrThrow()
        var updatedServer = server
        if (installGus != null) {
            updatedServer =
                updatedServer.copy(
                    gameUserSettings = installGus.migrateLegacyMods(updatedServer.settings.administration.mods),
                )
        } else {
            server.saveGusToInstall().getOrThrow()
        }
        if (installGame != null) {
            updatedServer = updatedServer.copy(game = installGame)
        } else {
            server.saveGameToInstall().getOrThrow()
        }
        return updatedServer
    }

    override fun saveServer(server: Server): Result<Unit> =
        runCatching {
            // The script goes first: when it cannot be written, nothing else has changed yet.
            InstallManager.createStartupScript(server).getOrThrow()
            server.saveGusToInstall().getOrThrow()
            server.saveGameToInstall().getOrThrow()
            transaction {
                ServerEntity.findById(server.id)?.let { entity ->
                    server.applyTo(entity)
                } ?: throw NoSuchElementException("Server not found: ${server.id}")
            }
        }

    override fun deleteServer(server: Server): Result<Unit> =
        runCatching {
            transaction {
                ServerEntity.findById(server.id)?.delete()
            }
        }

    override fun cloneServer(server: Server): Result<Server> =
        runCatching {
            val newProfileName = "${server.profileName} - Clone"
            val newInstallationLocation = "${server.installationLocation}_clone"

            val newSettings = withFreePorts(server.settings)

            val newServer =
                transaction {
                    ServerEntity
                        .new {
                            profile_name = newProfileName
                            installation_location = newInstallationLocation
                            asa_api = server.asaApi
                            settings = newSettings
                            game_user_settings =
                                server.gameUserSettings.copy(
                                    sessionSettings =
                                        server.gameUserSettings.sessionSettings.copy(
                                            sessionName = newProfileName,
                                        ),
                                )
                            game = server.game
                            cluster = server.cluster?.let { ClusterEntity.findById(it.id) }
                        }.toServer()
                }

            try {
                newServer.saveGusToInstall().getOrThrow()
                newServer.saveGameToInstall().getOrThrow()
                InstallManager.createStartupScript(newServer).getOrThrow()
            } catch (e: Exception) {
                runCatching {
                    transaction { ServerEntity.findById(newServer.id)?.delete() }
                }.onFailure { rollbackError -> e.addSuppressed(rollbackError) }
                throw e
            }
            newServer
        }
}
