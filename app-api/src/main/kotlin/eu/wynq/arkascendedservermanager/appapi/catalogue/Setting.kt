@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.catalogue

import annotations.IniProperty
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.MessageOfTheDay
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.SessionSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.reflect.KProperty1
import kotlin.reflect.full.findAnnotation
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val GAME_INI = "Game.ini"
private const val USER_INI = "GameUserSettings.ini"

private val defaultServer by lazy {
    Server(
        id = Uuid.NIL,
        profileName = "",
        installationLocation = "",
        settings = Settings(),
        gameUserSettings = GameUserSettings(),
        game = Game(),
    )
}

/** One value of a server's configuration: where it lives and how to read and change it. */
class Setting<V>(
    val property: KProperty1<*, V>,
    /** The INI file it is written to; null for what goes on the launch line or stays with the manager. */
    val file: String?,
    /** Its INI key, or for the others its path in the stored server. */
    val key: String,
    val get: (Server) -> V,
    val set: (Server, V) -> Server,
) {
    val default: V get() = get(defaultServer)

    fun isChanged(server: Server): Boolean = get(server) != default
}

private fun iniKey(property: KProperty1<*, *>): String =
    property.findAnnotation<IniProperty>()?.name?.ifEmpty { null } ?: property.name

fun <V> serverSetting(
    property: KProperty1<ServerSettings, V>,
    change: ServerSettings.(V) -> ServerSettings,
) = Setting(
    property,
    USER_INI,
    iniKey(property),
    { property.get(it.gameUserSettings.serverSettings) },
    { server, value ->
        val gus = server.gameUserSettings
        server.copy(gameUserSettings = gus.copy(serverSettings = gus.serverSettings.change(value)))
    },
)

fun <V> sessionSetting(
    property: KProperty1<SessionSettings, V>,
    change: SessionSettings.(V) -> SessionSettings,
) = Setting(
    property,
    USER_INI,
    iniKey(property),
    { property.get(it.gameUserSettings.sessionSettings) },
    { server, value ->
        val gus = server.gameUserSettings
        server.copy(gameUserSettings = gus.copy(sessionSettings = gus.sessionSettings.change(value)))
    },
)

fun <V> gameSetting(
    property: KProperty1<ShooterGameMode, V>,
    change: ShooterGameMode.(V) -> ShooterGameMode,
) = Setting(
    property,
    GAME_INI,
    iniKey(property),
    { property.get(it.game.shooterGameMode) },
    { server, value ->
        server.copy(game = server.game.copy(shooterGameMode = server.game.shooterGameMode.change(value)))
    },
)

fun <V> administrationSetting(
    property: KProperty1<Administration, V>,
    change: Administration.(V) -> Administration,
) = Setting(
    property,
    null,
    "settings.administration.${property.name}",
    { property.get(it.settings.administration) },
    { server, value ->
        server.copy(settings = server.settings.copy(administration = server.settings.administration.change(value)))
    },
)

fun <V> optionSetting(
    property: KProperty1<Options, V>,
    change: Options.(V) -> Options,
) = Setting(
    property,
    null,
    "settings.options.${property.name}",
    { property.get(it.settings.options) },
    { server, value ->
        server.copy(settings = server.settings.copy(options = server.settings.options.change(value)))
    },
)

fun <V> messageSetting(
    property: KProperty1<MessageOfTheDay, V>,
    change: MessageOfTheDay.(V) -> MessageOfTheDay,
) = Setting(
    property,
    USER_INI,
    iniKey(property),
    { property.get(it.gameUserSettings.messageOfTheDay) },
    { server, value ->
        val gus = server.gameUserSettings
        server.copy(gameUserSettings = gus.copy(messageOfTheDay = gus.messageOfTheDay.change(value)))
    },
)
