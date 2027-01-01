package eu.wynq.arkascendedservermanager.ui.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_save_settings
import arkascendedservermanager.ui.generated.resources.page_settings
import arkascendedservermanager.ui.generated.resources.settings_data_path
import arkascendedservermanager.ui.generated.resources.settings_data_path_hint
import arkascendedservermanager.ui.generated.resources.settings_steamcmd_path
import arkascendedservermanager.ui.generated.resources.settings_steamcmd_path_hint
import arkascendedservermanager.ui.generated.resources.settings_update_channel
import arkascendedservermanager.ui.generated.resources.settings_update_channel_hint
import arkascendedservermanager.ui.generated.resources.settings_update_channel_rc
import arkascendedservermanager.ui.generated.resources.settings_update_channel_stable
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.components.FormPathField
import eu.wynq.arkascendedservermanager.ui.components.FormSelectField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(component: SettingsComponent) {
    val model by component.model.subscribeAsState()
    val stableChannelLabel = stringResource(Res.string.settings_update_channel_stable)
    val rcChannelLabel = stringResource(Res.string.settings_update_channel_rc)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.large)) {
        PageHeader(stringResource(Res.string.page_settings)) {
            Button(
                text = stringResource(Res.string.action_save_settings),
                onClick = { component.saveSettings() },
                variant = ButtonVariant.Accent,
                size = ControlSize.Sm,
                enabled = model.isDirty(),
            )
        }
        Column(Modifier.widthIn(max = Spacing.formWidth), verticalArrangement = Arrangement.spacedBy(rem(1f))) {
            FormTextField(
                value = model.dataPath,
                onValueChange = component::onDataPathChanged,
                label = stringResource(Res.string.settings_data_path),
                hint = stringResource(Res.string.settings_data_path_hint),
                error = model.dataPathError,
            )
            FormPathField(
                value = model.steamCmdPath,
                onValueChange = component::onSteamCmdPathChanged,
                label = stringResource(Res.string.settings_steamcmd_path),
                hint = stringResource(Res.string.settings_steamcmd_path_hint),
                error = model.dataPathError,
            )
            FormSelectField(
                value = model.updateChannel,
                onValueChange = { channel ->
                    if (channel != null) component.onUpdateChannelChanged(channel)
                },
                options = UpdateChannel.entries,
                optionLabel = { channel ->
                    when (channel ?: UpdateChannel.STABLE) {
                        UpdateChannel.STABLE -> stableChannelLabel
                        UpdateChannel.RC -> rcChannelLabel
                    }
                },
                label = stringResource(Res.string.settings_update_channel),
                hint = stringResource(Res.string.settings_update_channel_hint),
                allowNone = false,
            )
        }
    }
}
