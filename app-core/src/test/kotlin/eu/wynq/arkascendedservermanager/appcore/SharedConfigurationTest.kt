@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterIssue
import eu.wynq.arkascendedservermanager.appapi.cluster.IssueKind
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.server.portClashes
import eu.wynq.arkascendedservermanager.core.db.repositories.ClusterStore
import eu.wynq.arkascendedservermanager.core.db.repositories.ServerStore
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val XP = "GameUserSettings.ini|[ServerSettings] XPMultiplier"

class SharedConfigurationTest {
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

    private class Manager : SettingsStore by unused() {
        var stored: SharedSettings? = null

        override fun getShared() = Result.success(stored)

        override fun saveShared(shared: SharedSettings): Result<Unit> {
            stored = shared
            return Result.success(Unit)
        }
    }

    private class NoClusters : ClusterStore by unused() {
        override fun getClusters() = Result.success(emptyList<Cluster>())
    }

    private class ClusterShared(
        private val cluster: Cluster,
    ) : ClusterStore by unused() {
        private val shared = mutableMapOf<Uuid, SharedSettings>()

        override fun getClusters() = Result.success(listOf(cluster))

        override fun getShared(clusterId: Uuid) = Result.success(shared[clusterId])

        override fun saveShared(
            clusterId: Uuid,
            shared: SharedSettings,
        ): Result<Unit> {
            this.shared[clusterId] = shared
            return Result.success(Unit)
        }
    }

    @Test
    fun `what all servers share reaches them, and a cluster's value goes over it`() {
        val member = server("member").copy(cluster = Cluster(Uuid.random(), "c"))
        val loose = server("loose")
        val cluster = member.cluster!!.id.toString()
        val servers = ServersServiceImpl(Servers(mutableListOf(member, loose)), DomainEventBus())
        val clusters = ClustersServiceImpl(ClusterShared(member.cluster!!), DomainEventBus())
        val configuration = SharedConfigurationImpl(clusters, servers, unused<ServerInfoService>(), Manager())

        fun xp(server: Server) =
            servers.servers.value
                .getValue(server.id)
                .gameUserSettings.serverSettings.xpMultiplier

        fun sharing(value: Float): SharedSettings {
            val source =
                loose.copy(
                    gameUserSettings = GameUserSettings(serverSettings = ServerSettings(xpMultiplier = value)),
                )
            return SharedSettings(setOf(XP), source)
        }

        configuration.share(Scope.Manager, sharing(2f))
        assertEquals(2f to 2f, xp(member) to xp(loose))

        configuration.share(Scope.Cluster(cluster), sharing(3f))
        configuration.share(Scope.Manager, sharing(4f))
        assertEquals(3f to 4f, xp(member) to xp(loose))

        configuration.unshare(Scope.Cluster(cluster), setOf(XP))
        assertEquals(4f, xp(member))
    }

    @Test
    fun `joining a cluster keeps what the server overrides of everyone's settings`() {
        val own =
            server("own").let {
                it.copy(gameUserSettings = GameUserSettings(serverSettings = ServerSettings(xpMultiplier = 7f)))
            }
        val cluster = Cluster(Uuid.random(), "c")
        val servers = ServersServiceImpl(Servers(mutableListOf(own)), DomainEventBus())
        val clusters = ClustersServiceImpl(ClusterShared(cluster), DomainEventBus())
        val manager = Manager()
        manager.stored = SharedSettings(setOf(XP), server("source"))
        val configuration = SharedConfigurationImpl(clusters, servers, unused<ServerInfoService>(), manager)

        configuration.addMember(ClusterSummaryDto(cluster.id.toString(), "c"), own)

        val joined = servers.servers.value.getValue(own.id)
        assertEquals(cluster.id, joined.cluster?.id)
        assertEquals(7f, joined.gameUserSettings.serverSettings.xpMultiplier)
    }

    @Test
    fun `fixing a port clash keeps the first server and moves the others apart`() {
        val members = listOf(server("a"), server("b"), server("c"))
        val servers = ServersServiceImpl(Servers(members.toMutableList()), DomainEventBus())
        val clusters = ClustersServiceImpl(NoClusters(), DomainEventBus())
        val configuration = SharedConfigurationImpl(clusters, servers, unused<ServerInfoService>(), Manager())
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
