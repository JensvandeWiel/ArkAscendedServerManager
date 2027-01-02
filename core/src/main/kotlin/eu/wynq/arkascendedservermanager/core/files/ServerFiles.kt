package eu.wynq.arkascendedservermanager.core.files

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.support.Constants
import io.ktor.http.quote
import kotlinx.serialization.json.Json
import serialization.IniSerializer
import java.nio.file.Path

fun Server.makeStartupScriptString(): String {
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
    val arguments = launchSettings().toStartupScriptArguments().toMutableList()
    // Keep the INI list and the launch-line list identical. ActiveMods is the
    // source of truth; -mods is always emitted so both ASA routes agree.
    val mods = gameUserSettings.serverSettings.activeMods
    arguments.add("-mods=${mods.joinToString(",")}")
    sb.append(arguments.joinToString(" "))
    return sb.toString()
}

/** A cluster member is started with its cluster's id and folder, whatever it had of its own. */
private fun Server.launchSettings(): Settings {
    val cluster = cluster ?: return settings
    return settings.copy(
        administration =
            settings.administration.copy(clusterId = cluster.gameId, clusterDirOverride = cluster.directory),
    )
}

private val appliedJson =
    Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

private fun Server.appliedConfigPath() = Path.of(installationLocation, "ShooterGame", "Saved", "aasm-applied.json")

/** What the server was last started with, or null when the manager did not start it. */
fun Server.readAppliedConfig(): Result<Server?> =
    runCatching {
        val file = appliedConfigPath().toFile()
        if (file.exists()) appliedJson.decodeFromString(Server.serializer(), file.readText()) else null
    }

fun Server.saveAppliedConfig(): Result<Unit> =
    runCatching {
        val path = appliedConfigPath()
        path.parent.toFile().mkdirs()
        path.toFile().writeText(appliedJson.encodeToString(Server.serializer(), this))
    }

fun Server.getGusFromInstall(): Result<GameUserSettings?> =
    runCatching {
        val path = Path.of(installationLocation, Constants.GAME_USER_SETTINGS_PATH)
        if (path.toFile().exists()) {
            val text = path.toFile().readText()
            IniSerializer.deserialize<GameUserSettings>(text)
        } else {
            null
        }
    }

fun Server.getGameFromInstall(): Result<Game?> =
    runCatching {
        val path = Path.of(installationLocation, Constants.GAME_PATH)
        if (path.toFile().exists()) {
            IniSerializer.deserialize<Game>(path.toFile().readText())
        } else {
            null
        }
    }

fun Server.getSettingsFromInstall(): Result<Settings?> =
    runCatching {
        val path = Path.of(installationLocation, Constants.STARTUP_SCRIPT_PATH)
        if (path.toFile().exists()) {
            Settings.fromStartupScriptString(path.toFile().readText())
        } else {
            null
        }
    }

fun Server.saveGusToInstall(): Result<Unit> =
    runCatching {
        val iniContent = IniSerializer.serialize(gameUserSettings)
        val path = Path.of(installationLocation, Constants.GAME_USER_SETTINGS_PATH)
        if (!path.parent.toFile().exists()) {
            path.parent.toFile().mkdirs()
        }
        path.toFile().writeText(iniContent)
    }

fun Server.saveGameToInstall(): Result<Unit> =
    runCatching {
        val iniContent = IniSerializer.serialize(game)
        val path = Path.of(installationLocation, Constants.GAME_PATH)
        if (!path.parent.toFile().exists()) {
            path.parent.toFile().mkdirs()
        }
        path.toFile().writeText(iniContent)
    }
