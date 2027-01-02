@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.copy

import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiSchemaDto
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.ui.features.server.GAME
import eu.wynq.arkascendedservermanager.ui.features.server.ServerChange
import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import eu.wynq.arkascendedservermanager.ui.features.server.USER
import eu.wynq.arkascendedservermanager.ui.features.server.humanize
import eu.wynq.arkascendedservermanager.ui.features.server.iniValues
import eu.wynq.arkascendedservermanager.ui.features.server.revertChange
import eu.wynq.arkascendedservermanager.ui.features.server.serverChanges
import eu.wynq.arkascendedservermanager.ui.features.server.shownOn
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val ADMINISTRATION = "settings.administration."
private const val OPTIONS = "settings.options."
private const val LAUNCH_FILE = "LaunchArgs"

/** What belongs to one server only, or is managed elsewhere. */
private val neverCopied =
    listOf(
        "id",
        "profileName",
        "installationLocation",
        "asaApi",
        "cluster",
        "${ADMINISTRATION}clusterId",
        "${ADMINISTRATION}clusterDirOverride",
        "${ADMINISTRATION}mods",
    )

/** Copied only when asked for: servers on one machine cannot share most of these. */
private val identityProfileKeys =
    listOf(
        "map",
        "serverPort",
        "queryPort",
        "rconPort",
        "serverPassword",
        "adminPassword",
        "serverIp",
        "ip",
        "altSaveDirectoryName",
    ).map { ADMINISTRATION + it } + listOf(OPTIONS + "multiHome", OPTIONS + "nitradoQueryPort")

private val identityIniNames =
    setOf(
        "SessionName",
        "MultiHome",
        "ServerPassword",
        "ServerAdminPassword",
        "SpectatorPassword",
        "RCONPort",
        "Port",
        "QueryPort",
    )

/** Client graphics sections that ARK writes into the file by itself. */
private val graphicsSections =
    listOf(
        "[ScalabilityGroups]",
        "[/Script/Engine.",
        "[/Script/ShooterGame.ShooterGameUserSettings]",
    )

/** One setting that differs between the source and at least one target. */
data class CopyItem(
    val id: String,
    /** Null for what no page of the settings shows. */
    val tab: ServerDetailsTab?,
    val label: String,
    val identity: Boolean,
    val inverted: Boolean,
    /** By target; a target without an entry already has the source's value. */
    val changes: Map<Uuid, ServerChange>,
)

fun copyItems(
    source: Server,
    targets: List<Server>,
    schema: ServerConfigUiSchemaDto,
): List<CopyItem> {
    val fields =
        schema.tabs.flatMap { tab ->
            tab.sections.flatMap { section -> (listOfNotNull(section.toggle) + section.fields).map { tab.id to it } }
        }
    val custom = (targets + source).flatMap { customKeys(it) }.toSet()
    return targets
        .flatMap { target ->
            serverChanges(target, source).filter { it.isCopyable() }.map { target.id to it }
        }.groupBy { (_, change) -> "${change.file.orEmpty()}|${change.key}" }
        .map { (id, found) ->
            val change = found.first().second
            val match = fields.firstOrNull { (_, field) -> field.writes(change) }
            val field = match?.second
            val isCustom = id in custom
            CopyItem(
                id = id,
                tab =
                    ServerDetailsTab.CONFIG_EDITOR.takeIf { isCustom }
                        ?: match?.let { ServerDetailsTab.valueOf(it.first).shownOn }
                        ?: change.fallbackTab(),
                label = if (isCustom) change.key else field?.label?.takeUnless { '%' in it } ?: humanize(change.name),
                identity = change.isIdentity(),
                inverted = field?.invertValue == true,
                changes = found.toMap(),
            )
        }
}

/** The ids of the INI keys this app does not know, such as a mod's, which it keeps as they are. */
private fun customKeys(server: Server): List<String> {
    val user = server.gameUserSettings
    val game = server.game
    return added(
        USER,
        ConfigCodec.serializeGameUserSettings(user),
        ConfigCodec.serializeGameUserSettings(user.copy(ignoredKeys = GameUserSettings().ignoredKeys)),
    ) +
        added(
            GAME,
            ConfigCodec.serializeGame(game),
            ConfigCodec.serializeGame(game.copy(ignoredKeys = Game().ignoredKeys)),
        )
}

private fun added(
    file: String,
    all: String,
    known: String,
): List<String> = (iniValues(all).keys - iniValues(known).keys).map { "$file|$it" }

/** [target] with the chosen [items] as [source] has them; repeated keys, such as table rows, are replaced. */
fun applyCopy(
    source: Server,
    target: Server,
    items: List<CopyItem>,
): Server {
    val changes = items.mapNotNull { it.changes[target.id] }
    return changes.fold(target) { server, change -> revertChange(source, server, change) }
}

internal fun ServerChange.isCopyable(): Boolean =
    if (file == null) {
        key !in neverCopied
    } else {
        graphicsSections.none { key.startsWith(it) }
    }

internal fun ServerChange.isIdentity(): Boolean =
    if (file == null) key in identityProfileKeys else file != GAME && name in identityIniNames

internal fun OptionUiFieldDto.writes(change: ServerChange): Boolean =
    if (change.file == null) {
        this.file == LAUNCH_FILE && change.key == "settings.${section.lowercase()}.${this.field}"
    } else {
        this.file == change.file && this.key == change.name
    }

/** Where the sections built by hand, which the schema does not list, show their values. */
private val handBuilt: Map<String, ServerDetailsTab> =
    mapOf(
        ServerDetailsTab.GENERAL to
            "sessionName multiHome autoSavePeriodMinutes rconServerGameLogBuffer rconEnabled rconPort serverPort " +
            "queryPort kickIdlePlayersPeriod customDynamicConfigUrl customLiveTuningUrl slots culture activeEvent " +
            "disableCustomCosmetics easterColors enableIdlePlayerKick forceRespawnDinos noBattlEye noDinos " +
            "useDynamicConfig useEventColors",
        ServerDetailsTab.ADMIN_AND_SECURITY to "serverPassword adminPassword serverAdminPassword spectatorPassword",
        ServerDetailsTab.MAP_AND_MODS to "map difficultyOffset activeMods activeMapMod",
        ServerDetailsTab.TRANSFERS to
            "maxTributeDinos maxTributeItems minimumDinoReuploadInterval noTransferFromFiltering",
    ).flatMap { (tab, names) -> names.split(' ').map { it.lowercase() to tab } }.toMap()

internal fun ServerChange.fallbackTab(): ServerDetailsTab? {
    val written = if (file == null) key.substringAfterLast('.') else name
    return when {
        file == GAME -> ServerDetailsTab.TABLES
        key.startsWith("[MessageOfTheDay]") -> ServerDetailsTab.GENERAL
        else ->
            handBuilt[written.lowercase()]
                ?: ServerDetailsTab.TRANSFERS.takeIf { listOf("Download", "Upload", "Tribute").any { it in written } }
                ?: ServerDetailsTab.ADVANCED_AND_LAUNCH.takeIf { file == null }
    }
}
