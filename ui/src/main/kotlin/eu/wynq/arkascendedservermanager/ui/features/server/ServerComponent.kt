@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_failed
import arkascendedservermanager.ui.generated.resources.console_partly_failed
import arkascendedservermanager.ui.generated.resources.console_sent
import arkascendedservermanager.ui.generated.resources.console_sent_all
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.LogTailPort
import eu.wynq.arkascendedservermanager.appapi.MetricsCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.changes.ServerChange
import eu.wynq.arkascendedservermanager.appapi.changes.newOverrides
import eu.wynq.arkascendedservermanager.appapi.changes.revertChange
import eu.wynq.arkascendedservermanager.appapi.changes.settingId
import eu.wynq.arkascendedservermanager.appapi.changes.shareFrom
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedConfiguration
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatLog
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.ui.features.console.CommandOutcome
import eu.wynq.arkascendedservermanager.ui.features.console.ConsoleController
import eu.wynq.arkascendedservermanager.ui.features.root.UnsavedChanges
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

enum class ServerDetailsTab {
    INFO,
    GENERAL,
    PROFILE,
    AUTOMATION,
    BACKUPS,
    ENVIRONMENT,
    RULES,
    PLAYER,
    DINO_SETTINGS,
    TABLES,
    STRUCTURES_AND_ITEMS,
    ADMIN_AND_SECURITY,
    ADVANCED_AND_LAUNCH,
    CHAT_AND_HUD,
    CONFIG_EDITOR,
    CONSOLE,
    MAP_AND_MODS,
    TRANSFERS,
}

