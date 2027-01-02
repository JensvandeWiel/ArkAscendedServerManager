@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.changes.applyShared
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedConfiguration
import eu.wynq.arkascendedservermanager.appapi.jobs.Automations
import eu.wynq.arkascendedservermanager.appapi.jobs.Backups
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appcore.jobs.AutomationEngine
import eu.wynq.arkascendedservermanager.appcore.jobs.BackupFiles
import eu.wynq.arkascendedservermanager.core.db.repositories.AccessRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.AutomationRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.ClustersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.PlayersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.ServersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsRepository
import eu.wynq.arkascendedservermanager.core.managers.WebhookManager
import kotlinx.coroutines.CoroutineScope
import java.nio.file.Path
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// The services backed by the database, for the composition root, which does not see :core.
fun serversService(
    eventBus: DomainEventBus,
    onServerDeleted: (Uuid) -> Unit,
    onServerCloned: (from: Uuid, to: Uuid) -> Unit,
): ServersService =
    ServersServiceImpl(
        repository = ServersRepository,
        eventBus = eventBus,
        onServerDeleted = onServerDeleted,
        prepare = { created ->
            SettingsRepository.getShared().getOrNull()?.let { applyShared(created, it) } ?: created
        },
        onCloned = onServerCloned,
    )

fun sharedConfiguration(
    clusters: ClustersApi,
    servers: ServersService,
    info: ServerInfoService,
): SharedConfiguration = SharedConfigurationImpl(clusters, servers, info, SettingsRepository)

fun settingsService(eventBus: DomainEventBus): SettingsApi = SettingsServiceImpl(SettingsRepository, eventBus)

fun backups(root: () -> Path): Backups = BackupFiles(root)

fun clustersService(
    eventBus: DomainEventBus,
    onClusterDeleted: (String) -> Unit = {},
): ClustersApi = ClustersServiceImpl(ClustersRepository, eventBus, onClusterDeleted = onClusterDeleted)

fun playerDirectory(): PlayerDirectory = PlayerDirectoryImpl(PlayersRepository)

fun accessLists(
    appScope: CoroutineScope,
    rcon: RconService,
    servers: () -> Collection<Server>,
    isRunning: (Server) -> Boolean,
): AccessLists = AccessListsImpl(appScope, AccessRepository, rcon, servers, isRunning)

fun automations(
    appScope: CoroutineScope,
    jobs: Jobs,
    servers: ServersService,
    power: PowerCoordinator,
    eventBus: DomainEventBus,
): Automations =
    AutomationEngine(
        appScope = appScope,
        store = AutomationRepository,
        jobs = jobs,
        servers = servers.servers,
        powerState = power::getPowerState,
        notify = { url, message, state ->
            WebhookManager.send(url, message, state).onFailure {
                eventBus.emit(DomainEvent.WebhookFailed("", message, it.message))
            }
        },
    )
