package eu.wynq.arkascendedservermanager.ui.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.info_docs_link_label
import arkascendedservermanager.ui.generated.resources.info_github_link_label
import arkascendedservermanager.ui.generated.resources.info_license_link_label
import arkascendedservermanager.ui.generated.resources.page_settings
import arkascendedservermanager.ui.generated.resources.save_bar_unsaved
import arkascendedservermanager.ui.generated.resources.settings_about
import arkascendedservermanager.ui.generated.resources.settings_data_path
import arkascendedservermanager.ui.generated.resources.settings_data_path_hint
import arkascendedservermanager.ui.generated.resources.settings_steamcmd_path
import arkascendedservermanager.ui.generated.resources.settings_steamcmd_path_hint
import arkascendedservermanager.ui.generated.resources.settings_storage
import arkascendedservermanager.ui.generated.resources.settings_update_channel
import arkascendedservermanager.ui.generated.resources.settings_update_channel_hint
import arkascendedservermanager.ui.generated.resources.settings_update_channel_rc
import arkascendedservermanager.ui.generated.resources.settings_update_channel_stable
import arkascendedservermanager.ui.generated.resources.settings_updates
import arkascendedservermanager.ui.generated.resources.settings_version
import arkascendedservermanager.ui.generated.resources.settings_whats_new
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Link
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.markdown.Markdown
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.components.FormPathField
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.components.ResizableDialogs
import eu.wynq.arkascendedservermanager.ui.components.SaveBar
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.SettingRow
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import eu.wynq.arkascendedservermanager.ui.helpers.AppChangelog
import eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val REPOSITORY = "https://github.com/JensvandeWiel/ArkAscendedServerManager"
private const val DOCS = "https://jensvandewiel.github.io/ArkAscendedServerManager"
private const val CHANGELOG_WIDTH = 44f

@Composable
fun SettingsScreen(component: SettingsComponent) {
    val model by component.model.subscribeAsState()

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        PageHeader(stringResource(Res.string.page_settings))
        ScrollArea(Modifier.weight(1f)) {
            Column(Modifier.padding(end = Spacing.medium)) {
                Storage(component)
                Updates(component)
                About()
            }
        }
        if (model.isDirty()) {
            SaveBar(
                label = stringResource(Res.string.save_bar_unsaved),
                canSave = component.canSaveChanges,
                onSave = component::saveSettings,
                onDiscard = component::discardChanges,
            )
        }
    }
}

@Composable
private fun Storage(component: SettingsComponent) {
    val model by component.model.subscribeAsState()
    val dataPath = stringResource(Res.string.settings_data_path)
    val dataPathHint = stringResource(Res.string.settings_data_path_hint)
    val steamCmd = stringResource(Res.string.settings_steamcmd_path)
    val steamCmdHint = stringResource(Res.string.settings_steamcmd_path_hint)

    SectionHeader(stringResource(Res.string.settings_storage))
    SettingRow(dataPath, hint = dataPathHint) {
        FormPathField(
            value = model.dataPath,
            onValueChange = component::onDataPathChanged,
            label = dataPath,
            hideLabel = true,
            error = model.dataPathError,
        )
    }
    SettingRow(steamCmd, hint = steamCmdHint) {
        FormPathField(
            value = model.steamCmdPath,
            onValueChange = component::onSteamCmdPathChanged,
            label = steamCmd,
            hideLabel = true,
            error = model.steamCmdPathError,
        )
    }
}

@Composable
private fun Updates(component: SettingsComponent) {
    val model by component.model.subscribeAsState()
    val channel = stringResource(Res.string.settings_update_channel)

    SectionHeader(stringResource(Res.string.settings_updates))
    SettingRow(channel, hint = stringResource(Res.string.settings_update_channel_hint)) {
        SegmentedControl(
            listOf(
                Option(UpdateChannel.STABLE, stringResource(Res.string.settings_update_channel_stable)),
                Option(UpdateChannel.RC, stringResource(Res.string.settings_update_channel_rc)),
            ),
            model.updateChannel,
            component::onUpdateChannelChanged,
            channel,
            hideLabel = true,
            size = ControlSize.Sm,
        )
    }
}

@Composable
private fun About() {
    var changelogOpen by remember { mutableStateOf(false) }
    val whatsNew = stringResource(Res.string.settings_whats_new)

    SectionHeader(stringResource(Res.string.settings_about))
    SettingRow(stringResource(Res.string.settings_version, AppBuildInfo.version)) {
        Button(whatsNew, { changelogOpen = true }, variant = ButtonVariant.Outline, size = ControlSize.Sm)
    }
    Row(
        Modifier.padding(top = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        Link(
            stringResource(Res.string.info_github_link_label),
            "$REPOSITORY/releases/tag/v${AppBuildInfo.version}",
        )
        Link(stringResource(Res.string.info_docs_link_label), DOCS)
        Link(stringResource(Res.string.info_license_link_label), "$REPOSITORY#license")
    }
    // A window of its own, as every dialog is on desktop.
    ResizableDialogs {
        Dialog(
            open = changelogOpen,
            onClose = { changelogOpen = false },
            title = whatsNew,
            maxWidth = rem(CHANGELOG_WIDTH),
        ) {
            Markdown(AppChangelog.forCurrentVersion(AppBuildInfo.version), scale = TextScale.Sm)
        }
    }
}
