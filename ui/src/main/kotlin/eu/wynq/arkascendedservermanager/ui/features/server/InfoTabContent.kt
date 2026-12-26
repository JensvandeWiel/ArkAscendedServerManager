@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_install_server
import arkascendedservermanager.ui.generated.resources.action_kill_server
import arkascendedservermanager.ui.generated.resources.action_refresh_info
import arkascendedservermanager.ui.generated.resources.action_start_server
import arkascendedservermanager.ui.generated.resources.action_stop_server
import arkascendedservermanager.ui.generated.resources.action_update_server
import arkascendedservermanager.ui.generated.resources.action_validate_server
import arkascendedservermanager.ui.generated.resources.server_details_api_not_installed
import arkascendedservermanager.ui.generated.resources.server_details_api_update_status_label
import arkascendedservermanager.ui.generated.resources.server_details_api_version_label
import arkascendedservermanager.ui.generated.resources.server_details_installation_info_group
import arkascendedservermanager.ui.generated.resources.server_details_installation_status_installed
import arkascendedservermanager.ui.generated.resources.server_details_installation_status_label
import arkascendedservermanager.ui.generated.resources.server_details_installation_status_not_installed
import arkascendedservermanager.ui.generated.resources.server_details_logs_group
import arkascendedservermanager.ui.generated.resources.server_details_not_enabled
import arkascendedservermanager.ui.generated.resources.server_details_overseer_update_status_label
import arkascendedservermanager.ui.generated.resources.server_details_overseer_version_label
import arkascendedservermanager.ui.generated.resources.server_details_power_state_label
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
import arkascendedservermanager.ui.generated.resources.server_details_unknown_short
import arkascendedservermanager.ui.generated.resources.server_details_update_status_available
import arkascendedservermanager.ui.generated.resources.server_details_update_status_label
import arkascendedservermanager.ui.generated.resources.server_details_update_status_up_to_date
import arkascendedservermanager.ui.generated.resources.server_details_version_label
import arkascendedservermanager.ui.generated.resources.server_details_version_placeholder
import arkascendedservermanager.ui.generated.resources.server_details_version_value_format
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.GameInstallPhase
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.core.managers.PowerState
import eu.wynq.arkascendedservermanager.core.managers.UpdateStatus
import eu.wynq.arkascendedservermanager.ui.helpers.PowerStatePresentation
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.GroupHeader
import org.jetbrains.jewel.ui.component.HorizontalProgressBar
import org.jetbrains.jewel.ui.component.IconActionButton
import org.jetbrains.jewel.ui.component.IndeterminateHorizontalProgressBar
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.icons.AllIconsKeys
import org.jetbrains.jewel.ui.typography

@Composable
fun InfoTabContent(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    InstallationInfo(component)
    if (model.server?.asaApi == true) {
        LogsSection(component)
    }
}

@Composable
fun InstallProgress(
    text: String,
    progress: Float,
    indeterminate: Boolean = false,
    modifier: Modifier = Modifier.Companion,
) = Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    if (indeterminate) {
        IndeterminateHorizontalProgressBar(Modifier.weight(1f).padding(end = 8.dp))
    } else {
        HorizontalProgressBar(progress, Modifier.weight(1f).padding(end = 8.dp))
    }
    val progressText = stringResource(Res.string.server_details_progress_format, text, (progress * 100).toInt())
    Text(progressText)
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(label, style = JewelTheme.typography.labelTextStyle, color = JewelTheme.globalColors.text.disabled)
        Text(value)
    }
}

@Composable
private fun StatusCell(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(label, style = JewelTheme.typography.labelTextStyle, color = JewelTheme.globalColors.text.disabled)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .size(8.dp)
                        .background(color, shape = RoundedCornerShape(50)),
            )
            Text(value)
        }
    }
}

