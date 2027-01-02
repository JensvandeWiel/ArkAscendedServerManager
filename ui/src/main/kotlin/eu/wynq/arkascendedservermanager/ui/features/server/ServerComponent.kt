@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_failed
import arkascendedservermanager.ui.generated.resources.console_partly_failed
import arkascendedservermanager.ui.generated.resources.console_sent
import arkascendedservermanager.ui.generated.resources.console_sent_all
import arkascendedservermanager.ui.generated.resources.server_save_startup_script_failed
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.update
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.rotaros.rui.terminal.LogBuffer
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.HostCapacity
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.LogTailPort
import eu.wynq.arkascendedservermanager.appapi.MetricsCoordinator
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.UpdateStatus
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatLog
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.support.sameMajorMinorPatch
import eu.wynq.arkascendedservermanager.ui.features.clusters.SharedOperations
import eu.wynq.arkascendedservermanager.ui.features.clusters.overriddenSettings
import eu.wynq.arkascendedservermanager.ui.features.clusters.settingId
import eu.wynq.arkascendedservermanager.ui.features.clusters.shareFrom
import eu.wynq.arkascendedservermanager.ui.features.console.CommandOutcome
import eu.wynq.arkascendedservermanager.ui.features.console.ConsoleController
import eu.wynq.arkascendedservermanager.ui.features.root.UnsavedChanges
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.z4kn4fein.semver.Version
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.awt.Desktop
import java.io.File
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

enum class ServerDetailsTab {
    INFO,
    GENERAL,
    PROFILE,
    MANAGEMENT,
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
    private val appScope: CoroutineScope by inject()
    private val serversService: ServersService by inject()
    private val installCoordinator: InstallCoordinator by inject()
    private val powerCoordinator: PowerCoordinator by inject()
    private val clustersService: ClustersApi by inject()
    private val settingsService: SettingsApi by inject()
    private val serverInfoService: ServerInfoService by inject()
    private val actionPolicy: ServerActionPolicy by inject()
    private val logTailPort: LogTailPort by inject()
    private val metricsCoordinator: MetricsCoordinator by inject()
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

    val installStatus: StateFlow<InstallProgressSnapshot> = installCoordinator.getProgress(serverId)
    private val _model = MutableValue(ServerModel())
    val model: Value<ServerModel> get() = _model
    val error: StateFlow<String?> = serversService.error
    val clusters = clustersService.clusters
    val servers = serversService.servers
    private val _selectedTab = MutableValue(ServerDetailsTab.INFO)
    val selectedTab: Value<ServerDetailsTab> get() = _selectedTab
    private var _serverPowerState: StateFlow<PowerState> = MutableStateFlow(PowerState.Unknown)
    val serverPowerState: StateFlow<PowerState> get() = _serverPowerState

    /** The server log as it comes in; the buffer drops its own oldest lines. */
    val log = LogBuffer()
    private var logJob: Job? = null

    init {
        lifecycle.doOnDestroy {
            logJob?.cancel()
            logJob = null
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
                refreshInstallationInfo(loadedServer)
                bindPowerState(loadedServer)
                if (loadedServer.asaApi) {
                    startLogWatching(loadedServer)
                }
            }.onFailure {
                logger.warn(it) { "Server missing during component init: $serverId" }
            }
    }

    val capacity: HostCapacity get() = metricsCoordinator.capacity

    fun metrics(server: Server): StateFlow<List<MetricsSample>> = metricsCoordinator.history(server)

