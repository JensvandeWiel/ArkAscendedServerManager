@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.ClustersApi
import eu.wynq.arkascendedservermanager.appapi.HostCapacity
import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.LogTailPort
import eu.wynq.arkascendedservermanager.appapi.MetricsCoordinator
import eu.wynq.arkascendedservermanager.appapi.MetricsSample
import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServerActionPolicy
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.SettingsApi
import eu.wynq.arkascendedservermanager.appapi.SettingsDto
import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterFacts
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterIssue
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedConfiguration
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.tables.ClassMultiplier
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.Automations
import eu.wynq.arkascendedservermanager.appapi.jobs.Backup
import eu.wynq.arkascendedservermanager.appapi.jobs.Backups
import eu.wynq.arkascendedservermanager.appapi.jobs.JobProgress
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.Trigger
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatLog
import eu.wynq.arkascendedservermanager.appapi.rcon.ChatMessage
import eu.wynq.arkascendedservermanager.appapi.rcon.DinoSpec
import eu.wynq.arkascendedservermanager.appapi.rcon.KnownPlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerDirectory
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.appcore.ResourceCatalogApi
import eu.wynq.arkascendedservermanager.appcore.ServerActionPolicyImpl
import eu.wynq.arkascendedservermanager.ui.features.clusters.AllServersScreen
import eu.wynq.arkascendedservermanager.ui.features.clusters.ClustersComponent
import eu.wynq.arkascendedservermanager.ui.features.clusters.ClustersScreen
import eu.wynq.arkascendedservermanager.ui.features.clusters.features
import eu.wynq.arkascendedservermanager.ui.features.clusters.overviewFeature
import eu.wynq.arkascendedservermanager.ui.features.console.ConsoleTab
import eu.wynq.arkascendedservermanager.ui.features.copy.CopySettingsDialog
import eu.wynq.arkascendedservermanager.ui.features.onboarding.Onboarding
import eu.wynq.arkascendedservermanager.ui.features.onboarding.OnboardingDialog
import eu.wynq.arkascendedservermanager.ui.features.onboarding.TourPage
import eu.wynq.arkascendedservermanager.ui.features.root.RootComponent
import eu.wynq.arkascendedservermanager.ui.features.root.RootScreen
import eu.wynq.arkascendedservermanager.ui.features.server.OptionSearchDialog
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import eu.wynq.arkascendedservermanager.ui.features.server.ServerScreen
import eu.wynq.arkascendedservermanager.ui.features.servers.ImportServerDialog
import eu.wynq.arkascendedservermanager.ui.features.servers.NewServerDialog
import eu.wynq.arkascendedservermanager.ui.features.servers.ServersComponent
import eu.wynq.arkascendedservermanager.ui.features.servers.ServersScreen
import eu.wynq.arkascendedservermanager.ui.features.settings.SettingsComponent
import eu.wynq.arkascendedservermanager.ui.features.settings.SettingsScreen
import eu.wynq.arkascendedservermanager.ui.helpers.PreviewWrapper
import io.github.z4kn4fein.semver.Version
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.skia.EncodedImageFormat
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File
import kotlin.math.sin
import kotlin.test.Test
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val CLUSTER_ID = "54c7d043-2283-4332-992c-b0b208969a90"

/**
 * Renders every screen offscreen with fake services. It does nothing unless `AASM_SCREENSHOTS` names a folder:
 * `$env:AASM_SCREENSHOTS = "$PWD\build\screenshots"; .\gradlew.bat :ui:test --tests *ScreenshotTest --rerun`
 */
