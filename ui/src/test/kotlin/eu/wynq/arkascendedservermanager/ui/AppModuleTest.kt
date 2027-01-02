package eu.wynq.arkascendedservermanager.ui

import eu.wynq.arkascendedservermanager.appapi.CatalogApi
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
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterConfiguration
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterMaintenance
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appcore.DomainEventBus
import eu.wynq.arkascendedservermanager.appcore.PowerCoordinatorImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertNotNull

class AppModuleTest {
    @Test
    fun `every service the screens inject can be resolved`() {
        val scope = CoroutineScope(Job())
        val eventBus = DomainEventBus()
        val power = PowerCoordinatorImpl(appScope = scope, eventBus = eventBus)
        val app = koinApplication { modules(buildAppModule(scope, eventBus, power)) }
        try {
            listOf(
                AccessLists::class,
                CatalogApi::class,
                ClusterMaintenance::class,
                Jobs::class,
                PlayerDirectory::class,
                RconService::class,
                ClustersApi::class,
                ClusterConfiguration::class,
                CoroutineScope::class,
                InstallCoordinator::class,
                LogTailPort::class,
                MetricsCoordinator::class,
                PowerCoordinator::class,
                ServerActionPolicy::class,
                ServerInfoService::class,
                ServersService::class,
                SettingsApi::class,
            ).forEach { type -> assertNotNull(app.koin.get<Any>(type), type.simpleName) }
        } finally {
            power.shutdown()
            app.close()
            scope.cancel()
        }
    }
}
