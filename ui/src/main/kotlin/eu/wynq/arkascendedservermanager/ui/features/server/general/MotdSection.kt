package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_group_motd
import arkascendedservermanager.ui.generated.resources.server_details_motd_duration_hint
import arkascendedservermanager.ui.generated.resources.server_details_motd_duration_label
import arkascendedservermanager.ui.generated.resources.server_details_motd_message_hint
import arkascendedservermanager.ui.generated.resources.server_details_motd_message_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.ini.MessageOfTheDay
import eu.wynq.arkascendedservermanager.ui.components.FormSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormTextarea
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.Validated
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource

@Composable
fun MotdSection(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val motdGroupLabel = stringResource(Res.string.server_details_group_motd)
    val motdMessageLabel = stringResource(Res.string.server_details_motd_message_label)
    val motdMessageHint = stringResource(Res.string.server_details_motd_message_hint)
    val motdDurationLabel = stringResource(Res.string.server_details_motd_duration_label)
    val motdDurationHint = stringResource(Res.string.server_details_motd_duration_hint)

    model.server?.run {
        SectionHeader(motdGroupLabel)
        FormTextarea(
            value = gameUserSettings.messageOfTheDay.message,
            onValueChange = { newValue ->
                component.updateServerGameUserSettings {
                    it.copy(messageOfTheDay = it.messageOfTheDay.copy(message = newValue))
                }
            },
            label = motdMessageLabel,
            hint = motdMessageHint,
        )
        Validated(MessageOfTheDay::duration) { error ->
            FormSliderField(
                value = gameUserSettings.messageOfTheDay.duration,
                onValueChange = { newValue ->
                    component.updateServerGameUserSettings {
                        it.copy(messageOfTheDay = it.messageOfTheDay.copy(duration = newValue))
                    }
                },
                label = motdDurationLabel,
                valueRange = 0..120,
                hint = motdDurationHint,
                allowOutsideRange = true,
                showManualInput = true,
                error = error,
            )
        }
    }
}
