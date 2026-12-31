package eu.wynq.arkascendedservermanager.ui.startup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.aasm
import arkascendedservermanager.ui.generated.resources.action_skip_for_now
import arkascendedservermanager.ui.generated.resources.action_update_now
import arkascendedservermanager.ui.generated.resources.error_startup_title
import arkascendedservermanager.ui.generated.resources.error_unknown
import arkascendedservermanager.ui.generated.resources.startup_dialog_title
import arkascendedservermanager.ui.generated.resources.startup_progress_format
import arkascendedservermanager.ui.generated.resources.startup_update_available_body
import arkascendedservermanager.ui.generated.resources.startup_update_available_title
import arkascendedservermanager.ui.generated.resources.startup_update_downloading_format
import arkascendedservermanager.ui.generated.resources.startup_update_downloading_title
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Progress
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.window.RuiTitleBar
import com.rotaros.rui.window.RuiWindow
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import eu.wynq.arkascendedservermanager.ui.theme.AasmTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** A small window of its own, as there is no main window during startup. */
@Composable
private fun StartupWindow(
    title: String,
    size: DpSize,
    onCloseRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    RuiWindow(
        onCloseRequest = onCloseRequest,
        title = title,
        state = rememberWindowState(position = WindowPosition(Alignment.Center), size = size),
        icon = painterResource(Res.drawable.aasm),
        minimumSize = size,
        notifications = false,
    ) {
        AasmTheme {
            Column(Modifier.fillMaxSize().background(RuiTheme.colors.surface)) {
                RuiTitleBar(title)
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun StartupProgressDialog(
    state: StartupState.Starting,
    onCloseRequest: () -> Unit,
) {
    StartupWindow(stringResource(Res.string.startup_dialog_title), DpSize(460.dp, 160.dp), onCloseRequest) {
        Progress(
            label = stringResource(Res.string.startup_progress_format, state.percent, stringResource(state.step)),
            modifier = Modifier.fillMaxWidth(),
            value = state.percent / 100f,
            valueText = null,
        )
    }
}

@Composable
internal fun UpdateAvailableDialog(
    state: StartupState.UpdateAvailable,
    onInstall: () -> Unit,
    onSkip: () -> Unit,
) {
    val title = stringResource(Res.string.startup_update_available_title)

    StartupWindow(title, DpSize(460.dp, 240.dp), onSkip) {
        Text(stringResource(Res.string.startup_update_available_body, AppBuildInfo.version, state.latestVersion))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            Button(stringResource(Res.string.action_skip_for_now), onSkip, variant = ButtonVariant.Outline)
            Button(stringResource(Res.string.action_update_now), onInstall, variant = ButtonVariant.Accent)
        }
    }
}

@Composable
internal fun DownloadingUpdateDialog(
    state: StartupState.DownloadingUpdate,
    onCloseRequest: () -> Unit,
) {
    val title = stringResource(Res.string.startup_update_downloading_title)

    StartupWindow(title, DpSize(520.dp, 160.dp), onCloseRequest) {
        Progress(
            label = stringResource(Res.string.startup_update_downloading_format, state.version, state.percent),
            modifier = Modifier.fillMaxWidth(),
            value = state.percent / 100f,
            valueText = null,
        )
    }
}

@Composable
internal fun StartupErrorDialog(
    throwable: Throwable,
    onCloseRequest: () -> Unit,
) {
    val title = stringResource(Res.string.error_startup_title)

    StartupWindow(title, DpSize(620.dp, 240.dp), onCloseRequest) {
        Alert(
            title = title,
            description = throwable.message ?: stringResource(Res.string.error_unknown),
            tone = Tone.Error,
        )
    }
}
