package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_game_port_hint
import arkascendedservermanager.ui.generated.resources.server_details_group_ports
import arkascendedservermanager.ui.generated.resources.server_details_query_port_hint
import arkascendedservermanager.ui.generated.resources.server_details_query_port_label
import arkascendedservermanager.ui.generated.resources.server_details_rcon_hint
import arkascendedservermanager.ui.generated.resources.server_details_rcon_label
import arkascendedservermanager.ui.generated.resources.server_details_rcon_port_hint
import arkascendedservermanager.ui.generated.resources.server_details_rcon_port_label
import arkascendedservermanager.ui.generated.resources.server_details_rcon_server_game_log_buffer_hint
import arkascendedservermanager.ui.generated.resources.server_details_rcon_server_game_log_buffer_label
import arkascendedservermanager.ui.generated.resources.server_details_server_port_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource

@Composable
fun PortsSection(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val portsGroupLabel = stringResource(Res.string.server_details_group_ports)
    val serverPortLabel = stringResource(Res.string.server_details_server_port_label)
    val queryPortLabel = stringResource(Res.string.server_details_query_port_label)
    val queryPortHint = stringResource(Res.string.server_details_query_port_hint)
    val rconLabel = stringResource(Res.string.server_details_rcon_label)
    val rconHint = stringResource(Res.string.server_details_rcon_hint)
    val rconPortLabel = stringResource(Res.string.server_details_rcon_port_label)
    val rconPortHint = stringResource(Res.string.server_details_rcon_port_hint)
    val rconServerGameLogBufferLabel = stringResource(Res.string.server_details_rcon_server_game_log_buffer_label)
    val rconServerGameLogBufferHint = stringResource(Res.string.server_details_rcon_server_game_log_buffer_hint)

    model.server?.run {
        SectionHeader(portsGroupLabel)
        FormTextField(
            value = settings.administration.serverPort.toString(),
            onValueChange = { newValue ->
                val port = newValue.toIntOrNull()
                if (port != null) {
                    component.updateServerAdministrationSettings {
                        it.copy(serverPort = port)
                    }
                }
            },
            label = serverPortLabel,
            hint = stringResource(Res.string.server_details_game_port_hint, settings.administration.peerPort),
            error =
                !settings.administration.validateServerPort() || !settings.administration.validatePeerPort(),
        )
        FormTextField(
            value = settings.administration.queryPort.toString(),
            onValueChange = { newValue ->
                val port = newValue.toIntOrNull()
                if (port != null) {
                    component.updateServerAdministrationSettings {
                        it.copy(queryPort = port)
                    }
                }
            },
            label = queryPortLabel,
            hint = queryPortHint,
            error = !settings.administration.validateQueryPort(),
        )
        CheckboxSectionHeader(
            checked = settings.administration.rconEnabled,
            onCheckedChange = { enabled ->
                component.updateServerAdministrationSettings {
                    it.copy(rconEnabled = enabled)
                }
            },
            label = rconLabel,
            hint = rconHint,
        )
        FormTextField(
            value = settings.administration.rconPort.toString(),
            onValueChange = { newValue ->
                val port = newValue.toIntOrNull()
                if (port != null) {
                    component.updateServerAdministrationSettings {
                        it.copy(rconPort = port)
                    }
                }
            },
            label = rconPortLabel,
            hint = rconPortHint,
            error =
                if (settings.administration.rconEnabled) {
                    !settings.administration.validateRconPort()
                } else {
                    false
                },
            enabled = settings.administration.rconEnabled,
        )
        FormTextField(
            value = gameUserSettings.serverSettings.rconServerGameLogBuffer.toString(),
            onValueChange = { newValue: String ->
                val buffer = newValue.toIntOrNull()
                if (buffer != null) {
                    component.updateServerGameUserSettings {
                        it.copy(serverSettings = it.serverSettings.copy(rconServerGameLogBuffer = buffer))
                    }
                }
            },
            label = rconServerGameLogBufferLabel,
            hint = rconServerGameLogBufferHint,
            error = !gameUserSettings.serverSettings.validateRconServerGameLogBuffer(),
            enabled = settings.administration.rconEnabled,
        )
    }
}