class ScreenshotTest {
    @Test
    fun `render every screen`() {
        val output = System.getenv("AASM_SCREENSHOTS")?.let(::File) ?: return
        output.mkdirs()
        val server = fixtureServer()
        startKoin { modules(fakeModule(server)) }
        try {
            val context = { DefaultComponentContext(LifecycleRegistry()) }
            shot(output, "shell") { RootScreen(RootComponent(context())) }
            val framed = RootComponent(context())
            framed.openServer(server.id)
            val open = framed.stack.value.active.instance as RootComponent.Child.Server
            open.component.selectTab(ServerDetailsTab.MAP_AND_MODS)
            shot(output, "shell-server") { RootScreen(framed) }
            shot(output, "shell-server-wide", 900, WIDE_WIDTH) { RootScreen(framed) }
            open.component.selectTab(ServerDetailsTab.ADMIN_AND_SECURITY)
            shot(output, "shell-access-wide", 900, WIDE_WIDTH) { RootScreen(framed) }
            shot(output, "servers") { ServersScreen(ServersComponent(context(), onOpenServer = {})) }
            stopKoin()
            startKoin { modules(fakeModule(server), serverListModule(statesOf(server))) }
            shot(output, "servers-states") { ServersScreen(ServersComponent(context(), onOpenServer = {})) }
            stopKoin()
            shootCopyDialog(output, server)
            startKoin { modules(fakeModule(server)) }
            shootClusters(output, context)
            shot(output, "dialog-new-server") {
                ServersScreen(ServersComponent(context(), onOpenServer = {}))
                NewServerDialog("C:\\AASM", { false }, {}, {})
            }
            shot(output, "dialog-import") {
                ServersScreen(ServersComponent(context(), onOpenServer = {}))
                ImportServerDialog({}, {})
            }
            listOf(0 to "welcome", 1 to "tour", TourPage.entries.size + 1 to "license").forEach { (page, name) ->
                shot(output, "onboarding-$name", ONBOARDING_HEIGHT, ONBOARDING_WIDTH) {
                    OnboardingDialog(Onboarding(show = true), page)
                }
            }
            val dirty = ServerComponent(context(), onServerDeleted = {}, serverId = server.id)
            dirty.updateServer { it.copy(profileName = "The Island PvP") }
            dirty.selectTab(ServerDetailsTab.GENERAL)
            shot(output, "server-unsaved") { ServerScreen(dirty) }
            shot(output, "dialog-find-settings") {
                ServerScreen(dirty)
                OptionSearchDialog(onSelect = {}, onDismiss = {})
            }
            // A low, narrow window scrolled to its end would hide rows, so this one is tall.
            shot(output, "server-general-narrow", TALL_HEIGHT, NARROW_WIDTH) { ServerScreen(dirty) }
            val settings = SettingsComponent(context())
            settings.onDataPathChanged("D:\\AASM")
            shot(output, "settings-unsaved") { SettingsScreen(settings) }
            shot(output, "settings") { SettingsScreen(SettingsComponent(context())) }
            val component = ServerComponent(context(), onServerDeleted = {}, serverId = server.id)
            ServerDetailsTab.entries.forEach { tab ->
                component.selectTab(tab)
                shot(output, "server-${tab.name.lowercase()}") { ServerScreen(component) }
            }
            shootConsole(output, component)
        } finally {
            stopKoin()
        }
    }

    /** The pictures in the onboarding window: `$env:AASM_ONBOARDING_IMAGES` names the drawable folder. */
    @Test
    fun `render the onboarding images`() {
        val output = System.getenv("AASM_ONBOARDING_IMAGES")?.let(::File) ?: return
        // Without the fixture's half-filled table row, which would block saving.
        val fixture = fixtureServer().copy(game = Game.createForNewServer())
        val states =
            listOf(
                Triple("The Island", "TheIsland_WP", PowerState.Running),
                Triple("Scorched Earth", "ScorchedEarth_WP", PowerState.Running),
                Triple("The Center", "TheCenter_WP", PowerState.Starting),
                Triple("Aberration", "Aberration_WP", PowerState.Stopped),
            ).mapIndexed { index, (name, map, state) ->
                val administration = fixture.settings.administration
                val own = administration.copy(map = map, serverPort = administration.serverPort + 2 * index)
                val settings = fixture.settings.copy(administration = own)
                fixture.copy(id = Uuid.random(), profileName = name, settings = settings) to state
            }
        val server = states.first().first
        startKoin { modules(fakeModule(server), serverListModule(states)) }
        try {
            val context = { DefaultComponentContext(LifecycleRegistry()) }
            val root = RootComponent(context())
            shot(output, "onboarding_servers") { RootScreen(root) }
            root.openServer(server.id)
            val open = root.stack.value.active.instance as RootComponent.Child.Server
            shot(output, "onboarding_overview") { RootScreen(root) }
            open.component.selectTab(ServerDetailsTab.MAP_AND_MODS)
            shot(output, "onboarding_settings") { RootScreen(root) }
            shot(output, "onboarding_find") {
                RootScreen(root)
                OptionSearchDialog(onSelect = {}, onDismiss = {})
            }
            open.component.updateServer { it.copy(profileName = "The Island PvP") }
            open.component.selectTab(ServerDetailsTab.GENERAL)
            shot(output, "onboarding_unsaved") { RootScreen(root) }
        } finally {
            stopKoin()
        }
    }

