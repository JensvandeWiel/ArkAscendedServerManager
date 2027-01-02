@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterIssue
import eu.wynq.arkascendedservermanager.appapi.cluster.IssueKind
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.server.portClashes
import eu.wynq.arkascendedservermanager.core.db.repositories.ClusterStore
import eu.wynq.arkascendedservermanager.core.db.repositories.ServerStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ClusterConfigurationTest {
    private fun server(name: String) =
        Server(
            id = Uuid.random(),
            profileName = name,
            installationLocation = "C:\\Ark\\$name",
            settings = Settings(Administration(adminPassword = "admin")),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private class Servers(
        private val stored: MutableList<Server>,
    ) : ServerStore by unused() {
        override fun getServers() = Result.success(stored.toList())

        override fun saveServer(server: Server): Result<Unit> {
            stored.replaceAll { if (it.id == server.id) server else it }
            return Result.success(Unit)
        }
    }

    private class NoClusters : ClusterStore by unused() {
        override fun getClusters() = Result.success(emptyList<Cluster>())
    }

    @Test
    fun `fixing a port clash keeps the first server and moves the others apart`() {
        val members = listOf(server("a"), server("b"), server("c"))
        val servers = ServersServiceImpl(Servers(members.toMutableList()), DomainEventBus())
        val clusters = ClustersServiceImpl(NoClusters(), DomainEventBus())
        val configuration = ClusterConfigurationImpl(clusters, servers, unused<ServerInfoService>())
        val cluster = ClusterSummaryDto(id = Uuid.random().toString(), name = "Main")

        configuration.fix(cluster, ClusterIssue(IssueKind.PORT_CLASH, members))

        val saved = servers.servers.value.values
        assertEquals(emptyList(), portClashes(saved))
        assertEquals(members.first(), servers.servers.value[members.first().id])
    }
}

private inline fun <reified T : Any> unused(): T =
    java.lang.reflect.Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        error("${method.name} is not used here")
    } as T
