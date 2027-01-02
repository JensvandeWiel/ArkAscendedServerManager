package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_admin_password_hint
import arkascendedservermanager.ui.generated.resources.server_details_admin_password_label
import arkascendedservermanager.ui.generated.resources.server_details_group_passwords
import arkascendedservermanager.ui.generated.resources.server_details_server_password_hint
import arkascendedservermanager.ui.generated.resources.server_details_server_password_label
import arkascendedservermanager.ui.generated.resources.show_passwords
import arkascendedservermanager.ui.generated.resources.whitelist_only_hint
import arkascendedservermanager.ui.generated.resources.whitelist_only_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.Validated
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource

@Composable
fun PasswordsSection(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val groupLabel = stringResource(Res.string.server_details_group_passwords)
    val serverPasswordLabel = stringResource(Res.string.server_details_server_password_label)
    val serverPasswordHint = stringResource(Res.string.server_details_server_password_hint)
    val adminPasswordLabel = stringResource(Res.string.server_details_admin_password_label)
    val adminPasswordHint = stringResource(Res.string.server_details_admin_password_hint)

    var shown by remember { mutableStateOf(false) }
    val showLabel = stringResource(Res.string.show_passwords)

    model.server?.run {
        SectionHeader(groupLabel)
        FormCheckboxField(shown, onCheckedChange = { shown = it }, label = showLabel)
        Validated(Administration::serverPassword) { error ->
            FormTextField(
                value = settings.administration.serverPassword ?: "",
                onValueChange = { newValue ->
                    val normalizedPassword = newValue.trim().takeIf { it.isNotEmpty() }
                    component.updateServerAdministrationSettings {
                        it.copy(serverPassword = normalizedPassword)
                    }
                },
                label = serverPasswordLabel,
                secret = !shown,
                hint = serverPasswordHint,
                error = error,
            )
        }
        Validated(Administration::adminPassword) { error ->
            FormTextField(
                value = settings.administration.adminPassword,
                onValueChange = { newValue ->
                    component.updateServerAdministrationSettings {
                        it.copy(adminPassword = newValue.trim())
                    }
                },
                label = adminPasswordLabel,
                secret = !shown,
                hint = adminPasswordHint,
                error = error,
            )
        }
        FormCheckboxField(
            settings.options.exclusiveJoin,
            onCheckedChange = { checked -> component.updateServerOptions { it.copy(exclusiveJoin = checked) } },
            label = stringResource(Res.string.whitelist_only_label),
            hint = stringResource(Res.string.whitelist_only_hint),
        )
    }
}
