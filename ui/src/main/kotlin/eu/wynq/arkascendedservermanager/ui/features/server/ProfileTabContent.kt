package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_asa_api_hint
import arkascendedservermanager.ui.generated.resources.server_details_asa_api_label
import arkascendedservermanager.ui.generated.resources.server_details_group_profile
import arkascendedservermanager.ui.generated.resources.server_details_installation_path_hint
import arkascendedservermanager.ui.generated.resources.server_details_installation_path_label
import arkascendedservermanager.ui.generated.resources.server_details_profile_name_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.ScrollArea
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.Validated
import eu.wynq.arkascendedservermanager.ui.components.optionScrollState
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@Composable
fun ProfileTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val profileGroupLabel = stringResource(Res.string.server_details_group_profile)
    val profileNameLabel = stringResource(Res.string.server_details_profile_name_label)
    val installationPathLabel = stringResource(Res.string.server_details_installation_path_label)
    val installationPathHint = stringResource(Res.string.server_details_installation_path_hint)
    val asaApiLabel = stringResource(Res.string.server_details_asa_api_label)
    val asaApiHint = stringResource(Res.string.server_details_asa_api_hint)

    CategoryTitle(ServerDetailsTab.PROFILE)
    ScrollArea(vertical = optionScrollState()) {
        Column(
            modifier = Modifier.padding(end = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            model.server?.run {
                SectionHeader(profileGroupLabel)
                Validated(Server::profileName) { error ->
                    FormTextField(
                        value = profileName,
                        onValueChange = { newValue ->
                            component.updateServer {
                                it.copy(profileName = newValue)
                            }
                        },
                        label = profileNameLabel,
                        error = error,
                    )
                }
                Validated(Server::installationLocation) { error ->
                    FormTextField(
                        value = installationLocation,
                        onValueChange = { newValue ->
                            component.updateServer {
                                it.copy(installationLocation = newValue)
                            }
                        },
                        label = installationPathLabel,
                        hint = installationPathHint,
                        error = error,
                    )
                }
                FormCheckboxField(
                    asaApi,
                    onCheckedChange = { newValue ->
                        component.updateServer {
                            it.copy(asaApi = newValue)
                        }
                    },
                    label = asaApiLabel,
                    hint = asaApiHint,
                )
            }
        }
    }
}
