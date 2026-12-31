@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.aasm
import arkascendedservermanager.ui.generated.resources.app_name
import arkascendedservermanager.ui.generated.resources.app_short_name
import arkascendedservermanager.ui.generated.resources.startup_step_checking_updates
import arkascendedservermanager.ui.generated.resources.startup_step_preparing
import com.arkivanov.decompose.extensions.compose.lifecycle.LifecycleController
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.window.jewel.JewelDecoratedWindow
import dev.nucleusframework.window.jewel.JewelTitleBar
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.LogTailPort
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiService
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appcore.AppBootstrap
import eu.wynq.arkascendedservermanager.appcore.ClustersServiceImpl
import eu.wynq.arkascendedservermanager.appcore.DomainEventBus
import eu.wynq.arkascendedservermanager.appcore.ExposedClusterRepositoryPort
import eu.wynq.arkascendedservermanager.appcore.ExposedServerRepositoryPort
import eu.wynq.arkascendedservermanager.appcore.ExposedSettingsRepositoryPort
import eu.wynq.arkascendedservermanager.appcore.FileLogTailPort
import eu.wynq.arkascendedservermanager.appcore.InstallCoordinatorImpl
import eu.wynq.arkascendedservermanager.appcore.PowerCoordinatorImpl
import eu.wynq.arkascendedservermanager.appcore.ResourceCatalogApi
import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import eu.wynq.arkascendedservermanager.appcore.ServerActionPolicyImpl
import eu.wynq.arkascendedservermanager.appcore.ServerInfoServiceImpl
import eu.wynq.arkascendedservermanager.appcore.ServersServiceImpl
import eu.wynq.arkascendedservermanager.appcore.SettingsServiceImpl
import eu.wynq.arkascendedservermanager.ui.features.root.RootComponent
import eu.wynq.arkascendedservermanager.ui.features.root.RootScreen
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannelStore
import eu.wynq.arkascendedservermanager.ui.notifications.DomainEventUiBridge
import eu.wynq.arkascendedservermanager.ui.startup.DownloadingUpdateDialog
import eu.wynq.arkascendedservermanager.ui.startup.StartupErrorDialog
import eu.wynq.arkascendedservermanager.ui.startup.StartupProgressDialog
import eu.wynq.arkascendedservermanager.ui.startup.StartupState
import eu.wynq.arkascendedservermanager.ui.startup.UpdateAvailableDialog
import eu.wynq.arkascendedservermanager.ui.startup.UpdaterModeOverride
import eu.wynq.arkascendedservermanager.ui.startup.buildUpdater
import eu.wynq.arkascendedservermanager.ui.startup.checkForUpdates
import eu.wynq.arkascendedservermanager.ui.startup.parseUpdaterModeOverride
import eu.wynq.arkascendedservermanager.ui.startup.runStartupSequence
import eu.wynq.arkascendedservermanager.ui.startup.startupLogger
import eu.wynq.arkascendedservermanager.ui.theme.ThemeUtils
import eu.wynq.arkascendedservermanager.ui.theme.ThemeUtils.buildComponentStyling
import eu.wynq.arkascendedservermanager.ui.theme.ThemeUtils.buildThemeDefinition
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.intui.standalone.theme.IntUiTheme
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.window.newFullscreenControls
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

val LocalAppWindow = staticCompositionLocalOf<ComposeWindow?> { null }