    @Test
    fun `render the documentation images`() {
        val output = System.getenv("AASM_DOCS_IMAGES")?.let(::File) ?: return
        val server = fixtureServer()
        startKoin { modules(fakeModule(server)) }
        try {
            val context = { DefaultComponentContext(LifecycleRegistry()) }
            shot(output, "docs_settings", DOCS_HEIGHT) { SettingsScreen(SettingsComponent(context())) }
            val component = ServerComponent(context(), onServerDeleted = {}, serverId = server.id)
            listOf(
                ServerDetailsTab.INFO to "docs_server_info",
                ServerDetailsTab.GENERAL to "docs_server_general",
                ServerDetailsTab.TABLES to "docs_server_tables",
                ServerDetailsTab.ENVIRONMENT to "docs_server_environment",
                ServerDetailsTab.CONFIG_EDITOR to "docs_server_config_editor",
            ).forEach { (tab, name) ->
                component.selectTab(tab)
                shot(output, name, DOCS_HEIGHT) { ServerScreen(component) }
            }
            component.selectTab(ServerDetailsTab.GENERAL)
            // Offscreen there is no window, so rui draws the dialog over the page.
            shot(output, "docs_option_search", DOCS_HEIGHT) {
                ServerScreen(component)
                OptionSearchDialog(onSelect = {}, onDismiss = {})
            }
        } finally {
            stopKoin()
        }
    }

    private fun shot(
        output: File,
        name: String,
        height: Int = 800,
        width: Int = 1040,
        content: @Composable () -> Unit,
    ) {
        val scene = ImageComposeScene(width = width, height = height)
        try {
            scene.setContent { PreviewWrapper(content) }
            // Resources and component state load on other threads, so give them real time between frames.
            repeat(FRAMES) {
                scene.render(it * FRAME_NANOS)
                Thread.sleep(FRAME_MILLIS)
            }
            val image = scene.render(FRAMES * FRAME_NANOS)
            val data = checkNotNull(image.encodeToData(EncodedImageFormat.PNG))
            File(output, "$name.png").writeBytes(data.bytes)
        } finally {
            scene.close()
        }
    }

    private fun shootCopyDialog(
        output: File,
        server: Server,
    ) {
        val rules = server.gameUserSettings.serverSettings
        val other =
            server.copy(
                id = Uuid.random(),
                profileName = "Scorched Earth",
                gameUserSettings =
                    server.gameUserSettings.copy(
                        serverSettings =
                            rules.copy(
                                difficultyOffset = 0.5f,
                                tamingSpeedMultiplier = 3f,
                                xpMultiplier = 2f,
                                harvestAmountMultiplier = 2.5f,
                                dayTimeSpeedScale = 0.8f,
                                allowThirdPersonPlayer = !rules.allowThirdPersonPlayer,
                            ),
                    ),
                game =
                    ConfigCodec
                        .deserializeGame(
                            ConfigCodec.serializeGame(Game.createForNewServer()) + '\n' + MOD_INI,
                        ).getOrThrow(),
            )
        val third = server.copy(id = Uuid.random(), profileName = "The Center")
        val pair =
            listOf(server to PowerState.Stopped, other to PowerState.Running, third to PowerState.Running)
        startKoin { modules(fakeModule(server), serverListModule(pair)) }
        shot(output, "dialog-copy-settings", COPY_HEIGHT, COPY_WIDTH) {
            CopySettingsDialog(other.id, setOf(server.id, third.id)) {}
        }
        stopKoin()
    }

    private fun fixtureServer() =
        Server(
            id = Uuid.random(),
            profileName = "The Island",
            installationLocation = "C:\\ArkServers\\TheIsland",
            settings = Settings.createForNewServer(),
            gameUserSettings = GameUserSettings.createForNewServer("The Island"),
            game = fixtureGame(),
            cluster = Cluster(Uuid.parse(CLUSTER_ID), "Weekend cluster", directory = "C:\\AASM"),
        )

    private fun fixtureGame(): Game {
        val game = Game.createForNewServer()
        val rows =
            listOf(
                ClassMultiplier(className = "PrimalItemResource_Wood_C", multiplier = 2f),
                ClassMultiplier(className = "", multiplier = 1f),
            )
        return game.copy(
            shooterGameMode = game.shooterGameMode.copy(harvestResourceItemAmountClassMultipliers = rows),
        )
    }