    fun canStartServer(
        server: Server,
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean =
        actionPolicy.canStartServer(
            server = server,
            powerState = powerState,
            installStatus = installStatus,
            isInstalled = _model.value.isInstalled,
            apiIsInstalled = _model.value.apiIsInstalled,
            isOverseerInstalled = _model.value.isOverseerInstalled,
            overseerVersion = _model.value.overseerVersion,
            currentAppVersion = AppBuildInfo.version,
        )

    fun canStopServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = actionPolicy.canStopServer(powerState, installStatus)

    fun canKillServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = actionPolicy.canKillServer(powerState, installStatus)

    fun canUpdateOrInstallServer(
        powerState: PowerState,
        installStatus: InstallProgressSnapshot,
    ): Boolean = actionPolicy.canUpdateOrInstallServer(powerState, installStatus)

    fun onDeletionDialogDismissed() {
        _model.update { it.copy(deleteDialogOpen = false) }
    }

    private val sharedOperations by lazy { SharedOperations(clustersService, serversService, serverInfoService) }

    fun clusterShared(): SharedSettings? =
        _model.value.server
            ?.cluster
            ?.let { sharedOperations.shared(it.id.toString()) }

    /** The shared settings the edited server would newly override. */
    fun newOverrides(): List<ServerChange> {
        val shared = clusterShared()
        val edited = _model.value.server
        val saved = _model.value.initialServer
        // Joining or leaving a cluster is not an edit of its settings.
        val comparable = edited != null && saved != null && saved.cluster?.id == edited.cluster?.id
        return if (shared == null || !comparable) {
            emptyList()
        } else {
            val before = overriddenSettings(checkNotNull(saved), shared).map { it.settingId }.toSet()
            overriddenSettings(checkNotNull(edited), shared).filterNot { it.settingId in before }
        }
    }

    /** Saves, and makes the edited values of [changes] the cluster's. */
    fun saveForCluster(changes: List<ServerChange>) {
        val shared = clusterShared() ?: return
        val edited = _model.value.server
        saveServer()
        val cluster = edited?.cluster
        if (cluster != null && !_model.value.isDirty()) {
            val ids = changes.map { it.settingId }.toSet()
            sharedOperations.share(cluster.id.toString(), shareFrom(shared, edited, ids))
        }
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
            logJob?.cancel()
            logJob = null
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

    fun startInstall() {
        _model.value.server?.let(installCoordinator::startInstall)
    }

    fun selectTab(tab: ServerDetailsTab) {
        _selectedTab.value = tab
    }

    fun selectInfoTab() = selectTab(ServerDetailsTab.INFO)

    fun selectGeneralTab() = selectTab(ServerDetailsTab.GENERAL)

    fun selectManagementTab() = selectTab(ServerDetailsTab.MANAGEMENT)

    fun selectConfigEditorTab() = selectTab(ServerDetailsTab.CONFIG_EDITOR)

    fun selectEnvironmentTab() = selectTab(ServerDetailsTab.ENVIRONMENT)

    fun selectRulesTab() = selectTab(ServerDetailsTab.RULES)

    fun selectProfileTab() = selectTab(ServerDetailsTab.PROFILE)

    fun selectPlayerTab() = selectTab(ServerDetailsTab.PLAYER)

    fun selectDinoSettingsTab() = selectTab(ServerDetailsTab.DINO_SETTINGS)

    fun selectTablesTab() = selectTab(ServerDetailsTab.TABLES)

    fun selectChatAndHudTab() = selectTab(ServerDetailsTab.CHAT_AND_HUD)

    fun selectStructuresAndItemsTab() = selectTab(ServerDetailsTab.STRUCTURES_AND_ITEMS)

    fun selectAdminAndSecurityTab() = selectTab(ServerDetailsTab.ADMIN_AND_SECURITY)

    fun selectAdvancedAndLaunchTab() = selectTab(ServerDetailsTab.ADVANCED_AND_LAUNCH)

    // runCatching around suspend calls must not swallow cancellation.
    private fun Throwable.rethrowIfCancellation() {
        if (this is CancellationException) throw this
    }

    suspend fun checkUpdateAvailable() {
        val server = _model.value.server ?: return

        val gameUpdateResult = serverInfoService.canUpdateGame(server, settingsService.settings.value?.steamcmdPath)
        val gameUpdateStatus =
            if (gameUpdateResult.isFailure) {
                gameUpdateResult.exceptionOrNull()?.rethrowIfCancellation()
                logger.error(gameUpdateResult.exceptionOrNull()) {
                    "Failed to check for update for ${server.profileName} (${server.id})"
                }
                UpdateStatus.Unknown
            } else {
                if (gameUpdateResult.getOrNull() == true) UpdateStatus.Available else UpdateStatus.UpToDate
            }

        val apiUpdateStatus =
            if (server.asaApi && _model.value.apiIsInstalled == true) {
                runCatching {
                    val currentApiVersion =
                        serverInfoService.getCurrentApiVersion(server)
                            ?: return@runCatching UpdateStatus.Unknown
                    val latestApiVersion = serverInfoService.getLatestApiVersion().getOrThrow()
                    if (currentApiVersion == latestApiVersion) UpdateStatus.UpToDate else UpdateStatus.Available
                }.getOrElse {
                    it.rethrowIfCancellation()
                    logger.error(it) { "Failed to check API update for ${server.profileName} (${server.id})" }
                    UpdateStatus.Unknown
                }
            } else {
                UpdateStatus.Unknown
            }

        val overseerUpdateStatus =
            if (server.asaApi && _model.value.isOverseerInstalled == true) {
                runCatching {
                    val currentOverseerVersion =
                        serverInfoService.getCurrentOverseerVersion(server)
                            ?: return@runCatching UpdateStatus.Unknown
                    val appVersion = Version.parse(AppBuildInfo.version)
                    if (currentOverseerVersion.sameMajorMinorPatch(
                            appVersion,
                        )
                    ) {
                        UpdateStatus.UpToDate
                    } else {
                        UpdateStatus.Available
                    }
                }.getOrElse {
                    it.rethrowIfCancellation()
                    logger.error(it) { "Failed to check Overseer update for ${server.profileName} (${server.id})" }
                    UpdateStatus.Unknown
                }
            } else {
                UpdateStatus.Unknown
            }

        _model.update { state ->
            if (state.server == null) {
                state
            } else {
                state.copy(
                    hasUpdateAvailable = gameUpdateStatus,
                    apiUpdateStatus = apiUpdateStatus,
                    overseerUpdateStatus = overseerUpdateStatus,
                )
            }
        }
    }

    fun saveServer() {
        _model.value.server?.let { currentServer ->
            val saveResult = serversService.updateServer(currentServer)
            if (saveResult.isFailure) return

            if (currentServer.cluster != _model.value.initialServer?.cluster) {
                logger.info {
                    "Server ${currentServer.profileName} (${currentServer.id}) cluster changed, refreshing cluster list"
                }
                clustersService.loadClusters()
            }

            // Stay dirty when the script cannot be written, so Save can be retried.
            serverInfoService.createStartupScript(currentServer).onFailure { throwable ->
                logger.error(throwable) {
                    "Failed to create startup script for ${currentServer.profileName} (${currentServer.id})"
                }
                showStartupScriptError(currentServer.profileName, throwable.message.orEmpty())
                return
            }

            _model.update { state -> state.copy(initialServer = currentServer, drafts = emptyMap()) }
            refreshInstallationInfo(currentServer)
            bindPowerState(currentServer)
            if (currentServer.asaApi) {
                startLogWatching(currentServer)
            } else {
                logJob?.cancel()
                logJob = null
                log.clear()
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

    private fun showStartupScriptError(
        profileName: String,
        reason: String,
    ) {
        appScope.launch {
            val text = getString(Res.string.server_save_startup_script_failed, profileName, reason)
            withContext(Dispatchers.Main) {
                ToastBannerManager.show(type = ToastBannerType.ERROR, text = text, timeoutMillis = null)
            }
        }
    }

    fun appliedConfig(server: Server): StateFlow<Server?> = powerCoordinator.appliedConfig(server)

    // The files on disk hold what is saved, so that is what starts.
    fun startServer() {
        _model.value.initialServer?.let(powerCoordinator::startServer)
    }

    fun stopServer() {
        _model.value.server?.let(powerCoordinator::stopServer)
    }

    fun killServer() {
        _model.value.server?.let(powerCoordinator::killServer)
    }

    fun refreshInstallationInfo() {
        _model.value.initialServer?.let { refreshInstallationInfo(it) }
    }

    fun refreshInfo() =
        appScope.launch {
            refreshInstallationInfo()
            checkUpdateAvailable()
        }

    private fun refreshInstallationInfo(server: Server) {
        if (_model.value.initialServer != server) return

        appScope.launch {
            try {
                _model.update { state ->
                    if (state.initialServer == server) {
                        state.copy(
                            isInstalled = null,
                            version = null,
                            apiVersion = null,
                            apiIsInstalled = null,
                            isOverseerInstalled = null,
                            overseerVersion = null,
                            hasUpdateAvailable = UpdateStatus.Unknown,
                            apiUpdateStatus = UpdateStatus.Unknown,
                            overseerUpdateStatus = UpdateStatus.Unknown,
                        )
                    } else {
                        state
                    }
                }

                val info =
                    withContext(Dispatchers.IO) {
                        serverInfoService.readInstallationInfo(server)
                    }

                _model.update { state ->
                    if (state.initialServer == server) {
                        state.copy(
                            isInstalled = info.isInstalled,
                            version = info.version,
                            apiIsInstalled = info.apiIsInstalled,
                            apiVersion = info.apiVersion,
                            isOverseerInstalled = info.overseerIsInstalled,
                            overseerVersion = info.overseerVersion,
                        )
                    } else {
                        state
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                logger.error(t) { "Failed to refresh installation info for ${server.profileName} (${server.id})" }
            }
        }
    }

    fun openServerDir(): Result<Unit> =
        runCatching {
            val location =
                model.value.server?.installationLocation
                    ?: return Result.failure(IllegalStateException("Server not loaded"))
            Desktop.getDesktop().open(File(location))
        }

    fun updateServer(closure: (server: Server) -> Server) {
        _model.update { state ->
            state.server?.let { state.copy(server = closure(it)) } ?: state
        }
    }

    fun updateServerSettings(closure: (server: Settings) -> Settings) {
        _model.update { state ->
            state.server?.let { state.copy(server = it.copy(settings = closure(it.settings))) } ?: state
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

    private fun bindPowerState(server: Server) {
        _serverPowerState = powerCoordinator.getPowerState(server)
    }

    private fun startLogWatching(server: Server) {
        logJob?.cancel()
        logJob =
            appScope.launch {
                try {
                    // The watcher sends the file from its start.
                    log.clear()
                    logger.info { "Starting log watcher for ${server.profileName} (${server.id})" }
                    logTailPort.tailServerLog(server).collect { line ->
                        log.append(line)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    logger.error(t) { "Log watcher failed for ${server.profileName} (${server.id}): ${t.message}" }
                }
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

    fun clearLogs() = log.clear()
}
