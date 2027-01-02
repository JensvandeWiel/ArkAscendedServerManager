@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.changes.applyShared
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterMaintenance
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedConfiguration
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.core.db.repositories.AccessRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.ClustersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.PlayersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.ScheduleRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.ServersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// The services backed by the database, for the composition root, which does not see :core.

fun serversService(
    eventBus: DomainEventBus,
    onServerDeleted: (Uuid) -> Unit,
): ServersService =
    ServersServiceImpl(ServersRepository, eventBus, onServerDeleted) { created ->
        SettingsRepository.getShared().getOrNull()?.let { applyShared(created, it) } ?: created
    }

fun sharedConfiguration(
    clusters: ClustersApi,
    servers: ServersService,
    info: ServerInfoService,
): SharedConfiguration = SharedConfigurationImpl(clusters, servers, info, SettingsRepository)

fun settingsService(eventBus: DomainEventBus): SettingsApi = SettingsServiceImpl(SettingsRepository, eventBus)

fun clustersService(eventBus: DomainEventBus): ClustersApi = ClustersServiceImpl(ClustersRepository, eventBus)

fun playerDirectory(): PlayerDirectory = PlayerDirectoryImpl(PlayersRepository)

fun accessLists(
    appScope: CoroutineScope,
    rcon: RconService,
    servers: () -> Collection<Server>,
    isRunning: (Server) -> Boolean,
): AccessLists = AccessListsImpl(appScope, AccessRepository, rcon, servers, isRunning)

fun clusterMaintenance(
    appScope: CoroutineScope,
    jobs: Jobs,
    servers: () -> Collection<Server>,
): ClusterMaintenance = ClusterMaintenanceImpl(appScope, jobs, servers, ScheduleRepository)