    private fun shootClusters(
        output: File,
        context: () -> DefaultComponentContext,
    ) {
        features.forEach { page ->
            val component = ClustersComponent(context())
            component.show(page)
            val name = if (page == overviewFeature) "clusters" else "clusters-${page.id}"
            shot(output, name) { ClustersScreen(component) }
        }
        shot(output, "all-servers") { AllServersScreen(ClustersComponent(context())) }
    }

    private fun shootConsole(
        output: File,
        component: ServerComponent,
    ) {
        component.selectTab(ServerDetailsTab.CONSOLE)
        component.console.dino.value =
            DinoSpec(blueprint = "/Game/PrimalEarth/Dinos/Raptor/Raptor_Character_BP.Raptor_Character_BP")
        ConsoleTab.entries.forEach { tab ->
            component.console.selectTab(tab)
            shot(output, "console-${tab.name.lowercase()}") { ServerScreen(component) }
        }
    }

    private fun fakeModule(server: Server) =
        module {
            single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
            single<ServersService> { FakeServers(server) }
            single<ClustersApi> { FakeClusters() }
            single<SharedConfiguration> { FakeShared() }
            single<SettingsApi> { FakeSettings() }
            single<InstallCoordinator> { FakeInstalls() }
            single<PowerCoordinator> { FakePower() }
            single<ServerInfoService> { FakeServerInfo() }
            single<ServerActionPolicy> { ServerActionPolicyImpl() }
            single<LogTailPort> { FakeLogs() }
            single<MetricsCoordinator> { FakeMetrics() }
            single<CatalogApi> { ResourceCatalogApi() }
            single<RconService> { FakeRcon() }
            single<PlayerDirectory> { FakePlayers() }
            single<ChatLog> { FakeChat() }
            single<AccessLists> { FakeAccess() }
            single<Automations> { FakeAutomations() }
            single<Jobs> { FakeJobs() }
            single<Backups> { FakeBackups() }
        }

    /** One server in each power state, for the tints of the list. */
    private fun statesOf(server: Server) =
        listOf(PowerState.Running, PowerState.Starting, PowerState.Crashed, PowerState.Stopped)
            .map { server.copy(id = Uuid.random(), profileName = "${it.name} server") to it }

    private fun serverListModule(states: List<Pair<Server, PowerState>>): Module {
        val servers = states.associate { (server, _) -> server.id to server }
        val power = states.associate { (server, state) -> server.id to state }
        return module {
            single<ServersService> {
                object : ServersService by FakeServers(states.first().first) {
                    override val servers = MutableStateFlow(servers)

                    override fun getServer(serverId: Uuid) = Result.success(servers.getValue(serverId))
                }
            }
            single<PowerCoordinator> {
                object : PowerCoordinator by FakePower() {
                    override fun getPowerState(server: Server) = MutableStateFlow(power.getValue(server.id))
                }
            }
            // A server that is not running has nothing to report.
            single<MetricsCoordinator> {
                object : MetricsCoordinator by FakeMetrics() {
                    override fun history(server: Server) =
                        MutableStateFlow(
                            if (power.getValue(server.id) != PowerState.Running) {
                                emptyList()
                            } else {
                                // Each server busier or quieter than the next.
                                val fewer = states.indexOfFirst { it.first.id == server.id } * FEWER_PLAYERS
                                FakeMetrics().history(server).value.map {
                                    it.copy(
                                        players = it.players?.minus(fewer),
                                        memoryBytes = it.memoryBytes - fewer * (1L shl 28),
                                    )
                                }
                            },
                        )
                }
            }
        }
    }

    private class FakeServers(
        private val server: Server,
    ) : ServersService {
        override val servers = MutableStateFlow(mapOf(server.id to server))
        override val error = MutableStateFlow<String?>(null)

        override fun loadServers() = Unit

        override fun createServer(new: NewServer): Server? = null

        override fun getServer(serverId: Uuid) = Result.success(server)

        override fun deleteServer(server: Server) = Result.success(Unit)

        override fun updateServer(server: Server) = Result.success(Unit)

        override fun importServer(path: String) = Result.success(server)

        override fun cloneServer(server: Server) = Result.success(server)
    }

