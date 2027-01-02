@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db.repositories

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.model.isValidGameClusterId
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.server.tokenizeStartupString
import eu.wynq.arkascendedservermanager.appapi.server.withFreePorts
import eu.wynq.arkascendedservermanager.core.db.models.ClusterEntity
import eu.wynq.arkascendedservermanager.core.db.models.ClustersTable
import eu.wynq.arkascendedservermanager.core.db.models.ServerEntity
import eu.wynq.arkascendedservermanager.core.db.models.SettingsEntity
import eu.wynq.arkascendedservermanager.core.db.models.toCluster
import eu.wynq.arkascendedservermanager.core.files.getGameFromInstall
import eu.wynq.arkascendedservermanager.core.files.getGusFromInstall
import eu.wynq.arkascendedservermanager.core.files.getSettingsFromInstall
import eu.wynq.arkascendedservermanager.core.files.saveGameToInstall
import eu.wynq.arkascendedservermanager.core.files.saveGusToInstall
import eu.wynq.arkascendedservermanager.core.managers.InstallManager
import eu.wynq.arkascendedservermanager.core.support.Constants
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.nio.file.Path
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// Everything is read and written before the database row is made, so a failed import leaves no orphan behind.
internal fun candidateFromInstall(installPath: Path): Server {
    val name =
        requireNotNull(installPath.fileName?.toString()) { "Server installation path has no directory name" }
    val blank =
        Server(
            id = Uuid.random(),
            profileName = name,
            installationLocation = installPath.toString(),
            asaApi = false,
            settings = Settings.createForNewServer(),
            gameUserSettings = GameUserSettings.createForNewServer(name),
            game = Game.createForNewServer(),
        )

    val existingGus = blank.getGusFromInstall().getOrThrow()
    val existingGame = blank.getGameFromInstall().getOrThrow()
    val existingSettings = blank.getSettingsFromInstall().getOrThrow()
    val startupScript = installPath.resolve(Constants.STARTUP_SCRIPT_PATH).toFile()
    val legacyMods = existingSettings?.administration?.mods.orEmpty()

    // An install that already says its ports keeps them; clashes are shown in the app.
    val candidate =
        blank
            .copy(
                asaApi = startupScript.exists() && launchesAsaApi(startupScript.readText()),
                gameUserSettings = existingGus?.migrateLegacyMods(legacyMods) ?: blank.gameUserSettings,
                game = existingGame ?: blank.game,
                settings = existingSettings ?: withFreePorts(blank.settings),
            ).inAdoptedCluster()

    // Write any missing config files and startup script before persisting.
    if (existingGus == null) candidate.saveGusToInstall().getOrThrow()
    if (existingGame == null) candidate.saveGameToInstall().getOrThrow()
    InstallManager.createStartupScript(candidate).getOrThrow()
    return candidate
}

private fun Server.inAdoptedCluster(): Server {
    val adopted = adoptCluster(settings.administration) ?: return this
    val own = settings.administration.copy(clusterId = null, clusterDirOverride = null)
    return copy(cluster = adopted, settings = settings.copy(administration = own))
}

/** The cluster an imported launch line names, made when the manager does not have it yet. */
private fun adoptCluster(administration: Administration): Cluster? {
    val gameId = administration.clusterId?.takeIf(::isValidGameClusterId) ?: return null
    return transaction {
        val known = ClusterEntity.find { ClustersTable.gameId eq gameId }.firstOrNull()
        val dataPath = SettingsEntity.all().firstOrNull()?.data_path
        val entity =
            known ?: ClusterEntity.new {
                name = gameId
                this.gameId = gameId
                folder = administration.clusterDirOverride?.takeUnless { it.equals(dataPath, ignoreCase = true) }
            }
        entity.toCluster(includeServers = false)
    }
}

internal fun withFreePorts(settings: Settings): Settings {
    val taken = transaction { ServerEntity.all().map { it.settings.administration } }
    return settings.copy(administration = settings.administration.withFreePorts(taken))
}

// Matches the launched executable only, so a profile name or folder containing "Overseer" is ignored.
private fun launchesAsaApi(startupScript: String): Boolean =
    tokenizeStartupString(startupScript).any { token ->
        val fileName = token.substringAfterLast('\\').substringAfterLast('/')
        fileName.equals(Constants.OVERSEER_EXECUTABLE_NAME, ignoreCase = true) ||
            fileName.equals(Constants.ASA_API_EXECUTABLE_NAME, ignoreCase = true)
    }