@Composable
fun InstallationInfo(component: ServerComponent) {
    val model by component.model.subscribeAsState()
    val status by component.installStatus.collectAsState()
    val powerState by component.serverPowerState.collectAsState()
    val isAsaApiEnabled = model.server?.asaApi ?: model.initialServer?.asaApi ?: false
    val installationInfoGroup = stringResource(Res.string.server_details_installation_info_group)
    val installationStatusLabel = stringResource(Res.string.server_details_installation_status_label)
    val powerStateLabel = stringResource(Res.string.server_details_power_state_label)
    val installedStatus = stringResource(Res.string.server_details_installation_status_installed)
    val notInstalledStatus = stringResource(Res.string.server_details_installation_status_not_installed)
    val versionLabel = stringResource(Res.string.server_details_version_label)
    val apiVersionLabel = stringResource(Res.string.server_details_api_version_label)
    val overseerVersionLabel = stringResource(Res.string.server_details_overseer_version_label)
    val versionPlaceholder = stringResource(Res.string.server_details_version_placeholder)
    val versionValueFormat = stringResource(Res.string.server_details_version_value_format)
    val apiNotInstalledStatus = stringResource(Res.string.server_details_api_not_installed)
    val notEnabledStatus = stringResource(Res.string.server_details_not_enabled)
    val unknownStatus = stringResource(Res.string.server_details_unknown_short)
    val preparingLabel = stringResource(Res.string.server_details_progress_preparing)
    val installingApiLabel = stringResource(Res.string.server_details_progress_installing_api)
    val updatingSteamCmdLabel = stringResource(Res.string.server_details_progress_updating_steamcmd)
    val installingSteamCmdLabel = stringResource(Res.string.server_details_progress_installing_steamcmd)
    val downloadingLabel = stringResource(Res.string.server_details_progress_downloading)
    val validatingLabel = stringResource(Res.string.server_details_progress_validating)
    val reconfiguringLabel = stringResource(Res.string.server_details_progress_reconfiguring)
    val preallocatingLabel = stringResource(Res.string.server_details_progress_preallocating)
    val committingLabel = stringResource(Res.string.server_details_progress_committing)
    val busyLabel = stringResource(Res.string.server_details_progress_busy)
    val installLabel = stringResource(Res.string.action_install_server)
    val updateLabel = stringResource(Res.string.action_update_server)
    val startServerLabel = stringResource(Res.string.action_start_server)
    val stopServerLabel = stringResource(Res.string.action_stop_server)
    val killServerLabel = stringResource(Res.string.action_kill_server)

    val updateStatusLabel = stringResource(Res.string.server_details_update_status_label)
    val apiUpdateStatusLabel = stringResource(Res.string.server_details_api_update_status_label)
    val overseerUpdateStatusLabel = stringResource(Res.string.server_details_overseer_update_status_label)
    val updateStatusAvailable = stringResource(Res.string.server_details_update_status_available)
    val updateStatusUpToDate = stringResource(Res.string.server_details_update_status_up_to_date)
    val validateLabel = stringResource(Res.string.action_validate_server)
    val refreshInfoLabel = stringResource(Res.string.action_refresh_info)

    val runningColor = Color(PowerStatePresentation.powerStateColorArgb(PowerState.Running))
    val startingColor = Color(PowerStatePresentation.powerStateColorArgb(PowerState.Starting))
    val stoppedColor = Color(PowerStatePresentation.powerStateColorArgb(PowerState.Stopped))
    val unknownColor = Color(PowerStatePresentation.powerStateColorArgb(PowerState.Unknown))

    val initialServer = model.server ?: model.initialServer
    val canStartServer =
        initialServer != null &&
            component.canStartServer(
                server = initialServer,
                powerState = powerState,
                installStatus = status,
            )
    val canStopServer = component.canStopServer(powerState, status)
    val canKillServer = component.canKillServer(powerState, status)
    val canUpdateServer = component.canUpdateOrInstallServer(powerState, status)

    LaunchedEffect(model.server) {
        component.checkUpdateAvailable()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GroupHeader(installationInfoGroup)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusCell(
                    installationStatusLabel,
                    when (model.isInstalled) {
                        true ->
                            if (isAsaApiEnabled) {
                                when (model.apiIsInstalled) {
                                    true -> installedStatus
                                    false -> apiNotInstalledStatus
                                    else -> unknownStatus
                                }
                            } else {
                                installedStatus
                            }

                        false -> notInstalledStatus
                        null -> unknownStatus
                    },
                    color =
                        when (model.isInstalled) {
                            true ->
                                if (isAsaApiEnabled) {
                                    when (model.apiIsInstalled) {
                                        true -> runningColor
                                        false -> stoppedColor
                                        else -> unknownColor
                                    }
                                } else {
                                    runningColor
                                }

                            false -> stoppedColor
                            null -> unknownColor
                        },
                )
                StatCell(
                    versionLabel,
                    when (model.isInstalled) {
                        true ->
                            if (model.version !=
                                null
                            ) {
                                versionValueFormat.format(model.version)
                            } else {
                                versionPlaceholder
                            }
                        false -> notInstalledStatus
                        null -> unknownStatus
                    },
                )
                StatusCell(
                    updateStatusLabel,
                    when (model.isInstalled) {
                        true ->
                            when (model.hasUpdateAvailable) {
                                UpdateStatus.Unknown -> unknownStatus
                                UpdateStatus.Available -> updateStatusAvailable
                                UpdateStatus.UpToDate -> updateStatusUpToDate
                            }
                        false -> notInstalledStatus
                        null -> unknownStatus
                    },
                    color =
                        when (model.isInstalled) {
                            true ->
                                when (model.hasUpdateAvailable) {
                                    UpdateStatus.Unknown -> unknownColor
                                    UpdateStatus.Available -> startingColor
                                    UpdateStatus.UpToDate -> runningColor
                                }
                            false -> stoppedColor
                            null -> unknownColor
                        },
                )
                StatCell(powerStateLabel, getPowerStateLabel(powerState))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCell(
                    apiVersionLabel,
                    if (!isAsaApiEnabled) {
                        notEnabledStatus
                    } else {
                        when (model.apiIsInstalled) {
                            true ->
                                if (model.apiVersion !=
                                    null
                                ) {
                                    versionValueFormat.format(model.apiVersion)
                                } else {
                                    versionPlaceholder
                                }
                            false -> notInstalledStatus
                            null -> unknownStatus
                        }
                    },
                )

                if (isAsaApiEnabled) {
                    StatusCell(
                        apiUpdateStatusLabel,
                        when (model.apiUpdateStatus) {
                            UpdateStatus.Unknown -> unknownStatus
                            UpdateStatus.Available -> updateStatusAvailable
                            UpdateStatus.UpToDate -> updateStatusUpToDate
                        },
                        color =
                            when (model.apiUpdateStatus) {
                                UpdateStatus.Unknown -> unknownColor
                                UpdateStatus.Available -> startingColor
                                UpdateStatus.UpToDate -> runningColor
                            },
                    )
                    StatCell(
                        overseerVersionLabel,
                        when (model.isOverseerInstalled) {
                            true ->
                                if (model.overseerVersion !=
                                    null
                                ) {
                                    versionValueFormat.format(model.overseerVersion)
                                } else {
                                    versionPlaceholder
                                }
                            false -> notInstalledStatus
                            null -> unknownStatus
                        },
                    )
                    StatusCell(
                        overseerUpdateStatusLabel,
                        when (model.overseerUpdateStatus) {
                            UpdateStatus.Unknown -> unknownStatus
                            UpdateStatus.Available -> updateStatusAvailable
                            UpdateStatus.UpToDate -> updateStatusUpToDate
                        },
                        color =
                            when (model.overseerUpdateStatus) {
                                UpdateStatus.Unknown -> unknownColor
                                UpdateStatus.Available -> startingColor
                                UpdateStatus.UpToDate -> runningColor
                            },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f)) {
                when (status) {
                    InstallProgressSnapshot.Preparing -> {
                        InstallProgress(preparingLabel, 0f, indeterminate = true, modifier = Modifier.fillMaxWidth())
                    }

                    InstallProgressSnapshot.InstallingApi -> {
                        InstallProgress(
                            installingApiLabel,
                            0f,
                            indeterminate = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is InstallProgressSnapshot.InstallingGame -> {
                        val gameStatus = status as InstallProgressSnapshot.InstallingGame
                        val progress = (gameStatus.progressPercent ?: 0f) / 100f
                        when (gameStatus.phase) {
                            GameInstallPhase.STEAMCMD_UPDATING ->
                                InstallProgress(
                                    updatingSteamCmdLabel,
                                    progress,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            GameInstallPhase.STEAMCMD_INSTALLING ->
                                InstallProgress(
                                    installingSteamCmdLabel,
                                    0f,
                                    indeterminate = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            GameInstallPhase.DOWNLOADING ->
                                InstallProgress(
                                    downloadingLabel,
                                    progress,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            GameInstallPhase.VALIDATING ->
                                InstallProgress(
                                    validatingLabel,
                                    progress,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            GameInstallPhase.RECONFIGURING ->
                                InstallProgress(
                                    reconfiguringLabel,
                                    progress,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            GameInstallPhase.PREALLOCATING ->
                                InstallProgress(
                                    preallocatingLabel,
                                    progress,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            GameInstallPhase.COMMITTING ->
                                InstallProgress(
                                    committingLabel,
                                    progress,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            GameInstallPhase.OTHER ->
                                InstallProgress(
                                    busyLabel,
                                    0f,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                        }
                    }

                    InstallProgressSnapshot.Done,
                    InstallProgressSnapshot.Idle,
                    is InstallProgressSnapshot.Failed,
                    -> Unit
                }
            }
            LaunchedEffect(status) {
                if (status is InstallProgressSnapshot.Done) {
                    component.refreshInstallationInfo()
                    component.checkUpdateAvailable()
                }
            }
            IconActionButton(
                AllIconsKeys.General.Refresh,
                onClick = component::refreshInfo,
                focusable = false,
                tooltipPlacement =
                    TooltipPlacement.ComponentRect(
                        Alignment.CenterStart,
                        Alignment.CenterStart,
                        offset = DpOffset((-6).dp, 0.dp),
                    ),
                contentDescription = refreshInfoLabel,
                tooltip = { Text(refreshInfoLabel) },
            )
            DefaultButton(onClick = component::startInstall, enabled = canUpdateServer) {
                Text(
                    PowerStatePresentation.updateButtonText(
                        isInstalled = model.isInstalled,
                        gameUpdateStatus = model.hasUpdateAvailable,
                        apiUpdateStatus = model.apiUpdateStatus,
                        overseerUpdateStatus = model.overseerUpdateStatus,
                        apiIsInstalled = model.apiIsInstalled,
                        isAsaApiEnabled = isAsaApiEnabled,
                        installLabel = installLabel,
                        updateLabel = updateLabel,
                        validateLabel = validateLabel,
                    ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Spacer(Modifier.weight(1f))
            DefaultButton(onClick = component::startServer, enabled = canStartServer) {
                Text(startServerLabel)
            }
            DefaultButton(onClick = component::stopServer, enabled = canStopServer) {
                Text(stopServerLabel)
            }
            DefaultButton(onClick = component::killServer, enabled = canKillServer) {
                Text(killServerLabel)
            }
        }
    }
}

@Composable
fun LogsSection(component: ServerComponent) {
    val logs by component.logs.collectAsState()
    val powerState by component.serverPowerState.collectAsState()
    val logsLabel = stringResource(Res.string.server_details_logs_group)

    GroupHeader(logsLabel)
    val listState = rememberLazyListState()
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { viewportHeightPx = it.height }
                .background(
                    if (isSystemInDarkTheme()) Color(0xff000000) else Color(0xffffffff),
                    shape = RoundedCornerShape(8.dp),
                ).padding(8.dp),
        ) {
            LazyColumn(
                state = listState,
                userScrollEnabled = false,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(logs) { line ->
                    Text(
                        line,
                        Modifier.fillMaxWidth(),
                        style = JewelTheme.typography.consoleTextStyle,
                    )
                }
            }
        }
        LaunchedEffect(logs.lastOrNull(), viewportHeightPx) {
            if (logs.isNotEmpty()) {
                listState.scrollToItem(logs.lastIndex)
            }
        }
        LaunchedEffect(powerState) {
            if (powerState == PowerState.Stopped) {
                component.clearLogs()
            }
        }
    }
}
