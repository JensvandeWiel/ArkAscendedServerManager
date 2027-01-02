package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_install_server
import arkascendedservermanager.ui.generated.resources.action_update_server
import arkascendedservermanager.ui.generated.resources.action_validate_server
import arkascendedservermanager.ui.generated.resources.clusters_none
import arkascendedservermanager.ui.generated.resources.overview_api
import arkascendedservermanager.ui.generated.resources.overview_check_again
import arkascendedservermanager.ui.generated.resources.overview_cluster
import arkascendedservermanager.ui.generated.resources.overview_component_actions
import arkascendedservermanager.ui.generated.resources.overview_components
import arkascendedservermanager.ui.generated.resources.overview_edit
import arkascendedservermanager.ui.generated.resources.overview_enable_api
import arkascendedservermanager.ui.generated.resources.overview_game
import arkascendedservermanager.ui.generated.resources.overview_install_failed
import arkascendedservermanager.ui.generated.resources.overview_logs_need_api
import arkascendedservermanager.ui.generated.resources.overview_map
import arkascendedservermanager.ui.generated.resources.overview_map_format
import arkascendedservermanager.ui.generated.resources.overview_newer
import arkascendedservermanager.ui.generated.resources.overview_not_installed
import arkascendedservermanager.ui.generated.resources.overview_overseer
import arkascendedservermanager.ui.generated.resources.overview_ports
import arkascendedservermanager.ui.generated.resources.overview_ports_format
import arkascendedservermanager.ui.generated.resources.overview_ports_rcon_format
import arkascendedservermanager.ui.generated.resources.overview_setup
import arkascendedservermanager.ui.generated.resources.overview_unchecked
import arkascendedservermanager.ui.generated.resources.overview_up_to_date
import arkascendedservermanager.ui.generated.resources.overview_validate
import arkascendedservermanager.ui.generated.resources.server_details_asa_api_label
import arkascendedservermanager.ui.generated.resources.server_details_cluster_label
import arkascendedservermanager.ui.generated.resources.server_details_logs_group
import arkascendedservermanager.ui.generated.resources.server_details_official_map_label
import arkascendedservermanager.ui.generated.resources.server_details_progress_busy
import arkascendedservermanager.ui.generated.resources.server_details_progress_committing
import arkascendedservermanager.ui.generated.resources.server_details_progress_downloading
import arkascendedservermanager.ui.generated.resources.server_details_progress_format
import arkascendedservermanager.ui.generated.resources.server_details_progress_installing_api
import arkascendedservermanager.ui.generated.resources.server_details_progress_installing_steamcmd
import arkascendedservermanager.ui.generated.resources.server_details_progress_preallocating
import arkascendedservermanager.ui.generated.resources.server_details_progress_preparing
import arkascendedservermanager.ui.generated.resources.server_details_progress_reconfiguring
import arkascendedservermanager.ui.generated.resources.server_details_progress_updating_steamcmd
import arkascendedservermanager.ui.generated.resources.server_details_progress_validating
import arkascendedservermanager.ui.generated.resources.server_details_server_port_label
import arkascendedservermanager.ui.generated.resources.server_details_version_value_format
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.LogView
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Progress
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.components.rememberLogViewState
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.GameInstallPhase
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.UpdateStatus
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.helpers.PowerStatePresentation
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val PERCENT = 100
private const val VERSION_WIDTH = 8f
private const val STATUS_WIDTH = 14f
private const val SETUP_NAME_WIDTH = 5f

@Composable
fun InfoTabContent(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val status by component.installation.installStatus.collectAsState()

    LaunchedEffect(model.server) { component.installation.checkUpdateAvailable() }
    LaunchedEffect(status) {
        if (status is InstallProgressSnapshot.Done) {
            component.installation.refreshInstallationInfo()
            component.installation.checkUpdateAvailable()
        }
    }

    ScrollArea(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(end = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            Performance(component)
            Components(component)
            InstallState(status)
            Setup(component)
            ServerLog(component)
        }
    }
}

