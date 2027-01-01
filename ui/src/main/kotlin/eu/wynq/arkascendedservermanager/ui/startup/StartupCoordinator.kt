package eu.wynq.arkascendedservermanager.ui.startup

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.startup_step_configuring_logging
import arkascendedservermanager.ui.generated.resources.startup_step_connecting_database
import arkascendedservermanager.ui.generated.resources.startup_step_initializing_ui
import arkascendedservermanager.ui.generated.resources.startup_step_migrating_database
import arkascendedservermanager.ui.generated.resources.startup_step_steamcmd
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.updater.provider.GitHubProvider
import eu.wynq.arkascendedservermanager.appcore.AppBootstrap
import eu.wynq.arkascendedservermanager.ui.features.onboarding.Onboarding
import eu.wynq.arkascendedservermanager.ui.features.root.RootComponent
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import eu.wynq.arkascendedservermanager.ui.helpers.OnboardingStore
import eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannel
import eu.wynq.arkascendedservermanager.ui.helpers.shouldPreferStable
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import kotlin.system.measureTimeMillis

internal val startupLogger = KotlinLogging.logger {}
private const val UPDATE_OWNER = "JensvandeWiel"
private const val UPDATE_REPO = "ArkAscendedServerManager"

internal enum class UpdaterModeOverride {
    AVAILABLE,
    NOT_AVAILABLE,
    ERROR,
}

internal sealed interface StartupState {
    data class Starting(
        val step: StringResource,
        val percent: Int,
    ) : StartupState

    data class UpdateAvailable(
        val latestVersion: String,
        val update: UpdateResult.Available? = null,
        val updater: NucleusUpdater? = null,
    ) : StartupState

    data class DownloadingUpdate(
        val version: String,
        val percent: Int,
    ) : StartupState

    data class Ready(
        val rootComponent: RootComponent,
    ) : StartupState

    data class Failed(
        val throwable: Throwable,
    ) : StartupState
}

internal data class UpdateCheck(
    val result: UpdateResult,
    val updater: NucleusUpdater,
)

internal fun parseUpdaterModeOverride(): UpdaterModeOverride? {
    val raw = System.getProperty("updater.mode")?.trim()?.lowercase() ?: return null
    return when (raw) {
        "available" -> UpdaterModeOverride.AVAILABLE
        "not-available", "not_available", "notavailable" -> UpdaterModeOverride.NOT_AVAILABLE
        "error" -> UpdaterModeOverride.ERROR
        else -> {
            startupLogger.warn {
                "Unknown updater.mode='$raw'. Supported values: available, not-available, error. " +
                    "Falling back to live updater."
            }
            null
        }
    }
}

internal fun buildUpdater(updateChannel: UpdateChannel = UpdateChannel.STABLE): NucleusUpdater =
    NucleusUpdater {
        provider = GitHubProvider(owner = UPDATE_OWNER, repo = UPDATE_REPO)
        // Use the full build version because installer versions strip RC suffixes.
        currentVersion = AppBuildInfo.version
        this.channel = updateChannel.updaterChannel
        allowPrerelease = updateChannel.allowPrerelease
    }

/**
 * RC users check both channels; stable wins when it has the higher version.
 */
internal suspend fun checkForUpdates(channel: UpdateChannel): UpdateCheck {
    val stableUpdater = buildUpdater(UpdateChannel.STABLE)
    val stableResult = stableUpdater.checkForUpdates()
    if (channel == UpdateChannel.STABLE) {
        return UpdateCheck(stableResult, stableUpdater)
    }

    val rcUpdater = buildUpdater(UpdateChannel.RC)
    val rcResult = rcUpdater.checkForUpdates()
    val stableAvailable = stableResult as? UpdateResult.Available
    val rcAvailable = rcResult as? UpdateResult.Available
    return when {
        stableAvailable != null && rcAvailable != null -> {
            if (shouldPreferStable(stableAvailable.info.version, rcAvailable.info.version)) {
                UpdateCheck(stableAvailable, stableUpdater)
            } else {
                UpdateCheck(rcAvailable, rcUpdater)
            }
        }
        stableAvailable != null -> UpdateCheck(stableAvailable, stableUpdater)
        rcAvailable != null -> UpdateCheck(rcAvailable, rcUpdater)
        stableResult is UpdateResult.Error && rcResult !is UpdateResult.Error -> UpdateCheck(rcResult, rcUpdater)
        else -> UpdateCheck(stableResult, stableUpdater)
    }
}

internal suspend fun runStartupSequence(
    lifecycle: LifecycleRegistry,
    onProgress: (StartupState.Starting) -> Unit,
): StartupState.Ready {
    onProgress(StartupState.Starting(step = Res.string.startup_step_configuring_logging, percent = 20))
    val loggingMs = withContext(Dispatchers.IO) { measureTimeMillis { AppBootstrap.configureLogging() } }

    // A new install has nothing that changed under its feet.
    if (withContext(Dispatchers.IO) { !AppBootstrap.databaseExists() }) OnboardingStore.markSeen()

    onProgress(StartupState.Starting(step = Res.string.startup_step_migrating_database, percent = 40))
    val migrateMs = withContext(Dispatchers.IO) { measureTimeMillis { AppBootstrap.migrateDatabase() } }

    onProgress(StartupState.Starting(step = Res.string.startup_step_connecting_database, percent = 60))
    val connectMs =
        withContext(Dispatchers.IO) { measureTimeMillis { AppBootstrap.connectAndInitializeDatabase() } }

    onProgress(StartupState.Starting(step = Res.string.startup_step_steamcmd, percent = 80))
    val steamCmdMs = withContext(Dispatchers.IO) { measureTimeMillis { AppBootstrap.ensureSteamCmdReady() } }

    startupLogger.info {
        "Startup DB timings: configureLogging=${loggingMs}ms, migrate=${migrateMs}ms, " +
            "steamcmd=${steamCmdMs}ms, connect=${connectMs}ms"
    }

    onProgress(StartupState.Starting(step = Res.string.startup_step_initializing_ui, percent = 95))
    val onboarding = Onboarding(!OnboardingStore.seen(), OnboardingStore::markSeen)
    return StartupState.Ready(RootComponent(DefaultComponentContext(lifecycle), onboarding))
}
