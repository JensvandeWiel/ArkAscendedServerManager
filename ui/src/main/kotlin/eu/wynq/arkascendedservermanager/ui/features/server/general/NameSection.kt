package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_group_identity
import arkascendedservermanager.ui.generated.resources.server_details_server_name_hint
import arkascendedservermanager.ui.generated.resources.server_details_server_name_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.ini.SessionSettings
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.Validated
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource

@Composable
fun NameSection(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val serverNameLabel = stringResource(Res.string.server_details_server_name_label)
    val serverNameHint = stringResource(Res.string.server_details_server_name_hint)

    model.server?.run {
        SectionHeader(stringResource(Res.string.server_details_group_identity))
        Validated(SessionSettings::sessionName) { error ->
            FormTextField(
                value = gameUserSettings.sessionSettings.sessionName,
                onValueChange = { newValue ->
                    component.updateServerGameUserSettings {
                        it.copy(sessionSettings = it.sessionSettings.copy(sessionName = newValue))
                    }
                },
                label = serverNameLabel,
                hint = serverNameHint,
                error = error,
            )
        }
    }
}