@Composable
private fun ApplicationScope.MainWindow(
    windowState: WindowState,
    rootComponent: RootComponent,
    exitApplication: () -> Unit,
) {
    JewelDecoratedWindow(
        state = windowState,
        onCloseRequest = { exitApplication() },
        title = stringResource(Res.string.app_short_name),
        icon = painterResource(Res.drawable.aasm),
    ) {
        CompositionLocalProvider(LocalAppWindow provides window) {
            Column(Modifier.fillMaxSize().background(JewelTheme.globalColors.panelBackground)) {
                JewelTitleBar(
                    Modifier.newFullscreenControls(),
                    gradientStartColor = ThemeUtils.titleBarGradientColor(),
                ) {
                    Row(
                        Modifier.align(Alignment.Start).padding(start = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painterResource(Res.drawable.aasm),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(stringResource(Res.string.app_name))
                    }
                }
                RootScreen(rootComponent)
            }
        }
    }
}

private suspend fun resolveInitialStartupState(
    lifecycle: LifecycleRegistry,
    updater: NucleusUpdater,
    updaterModeOverride: UpdaterModeOverride?,
    updateChannel: eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannel,
    onProgress: (StartupState.Starting) -> Unit,
): StartupState {
    onProgress(StartupState.Starting(step = Res.string.startup_step_checking_updates, percent = 10))
    return when (updaterModeOverride) {
        UpdaterModeOverride.AVAILABLE -> {
            startupLogger.info { "Using updater.mode=available (dev override)" }
            StartupState.UpdateAvailable(
                latestVersion = "test-${AppBuildInfo.version}",
                update = null,
                updater = updater,
            )
        }
        UpdaterModeOverride.NOT_AVAILABLE -> {
            startupLogger.info { "Using updater.mode=not-available (dev override)" }
            runStartupSequence(lifecycle, onProgress)
        }
        UpdaterModeOverride.ERROR -> {
            startupLogger.info { "Using updater.mode=error (dev override)" }
            startupLogger.warn { "Simulated updater error, continuing startup" }
            runStartupSequence(lifecycle, onProgress)
        }
        null -> {
            val check = withContext(Dispatchers.IO) { checkForUpdates(updateChannel) }
            when (val updateResult = check.result) {
                is UpdateResult.Available ->
                    StartupState.UpdateAvailable(
                        latestVersion = updateResult.info.version,
                        update = updateResult,
                        updater = check.updater,
                    )
                is UpdateResult.NotAvailable -> runStartupSequence(lifecycle, onProgress)
                is UpdateResult.Error -> {
                    startupLogger.warn(updateResult.exception) { "Update check failed, continuing startup" }
                    runStartupSequence(lifecycle, onProgress)
                }
            }
        }
    }
}

@Composable
private fun ApplicationScope.ReadyAppContent(
    lifecycle: LifecycleRegistry,
    windowState: WindowState,
    rootComponent: RootComponent,
    exitApplication: () -> Unit,
) {
    val eventBus = remember { DomainEventBus() }
    val appScope =
        remember {
            val handler =
                CoroutineExceptionHandler { _, throwable ->
                    startupLogger.error(throwable) { "Unhandled UI coroutine failure" }
                }
            CoroutineScope(SupervisorJob() + Dispatchers.Main + handler)
        }
    val powerCoordinator =
        remember(appScope, eventBus) {
            PowerCoordinatorImpl(appScope = appScope, eventBus = eventBus)
        }
    DisposableEffect(eventBus, appScope, powerCoordinator) {
        val bridgeJob = DomainEventUiBridge.bind(eventBus, appScope)
        onDispose {
            bridgeJob.cancel()
            powerCoordinator.shutdown()
            AppBootstrap.shutdown()
        }
    }
    val appModule =
        remember(appScope, eventBus, powerCoordinator) {
            buildAppModule(appScope, eventBus, powerCoordinator)
        }

    KoinApplication(configuration = koinConfiguration { modules(appModule) }) {
        LifecycleController(lifecycle, windowState)
        MainWindow(windowState = windowState, rootComponent = rootComponent, exitApplication = exitApplication)
    }
}

internal fun buildAppModule(
    appScope: CoroutineScope,
    eventBus: DomainEventBus,
    powerCoordinator: PowerCoordinator,
) = module {
    single { appScope }
    single { eventBus }
    single<PowerCoordinator> { powerCoordinator }
    single<ServersService> {
        ServersServiceImpl(
            repository = ExposedServerRepositoryPort(),
            eventBus = eventBus,
            onServerDeleted = powerCoordinator::removeServer,
        )
    }
    single<SettingsApi> {
        SettingsServiceImpl(repository = ExposedSettingsRepositoryPort(), eventBus = eventBus)
    }
    single<InstallCoordinator> {
        InstallCoordinatorImpl(
            settingsService = get(),
            appScope = appScope,
            appVersionProvider = { AppBuildInfo.version },
            eventBus = eventBus,
        )
    }
    single<ClustersApi> {
        ClustersServiceImpl(repository = ExposedClusterRepositoryPort(), eventBus = eventBus)
    }
    single<ServerInfoService> { ServerInfoServiceImpl() }
    single<ServerActionPolicy> { ServerActionPolicyImpl() }
    single<CatalogApi> { ResourceCatalogApi() }
    single<ServerConfigUiService> { ResourceServerConfigUiService }
    single<LogTailPort> { FileLogTailPort() }
}

fun main() {
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        startupLogger.error(throwable) { "Uncaught UI exception on thread ${thread.name}" }
        previousHandler?.uncaughtException(thread, throwable)
    }

    application {
        val lifecycle = remember { LifecycleRegistry() }
        val windowState = rememberWindowState(size = DpSize(1000.dp, 800.dp))
        val updateChannel = remember { UpdateChannelStore.current() }
        val updater = remember(updateChannel) { buildUpdater(updateChannel) }
        val updaterModeOverride = remember { parseUpdaterModeOverride() }
        val scope = rememberCoroutineScope()
        var startupState by remember {
            mutableStateOf<StartupState>(StartupState.Starting(step = Res.string.startup_step_preparing, percent = 0))
        }
        val themeDefinition = buildThemeDefinition()
        val styling = buildComponentStyling()

        LaunchedEffect(Unit) {
            startupState =
                try {
                    resolveInitialStartupState(lifecycle, updater, updaterModeOverride, updateChannel) {
                        startupState = it
                    }
                } catch (t: Throwable) {
                    startupLogger.error(t) { "Startup failed" }
                    StartupState.Failed(t)
                }
        }

        IntUiTheme(theme = themeDefinition, styling = styling) {
            when (val currentState = startupState) {
                is StartupState.Starting -> StartupProgressDialog(currentState, ::exitApplication)
                is StartupState.UpdateAvailable ->
                    UpdateAvailableDialog(
                        state = currentState,
                        onInstall = {
                            scope.launch {
                                startupState =
                                    try {
                                        val updateResult = currentState.update
                                        if (updateResult == null) {
                                            startupLogger.info {
                                                "Install clicked with updater.mode=available; continuing startup"
                                            }
                                            runStartupSequence(lifecycle) { startupState = it }
                                        } else {
                                            val activeUpdater = currentState.updater ?: updater
                                            withContext(Dispatchers.IO) {
                                                var installed = false
                                                activeUpdater.downloadUpdate(updateResult.info).collect { progress ->
                                                    startupState =
                                                        StartupState.DownloadingUpdate(
                                                            version = currentState.latestVersion,
                                                            percent = progress.percent.toInt().coerceIn(0, 100),
                                                        )
                                                    val downloadedFile = progress.file
                                                    if (!installed && downloadedFile != null) {
                                                        installed = true
                                                        activeUpdater.installAndRestart(downloadedFile)
                                                    }
                                                }
                                            }
                                            throw IllegalStateException("Update install did not start")
                                        }
                                    } catch (t: Throwable) {
                                        startupLogger.error(t) { "Update install failed" }
                                        StartupState.Failed(t)
                                    }
                            }
                        },
                        onSkip = {
                            scope.launch {
                                startupState =
                                    try {
                                        runStartupSequence(lifecycle) { startupState = it }
                                    } catch (t: Throwable) {
                                        startupLogger.error(t) { "Startup resume after update skip failed" }
                                        StartupState.Failed(t)
                                    }
                            }
                        },
                    )
                is StartupState.DownloadingUpdate -> DownloadingUpdateDialog(currentState, ::exitApplication)
                is StartupState.Ready ->
                    ReadyAppContent(lifecycle, windowState, currentState.rootComponent, ::exitApplication)
                is StartupState.Failed -> StartupErrorDialog(currentState.throwable, ::exitApplication)
            }
        }
    }
}