    private class FakeRcon : RconService {
        override suspend fun execute(
            server: Server,
            command: String,
        ) = Result.success(
            "0. Helena, 0002a1b2c3d4e5f60718293a4b5c6d7e\n1. Rockwell, 0002ffeeddccbbaa99887766554433221",
        )

        override fun disconnect(serverId: Uuid) = Unit

        override fun shutdown() = Unit
    }

    private class FakePlayers : PlayerDirectory {
        override val players =
            MutableStateFlow(
                listOf(
                    KnownPlayer("0002a1b2c3d4e5f60718293a4b5c6d7e", "Helena", playerId = 915874562),
                    KnownPlayer("00021111222233334444555566667777", "Nerva", banned = true),
                ),
            )

        override fun seen(online: List<OnlinePlayer>) = Unit

        override fun setPlayerId(
            eosId: String,
            playerId: Long?,
            serverId: String?,
        ) = Unit

        override fun setBanned(
            eosId: String,
            name: String,
            banned: Boolean,
        ) = Unit
    }

    private class FakeChat : ChatLog {
        override fun messages(serverId: Uuid) =
            MutableStateFlow(
                listOf(
                    ChatMessage(0, "Helena (Human): anyone at the red obelisk?"),
                    ChatMessage(0, "Rockwell (Rocky): on my way"),
                    ChatMessage(0, "SERVER: Restart in 10 minutes"),
                ),
            )

        override fun clear(serverId: Uuid) = Unit

        override fun shutdown() = Unit
    }

    private class FakeAccess : AccessLists {
        override val entries =
            MutableStateFlow(
                listOf(
                    AccessEntry(AccessKind.ADMIN, "0002a1b2c3d4e5f60718293a4b5c6d7e", "Helena"),
                    AccessEntry(AccessKind.BAN, "00021111222233334444555566667777", "Nerva"),
                ),
            )

        override fun put(entry: AccessEntry) = Unit

        override fun remove(
            kind: AccessKind,
            eosId: String,
            clusterId: String?,
        ) = Unit

        override fun shutdown() = Unit
    }

    private class FakeAutomations : Automations {
        override val all =
            MutableStateFlow(
                listOf(
                    Automation(
                        "backup",
                        "Nightly backup",
                        Scope.Manager,
                        Trigger.Daily(4, 0),
                        listOf(Step.Backup(7)),
                    ),
                    Automation(
                        "crash",
                        "Restart after a crash",
                        Scope.Manager,
                        Trigger.ServerState(setOf(PowerState.Crashed)),
                        listOf(Step.Wait(5), Step.Start),
                    ),
                ),
            )

        override fun save(automation: Automation) = Unit

        override fun delete(id: String) = Unit

        override fun shutdown() = Unit
    }

    private class FakeShared : SharedConfiguration {
        override fun shared(scope: Scope): SharedSettings? = null

        override fun effective(server: Server): SharedSettings? = null

        override fun share(
            scope: Scope,
            new: SharedSettings,
        ) = Unit

        override fun unshare(
            scope: Scope,
            ids: Set<String>,
        ) = Unit

        override fun addMember(
            cluster: ClusterSummaryDto,
            server: Server,
        ) = Unit

        override fun removeMember(server: Server) = Unit

        override fun facts(
            cluster: ClusterSummaryDto,
            members: List<Server>,
        ) = ClusterFacts()

        override fun fix(
            cluster: ClusterSummaryDto,
            issue: ClusterIssue,
        ) = Unit

        override fun setIdentity(
            cluster: ClusterSummaryDto,
            gameId: String,
            folder: String?,
        ) = Unit
    }

    private class FakeJobs : Jobs {
        override val progress = MutableStateFlow(emptyMap<Scope, JobProgress>())

        override fun run(
            scope: Scope,
            steps: List<Step>,
            quiet: Boolean,
            finished: (Boolean) -> Unit,
        ) = false

        override fun cancel(scope: Scope) = Unit

        override fun backupFolder(scope: Scope) = "C:\\AASM\\backups"

        override fun shutdown() = Unit
    }

    private class FakeClusters : ClustersApi {
        override val clusters =
            MutableStateFlow(
                mapOf(
                    CLUSTER_ID to ClusterSummaryDto(id = CLUSTER_ID, name = "Weekend cluster", directory = "C:\\AASM"),
                ),
            )
        override val error = MutableStateFlow<String?>(null)