@Composable
private fun Components(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val asaApi = model.server?.asaApi == true

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading(stringResource(Res.string.overview_components), Modifier.weight(1f), HeadingScale.Sm)
            InstallButtons(component)
        }
        ItemList(stringResource(Res.string.overview_components)) {
            ComponentRow(
                stringResource(Res.string.overview_game),
                installed = model.isInstalled,
                version = model.version,
                update = model.hasUpdateAvailable,
                divider = asaApi,
            )
            if (asaApi) {
                ComponentRow(
                    stringResource(Res.string.overview_api),
                    installed = model.apiIsInstalled,
                    version = model.apiVersion,
                    update = model.apiUpdateStatus,
                )
                ComponentRow(
                    stringResource(Res.string.overview_overseer),
                    installed = model.isOverseerInstalled,
                    version = model.overseerVersion,
                    update = model.overseerUpdateStatus,
                    divider = false,
                )
            }
        }
    }
}

@Composable
private fun ComponentRow(
    name: String,
    installed: Boolean?,
    version: String?,
    update: UpdateStatus,
    divider: Boolean = true,
) {
    ListItem(
        title = name,
        divider = divider,
        end = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    version?.let { stringResource(Res.string.server_details_version_value_format, it) } ?: "—",
                    Modifier.width(rem(VERSION_WIDTH)),
                    variant = TextVariant.Muted,
                )
                Row(Modifier.width(rem(STATUS_WIDTH))) {
                    when {
                        installed == false ->
                            Message(stringResource(Res.string.overview_not_installed), tone = Tone.Error)
                        installed == null || update == UpdateStatus.Unknown ->
                            Message(stringResource(Res.string.overview_unchecked))
                        update == UpdateStatus.Available ->
                            Message(stringResource(Res.string.overview_newer), tone = Tone.Warning)
                        else -> Message(stringResource(Res.string.overview_up_to_date), tone = Tone.Success)
                    }
                }
            }
        },
    )
}

@Composable
private fun InstallButtons(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val status by component.installation.installStatus.collectAsState()
    val powerState by component.power.serverPowerState.collectAsState()
    val enabled = component.installation.canUpdateOrInstallServer(powerState, status)
    val actions = stringResource(Res.string.overview_component_actions)
    val validate = stringResource(Res.string.overview_validate)
    val checkAgain = stringResource(Res.string.overview_check_again)
    val label =
        PowerStatePresentation.updateButtonText(
            isInstalled = model.isInstalled,
            gameUpdateStatus = model.hasUpdateAvailable,
            apiUpdateStatus = model.apiUpdateStatus,
            overseerUpdateStatus = model.overseerUpdateStatus,
            apiIsInstalled = model.apiIsInstalled,
            isAsaApiEnabled = model.server?.asaApi == true,
            installLabel = stringResource(Res.string.action_install_server),
            updateLabel = stringResource(Res.string.action_update_server),
            validateLabel = stringResource(Res.string.action_validate_server),
        )
    val validateLabel = stringResource(Res.string.action_validate_server)
    val variant = if (label == validateLabel) ButtonVariant.Outline else ButtonVariant.Accent
    ButtonGroup(actions, variant = variant, size = ControlSize.Sm) {
        Button(label, component.installation::startInstall, enabled = enabled)
        Menu(
            trigger = {
                IconButton(RuiIcons.ChevronDown, actions, it::toggle, variant = variant)
            },
        ) {
            MenuItem(validate, component.installation::startInstall, enabled = enabled)
            MenuItem(checkAgain, { component.installation.refreshInfo() })
        }
    }
}

@Composable
private fun InstallState(status: InstallProgressSnapshot) {
    when (status) {
        InstallProgressSnapshot.Preparing ->
            InstallProgress(stringResource(Res.string.server_details_progress_preparing), null)
        InstallProgressSnapshot.InstallingApi ->
            InstallProgress(stringResource(Res.string.server_details_progress_installing_api), null)
        is InstallProgressSnapshot.InstallingGame -> GameProgress(status)
        is InstallProgressSnapshot.Failed ->
            Alert(
                title = stringResource(Res.string.overview_install_failed),
                description = status.reason,
                tone = Tone.Error,
            )
        InstallProgressSnapshot.Done, InstallProgressSnapshot.Idle -> Unit
    }
}

@Composable
private fun GameProgress(status: InstallProgressSnapshot.InstallingGame) {
    val label =
        when (status.phase) {
            GameInstallPhase.STEAMCMD_UPDATING -> Res.string.server_details_progress_updating_steamcmd
            GameInstallPhase.STEAMCMD_INSTALLING -> Res.string.server_details_progress_installing_steamcmd
            GameInstallPhase.DOWNLOADING -> Res.string.server_details_progress_downloading
            GameInstallPhase.VALIDATING -> Res.string.server_details_progress_validating
            GameInstallPhase.RECONFIGURING -> Res.string.server_details_progress_reconfiguring
            GameInstallPhase.PREALLOCATING -> Res.string.server_details_progress_preallocating
            GameInstallPhase.COMMITTING -> Res.string.server_details_progress_committing
            GameInstallPhase.OTHER -> Res.string.server_details_progress_busy
        }
    val unmeasured = status.phase in listOf(GameInstallPhase.STEAMCMD_INSTALLING, GameInstallPhase.OTHER)
    InstallProgress(
        stringResource(label),
        if (unmeasured) null else (status.progressPercent ?: 0f) / PERCENT,
    )
}