class ServerComponent(
    componentContext: ComponentContext,
    private val onServerDeleted: (uuid: Uuid) -> Unit,
    private val serverId: Uuid,
    private val onShowServers: () -> Unit = {},
    private val onShowServer: (Uuid) -> Unit = {},
) : ComponentContext by componentContext,
    KoinComponent {
    private val logger = KotlinLogging.logger {}
    private val logTailPort: LogTailPort by inject()
    private val metricsCoordinator: MetricsCoordinator by inject()
    private val powerCoordinator: PowerCoordinator by inject()
    private val actionPolicy: ServerActionPolicy by inject()
    private val serverInfoService: ServerInfoService by inject()
    private val installCoordinator: InstallCoordinator by inject()
    private val settingsService: SettingsApi by inject()
    private val appScope: CoroutineScope by inject()
    private val serversService: ServersService by inject()
    private val clustersService: ClustersApi by inject()
    private val rconService: RconService by inject()
    private val playerDirectory: PlayerDirectory by inject()
    private val chatLog: ChatLog by inject()
    private val catalogApi: CatalogApi by inject()
    private val accessLists: AccessLists by inject()

    val console by lazy {
        ConsoleController(
            rcon = rconService,
            directory = playerDirectory,
            chatLog = chatLog,
            catalog = catalogApi,
            access = accessLists,
            scope = appScope,
            server = { _model.value.initialServer },
            allServers = {
                serversService.servers.value.values
                    .toList()
            },
            report = ::reportCommand,
        )
    }

    private val _model = MutableValue(ServerModel())
    val model: Value<ServerModel> get() = _model
    val error: StateFlow<String?> = serversService.error
    val clusters = clustersService.clusters
    val servers = serversService.servers
    private val _selectedTab = MutableValue(ServerDetailsTab.INFO)
    val selectedTab: Value<ServerDetailsTab> get() = _selectedTab

    val logs by lazy { ServerLogs(appScope, logTailPort) }
    val power by lazy { ServerPower(_model, powerCoordinator, actionPolicy, metricsCoordinator) }
    val installation by lazy {
        ServerInstallation(
            serverId,
            _model,
            appScope,
            installCoordinator,
            serverInfoService,
            settingsService,
            actionPolicy,
        )
    }

    init {
        lifecycle.doOnDestroy {
            logs.stop()
        }

        // Another page can change this server, such as by moving it into a cluster.
        val follow =
            appScope.launch {
                serversService.servers.map { it[serverId] }.distinctUntilChanged().collect { stored ->
                    _model.update { state ->
                        if (stored != null && !state.isDirty() && state.initialServer != null) {
                            state.copy(server = stored, initialServer = stored)
                        } else {
                            state
                        }
                    }
                }
            }
        lifecycle.doOnDestroy { follow.cancel() }

        serversService
            .getServer(serverId)
            .onSuccess { loadedServer ->
                _model.update { it.copy(server = loadedServer, initialServer = loadedServer) }
                installation.refresh(loadedServer)
                power.bind(loadedServer)
                if (loadedServer.asaApi) {
                    logs.watch(loadedServer)
                }
            }.onFailure {
                logger.warn(it) { "Server missing during component init: $serverId" }
            }
    }

    fun onDeletionDialogDismissed() {
        _model.update { it.copy(deleteDialogOpen = false) }
    }

    private val sharedConfiguration: SharedConfiguration by inject()

    fun clusterShared(): SharedSettings? = _model.value.server?.let(sharedConfiguration::effective)

    /** The shared settings the edited server would newly override. */
    fun newOverrides(): List<ServerChange> {
        val shared = clusterShared()
        val saved = _model.value.initialServer
        val edited = _model.value.server
        if (shared == null || saved == null || edited == null) return emptyList()
        return newOverrides(saved, edited, shared)
    }

    /** Bumped when a shared value changes, so that the marks are read again. */
    var sharedRevision by mutableStateOf(0)
        private set

    /** The scope whose shared value [change] differs from: the cluster where it shares the setting. */
    fun sharedBy(change: ServerChange): Scope {
        val cluster =
            _model.value.server
                ?.cluster
                ?.let { Scope.Cluster(it.id.toString()) }
        val clusterShares = cluster != null && change.settingId in sharedConfiguration.shared(cluster)?.keys.orEmpty()
        return if (cluster != null && clusterShares) cluster else Scope.Manager
    }

    /** Saves, and makes the edited values of [changes] the shared ones, each where it is shared. */
    fun saveShared(changes: List<ServerChange>) {
        val edited = _model.value.server ?: return
        val targets = changes.groupBy(::sharedBy)
        saveServer()
        if (_model.value.isDirty()) return
        targets.forEach { (scope, owned) ->
            val ids = owned.map { it.settingId }.toSet()
            sharedConfiguration.share(scope, shareFrom(sharedConfiguration.shared(scope), edited, ids))
        }
        sharedRevision++
    }

    fun updateServerCluster(selected: ClusterSummaryDto?) {
        val cluster = selected?.let { clustersService.findCluster(it.id) }
        updateServer { it.copy(cluster = cluster) }
        updateServerAdministrationSettings { it.copy(clusterId = null, clusterDirOverride = null) }
    }

    fun onDeletionDialogConfirmed() {
        _model.update { it.copy(deleteDialogOpen = false) }
        val currentServer =
            model.value.server ?: run {
                logger.warn { "Delete confirmed without loaded server: $serverId" }
                return
            }
        serversService.deleteServer(currentServer).onSuccess {
            logs.stop()
            onServerDeleted(serverId)
        }
    }

    val unsaved: UnsavedChanges =
        object : UnsavedChanges {
            override val unsavedTitle: String get() =
                _model.value.initialServer
                    ?.profileName
                    .orEmpty()
            override val canSaveChanges: Boolean get() = _model.value.canSave()

            override fun hasUnsavedChanges() = _model.value.isDirty()

            override fun saveChanges() = saveServer()

            override fun discardChanges() = this@ServerComponent.discardChanges()
        }

    fun discardChanges() {
        _model.update { it.copy(server = it.initialServer, drafts = emptyMap()) }
    }

    fun showServers() = onShowServers()

    fun showServer(id: Uuid) = onShowServer(id)

    fun cloneServer() {
        _model.value.initialServer?.let { server ->
            serversService.cloneServer(server).onSuccess {
                logger.info { "Cloned server: ${server.profileName} (${server.id})" }
                onShowServers()
            }
        }
    }

    fun openDeleteDialog() {
        _model.update { it.copy(deleteDialogOpen = true) }
    }

    fun selectTab(tab: ServerDetailsTab) {
        _selectedTab.value = tab
    }

    fun selectGeneralTab() = selectTab(ServerDetailsTab.GENERAL)

    fun saveServer() {
        _model.value.server?.let { currentServer ->
            if (serversService.updateServer(currentServer).isFailure) return

            if (currentServer.cluster != _model.value.initialServer?.cluster) {
                logger.info {
                    "Server ${currentServer.profileName} (${currentServer.id}) cluster changed, refreshing cluster list"
                }
                clustersService.loadClusters()
            }

            _model.update { state -> state.copy(initialServer = currentServer, drafts = emptyMap()) }
            installation.refresh(currentServer)
            power.bind(currentServer)
            if (currentServer.asaApi) {
                logs.watch(currentServer)
            } else {
                logs.stop()
                logs.clear()
            }
        }
    }

    private suspend fun reportCommand(outcome: CommandOutcome) {
        val (type, text) =
            when {
                outcome.failed.isEmpty() && outcome.total == 1 ->
                    ToastBannerType.SUCCESS to getString(Res.string.console_sent, outcome.action)
                outcome.failed.isEmpty() ->
                    ToastBannerType.SUCCESS to getString(Res.string.console_sent_all, outcome.action, outcome.total)
                outcome.total == 1 ->
                    ToastBannerType.ERROR to
                        getString(Res.string.console_failed, outcome.action, outcome.reason.orEmpty())
                else ->
                    ToastBannerType.WARNING to
                        getString(Res.string.console_partly_failed, outcome.action, outcome.failed.joinToString())
            }
        withContext(Dispatchers.Main) {
            ToastBannerManager.show(type = type, text = text)
        }
    }

    fun updateServer(closure: (server: Server) -> Server) {
        _model.update { state ->
            state.server?.let { state.copy(server = closure(it)) } ?: state
        }
    }

    fun updateServerAdministrationSettings(closure: (administration: Administration) -> Administration) {
        _model.update { state ->
            state.server?.let {
                state.copy(
                    server =
                        it.copy(
                            settings =
                                it.settings.copy(
                                    administration = closure(it.settings.administration),
                                ),
                        ),
                )
            } ?: state
        }
    }

    fun updateServerOptions(closure: (options: Options) -> Options) {
        _model.update { state ->
            state.server?.let {
                state.copy(
                    server =
                        it.copy(
                            settings =
                                it.settings.copy(
                                    options = closure(it.settings.options),
                                ),
                        ),
                )
            } ?: state
        }
    }

    fun updateServerGameUserSettings(closure: (server: GameUserSettings) -> GameUserSettings) {
        _model.update { state ->
            state.server?.let { state.copy(server = it.copy(gameUserSettings = closure(it.gameUserSettings))) } ?: state
        }
    }

    fun updateServerGame(closure: (game: Game) -> Game) {
        _model.update { state ->
            state.server?.let { state.copy(server = it.copy(game = closure(it.game))) } ?: state
        }
    }

    /** Puts the one value of [change] back to what is saved. */
    fun revert(change: ServerChange) {
        _model.update { state ->
            val saved = state.initialServer
            val current = state.server
            if (saved == null || current == null) {
                state
            } else {
                state.copy(server = revertChange(saved, current, change))
            }
        }
    }

    fun editIni(
        file: IniFile,
        text: String,
    ) {
        _model.update { it.withIni(file, text) }
    }
}
