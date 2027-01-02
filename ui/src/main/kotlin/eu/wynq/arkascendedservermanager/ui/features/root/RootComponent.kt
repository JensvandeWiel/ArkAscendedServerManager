@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.root

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.page_all_servers
import arkascendedservermanager.ui.generated.resources.page_clusters
import arkascendedservermanager.ui.generated.resources.page_servers
import arkascendedservermanager.ui.generated.resources.page_settings
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.rotaros.rui.icons.RuiIcons
import eu.wynq.arkascendedservermanager.ui.features.clusters.AllServersScreen
import eu.wynq.arkascendedservermanager.ui.features.clusters.ClustersComponent
import eu.wynq.arkascendedservermanager.ui.features.clusters.ClustersScreen
import eu.wynq.arkascendedservermanager.ui.features.onboarding.Onboarding
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import eu.wynq.arkascendedservermanager.ui.features.servers.ServersComponent
import eu.wynq.arkascendedservermanager.ui.features.servers.ServersScreen
import eu.wynq.arkascendedservermanager.ui.features.settings.SettingsComponent
import eu.wynq.arkascendedservermanager.ui.features.settings.SettingsScreen
import eu.wynq.arkascendedservermanager.ui.theme.AasmIcons
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class RootComponent(
    context: ComponentContext,
    val onboarding: Onboarding = Onboarding(),
) : ComponentContext by context {
    private val logger = KotlinLogging.logger {}

    sealed class Child {
        class Servers(
            val component: ServersComponent,
        ) : Child()

        class Settings(
            val component: SettingsComponent,
        ) : Child()

        class Server(
            val component: ServerComponent,
        ) : Child()

        class Clusters(
            val component: ClustersComponent,
        ) : Child()

        class AllServers(
            val component: ClustersComponent,
        ) : Child()
    }

    // 4. The Type-Safe Configuration
    @Serializable
    sealed class Config {
        @Serializable
        object Servers : Config()

        @Serializable
        object Settings : Config()

        @Serializable
        data class Server(
            val serverId: String,
        ) : Config()

        object Clusters : Config()

        @Serializable
        object AllServers : Config()
    }

    val pages: List<Page<out Child>> =
        listOf(
            Page<Child.Servers>(
                title = Res.string.page_servers,
                config = Config.Servers,
                icon = AasmIcons.Server,
                section = PageSection.TOP,
                content = { child -> ServersScreen(child.component) },
            ),
            Page<Child.Clusters>(
                title = Res.string.page_clusters,
                config = Config.Clusters,
                icon = AasmIcons.Network,
                section = PageSection.TOP,
                content = { child -> ClustersScreen(child.component) },
            ),
            Page<Child.AllServers>(
                title = Res.string.page_all_servers,
                config = Config.AllServers,
                icon = RuiIcons.SlidersHorizontal,
                section = PageSection.TOP,
                content = { child -> AllServersScreen(child.component) },
            ),
            Page<Child.Settings>(
                title = Res.string.page_settings,
                config = Config.Settings,
                icon = RuiIcons.Settings,
                section = PageSection.BOTTOM,
                content = { child -> SettingsScreen(child.component) },
            ),
        )

    val topPages = pages.filter { it.section == PageSection.TOP }
    val bottomPages = pages.filter { it.section == PageSection.BOTTOM }

    private val pagesByConfig = pages.associateBy { it.config }

    private val navigation = StackNavigation<Config>()

    val stack: Value<ChildStack<*, Child>> =
        childStack(
            source = navigation,
            serializer = Config.serializer(),
            initialConfiguration = Config.Servers,
            childFactory = ::createChild,
        )

    private fun createChild(
        config: Config,
        context: ComponentContext,
    ): Child =
        when (config) {
            is Config.Servers ->
                Child.Servers(
                    component =
                        ServersComponent(
                            componentContext = context,
                            onOpenServer = ::openServer,
                        ),
                )
            is Config.Settings ->
                Child.Settings(
                    component = SettingsComponent(context),
                )
            is Config.Server -> {
                val parsedServerId =
                    try {
                        Uuid.parse(config.serverId)
                    } catch (_: IllegalArgumentException) {
                        logger.warn { "Invalid server UUID in navigation config: ${config.serverId}" }
                        return createChild(Config.Servers, context)
                    }

                Child.Server(
                    component =
                        ServerComponent(
                            componentContext = context,
                            serverId = parsedServerId,
                            onServerDeleted = ::onServerDeleted,
                            onShowServers = { navigateTo(Config.Servers) },
                            onShowServer = ::openServer,
                        ),
                )
            }
            Config.AllServers ->
                Child.AllServers(
                    component = ClustersComponent(context, onOpenServer = ::openServer),
                )
            Config.Clusters ->
                Child.Clusters(
                    component = ClustersComponent(context, onOpenServer = ::openServer),
                )
        }

    fun pageFor(config: Config): Page<out Child>? = pagesByConfig[config]

    private val _leaveRequest = MutableValue(LeaveRequest())
    val leaveRequest: Value<LeaveRequest> get() = _leaveRequest

    fun navigateTo(config: Config) {
        if (currentActive(config)) return
        leaveActivePage { navigation.bringToFront(config) }
    }

    /** Runs [leave] at once, or after the user decided what to do with the active page's changes. */
    fun leaveActivePage(leave: () -> Unit) {
        val page: UnsavedChanges? =
            when (val active = stack.value.active.instance) {
                is Child.Server -> active.component.unsaved
                is Child.Settings -> active.component
                else -> null
            }
        if (page?.hasUnsavedChanges() == true) {
            _leaveRequest.value = LeaveRequest(page, leave)
        } else {
            leave()
        }
    }

    fun saveAndLeave() {
        val request = _leaveRequest.value
        request.page?.saveChanges()
        _leaveRequest.value = LeaveRequest()
        // A failed save leaves the page dirty, with its error in sight.
        if (request.page?.hasUnsavedChanges() == false) request.leave()
    }

    fun discardAndLeave() {
        val request = _leaveRequest.value
        request.page?.discardChanges()
        _leaveRequest.value = LeaveRequest()
        request.leave()
    }

    fun cancelLeave() {
        _leaveRequest.value = LeaveRequest()
    }

    fun onServerDeleted(uuid: Uuid) {
        navigation.navigate { stack ->
            stack.filterNot { it is Config.Server && it.serverId == uuid.toString() }
        }
        navigation.bringToFront(Config.Servers)
    }

    fun openServer(serverId: Uuid) = navigateTo(Config.Server(serverId.toString()))

    fun currentActive(config: Config) = stack.value.active.configuration == config
}