        override fun loadClusters() = Unit

        override fun findCluster(clusterId: String) = null

        override fun createCluster() = Result.success(clusters.value.values.first())

        override fun renameCluster(
            clusterId: String,
            name: String,
        ) = Result.success(Unit)

        override fun deleteCluster(clusterId: String) = Result.success(Unit)

        override fun updateCluster(
            clusterId: String,
            gameId: String,
            folder: String?,
        ) = Result.success(Unit)
    }

    private class FakeSettings : SettingsApi {
        override val settings = MutableStateFlow<SettingsDto?>(SettingsDto("C:\\AASM", "C:\\steamcmd"))
        override val error = MutableStateFlow<String?>(null)

        override fun loadSettings() = Unit

        override fun updateSettings(settings: SettingsDto) = Result.success(Unit)
    }

    private class FakeInstalls : InstallCoordinator {
        override fun getProgress(serverId: Uuid) =
            MutableStateFlow<InstallProgressSnapshot>(InstallProgressSnapshot.Idle)

        override fun startInstall(server: Server) = Unit
    }

    private class FakeBackups : Backups {
        override fun list(server: Server) =
            listOf(
                Backup("c", 1_798_862_400_000, 48_300_000),
                Backup("b", 1_798_776_000_000, 47_900_000, beforeRestore = true),
                Backup("a", 1_798_689_600_000, 45_100_000, kept = true),
            )

        override fun keep(
            backup: Backup,
            kept: Boolean,
        ) = Unit

        override fun delete(backup: Backup) = Unit
    }

    private class FakePower : PowerCoordinator {
        override fun getPowerState(server: Server) = MutableStateFlow(PowerState.Stopped)

        override fun startServer(server: Server) = Unit

        override fun stopServer(server: Server) = Unit

        override fun killServer(server: Server) = Unit

        override fun removeServer(serverId: Uuid) = Unit

        override fun shutdown() = Unit
    }

    private class FakeServerInfo : ServerInfoService {
        override fun isInstalled(server: Server) = true

        override fun isInstalledAtPath(path: String) = Result.success(true)

        override fun readInstallationInfo(server: Server) =
            eu.wynq.arkascendedservermanager.appapi.ServerInstallationSnapshot(
                isInstalled = true,
                apiIsInstalled = false,
                apiVersion = null,
                overseerIsInstalled = false,
                overseerVersion = null,
                version = "64.0",
            )

        override suspend fun canUpdateGame(
            server: Server,
            steamCmdPath: String?,
        ) = Result.success(false)

        override suspend fun getLatestApiVersion() = Result.success(Version.parse("1.0.0"))

        override fun getCurrentApiVersion(server: Server): Version? = null

        override fun getCurrentOverseerVersion(server: Server): Version? = null

        override fun isApiInstalled(server: Server) = false

        override fun isOverseerInstalled(server: Server) = false

        override fun getOverseerVersionString(server: Server): String? = null
    }

    private class FakeMetrics : MetricsCoordinator {
        override val capacity = HostCapacity(16, 64L shl 30)

        override fun history(server: Server) =
            MutableStateFlow(
                List(90) {
                    MetricsSample(
                        timeMillis = it * 10_000L,
                        cpuPercent = 30 + 8 * sin(it / 7.0),
                        memoryBytes = (9L shl 30) + (it % 30) * (1L shl 24),
                        players = (9 + 3 * sin(it / 11.0)).toInt(),
                    )
                },
            )

        override fun removeServer(serverId: Uuid) = Unit

        override fun shutdown() = Unit
    }

    private class FakeLogs : LogTailPort {
        override fun tailServerLog(server: Server): Flow<String> = flowOf("Server started")
    }

    private companion object {
        const val DOCS_HEIGHT = 680
        val MOD_INI =
            """
            [MyMod]
            SpawnBoost=2
            """.trimIndent()
        const val COPY_HEIGHT = 900
        const val COPY_WIDTH = 1200
        const val FEWER_PLAYERS = 5
        const val ONBOARDING_HEIGHT = 672
        const val ONBOARDING_WIDTH = 960
        const val TALL_HEIGHT = 2600
        const val NARROW_WIDTH = 760
        const val WIDE_WIDTH = 2000
        const val FRAMES = 30
        const val FRAME_NANOS = 16_000_000L
        const val FRAME_MILLIS = 20L
    }
}
