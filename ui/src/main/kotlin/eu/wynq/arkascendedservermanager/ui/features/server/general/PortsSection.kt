package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.port_clash_fix
import arkascendedservermanager.ui.generated.resources.port_clash_format
import arkascendedservermanager.ui.generated.resources.port_clash_title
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
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.portClashes
import eu.wynq.arkascendedservermanager.appapi.server.withFreePorts
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.Validated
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
        PortClashAlert(component, this)
        Validated(Administration::serverPort) { error ->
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
                error = error,
            )
        }
        Validated(Administration::queryPort) { error ->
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
                error = error,
            )
        }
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
        Validated(Administration::rconPort) { error ->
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
                error = error && settings.administration.rconEnabled,
                enabled = settings.administration.rconEnabled,
            )
        }
        Validated(ServerSettings::rconServerGameLogBuffer) { error ->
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
                error = error,
                enabled = settings.administration.rconEnabled,
            )
        }
    }
}

@Composable
private fun PortClashAlert(
    component: ServerComponent,
    server: Server,
) {
    val servers by component.servers.collectAsState()
    val others = servers.values.filter { it.id != server.id }
    val clashes = portClashes(others + server).filter { clash -> clash.servers.any { it.id == server.id } }
    if (clashes.isEmpty()) return

    val names =
        clashes
            .flatMap { it.servers }
            .filter { it.id != server.id }
            .map { it.profileName }
            .distinct()
    val fix = stringResource(Res.string.port_clash_fix)
    Alert(
        stringResource(Res.string.port_clash_title),
        description =
            stringResource(
                Res.string.port_clash_format,
                clashes.joinToString { it.port.toString() },
                names.joinToString(),
            ),
        tone = Tone.Warning,
        actions = {
            Button(
                fix,
                {
                    component.updateServerAdministrationSettings { administration ->
                        administration.withFreePorts(others.map { it.settings.administration })
                    }
                },
                variant = ButtonVariant.Outline,
                size = ControlSize.Sm,
            )
        },
    )
}