/** A bar without an end when [progress] is unknown. */
@Composable
private fun InstallProgress(
    text: String,
    progress: Float?,
) {
    Progress(
        label =
            progress?.let {
                stringResource(Res.string.server_details_progress_format, text, (it * PERCENT).toInt())
            } ?: text,
        modifier = Modifier.fillMaxWidth(),
        value = progress,
        valueText = null,
    )
}

@Composable
private fun Setup(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val server = model.server ?: return
    val administration = server.settings.administration
    val edit = stringResource(Res.string.overview_edit)
    val goTo = rememberGoToSetting(component)
    val mapSetting = stringResource(Res.string.server_details_official_map_label)
    val portSetting = stringResource(Res.string.server_details_server_port_label)
    val clusterSetting = stringResource(Res.string.server_details_cluster_label)

    @Composable
    fun row(
        title: String,
        value: String,
        tab: ServerDetailsTab,
        setting: String,
        divider: Boolean = true,
    ) {
        ListItem(
            title = value,
            start = { Text(title, Modifier.width(rem(SETUP_NAME_WIDTH)), variant = TextVariant.Muted) },
            divider = divider,
            end = {
                Button(
                    edit,
                    { goTo(tab, setting) },
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                )
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Heading(stringResource(Res.string.overview_setup), scale = HeadingScale.Sm)
        ItemList(stringResource(Res.string.overview_setup)) {
            row(
                stringResource(Res.string.overview_map),
                stringResource(
                    Res.string.overview_map_format,
                    administration.map,
                    server.gameUserSettings.serverSettings.activeMods.size,
                ),
                ServerDetailsTab.MAP_AND_MODS,
                mapSetting,
            )
            row(
                stringResource(Res.string.overview_ports),
                if (administration.rconEnabled) {
                    stringResource(
                        Res.string.overview_ports_rcon_format,
                        administration.serverPort,
                        administration.queryPort,
                        administration.rconPort,
                    )
                } else {
                    stringResource(
                        Res.string.overview_ports_format,
                        administration.serverPort,
                        administration.queryPort,
                    )
                },
                ServerDetailsTab.GENERAL,
                portSetting,
            )
            row(
                stringResource(Res.string.overview_cluster),
                server.cluster?.name ?: stringResource(Res.string.clusters_none),
                ServerDetailsTab.TRANSFERS,
                clusterSetting,
                divider = false,
            )
        }
    }
}

@Composable
private fun ServerLog(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val powerState by component.power.serverPowerState.collectAsState()
    val hasApi = model.server?.asaApi == true
    val label = stringResource(Res.string.server_details_logs_group)
    val view = rememberLogViewState()
    val goTo = rememberGoToSetting(component)
    val apiSetting = stringResource(Res.string.server_details_asa_api_label)

    LaunchedEffect(powerState) {
        if (powerState == PowerState.Stopped) component.logs.clear()
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Heading(label, Modifier.weight(1f), HeadingScale.Sm)
            if (!hasApi) {
                Button(
                    stringResource(Res.string.overview_enable_api),
                    { goTo(ServerDetailsTab.PROFILE, apiSetting) },
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                )
            }
        }
        LogView(
            buffer = component.logs.log,
            label = label,
            query = view.query,
            onQueryChange = { view.query = it },
            follow = view.follow,
            onFollowChange = { view.follow = it },
            modifier = Modifier.fillMaxWidth(),
            empty = if (hasApi) "" else stringResource(Res.string.overview_logs_need_api),
        )
    }
}

/** Opens the category of a setting and puts the focus on it, as picking it in the search does. */
@Composable
private fun rememberGoToSetting(component: ServerComponent): (ServerDetailsTab, String) -> Unit {
    val navigation = LocalOptionSearchNavigation.current
    return { tab, label ->
        navigation?.select(tab.name, label)
        component.selectTab(tab)
    }
}
