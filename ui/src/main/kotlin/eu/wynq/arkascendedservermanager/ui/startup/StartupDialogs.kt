package eu.wynq.arkascendedservermanager.ui.startup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogState
import androidx.compose.ui.window.rememberDialogState
import arkascendedservermanager.ui.generated.resources.Res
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
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import io.github.kdroidfilter.nucleus.window.jewel.JewelDecoratedDialog
import io.github.kdroidfilter.nucleus.window.jewel.JewelDialogTitleBar
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.HorizontalProgressBar
import org.jetbrains.jewel.ui.component.InlineErrorBanner
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.inlineBannerStyle

@Composable
internal fun StartupDialogFrame(
    title: String,
    state: DialogState,
    onCloseRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    JewelDecoratedDialog(
        onCloseRequest = onCloseRequest,
        title = title,
        state = state,
        resizable = false,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(JewelTheme.globalColors.panelBackground),
        ) {
            JewelDialogTitleBar {
                Text(title)
            }
            content()
        }
    }
}

@Composable
internal fun StartupProgressDialog(
    state: StartupState.Starting,
    onCloseRequest: () -> Unit,
) {
    val startupDialogState = rememberDialogState(size = DpSize(460.dp, 120.dp))
    val title = stringResource(Res.string.startup_dialog_title)

    StartupDialogFrame(title = title, state = startupDialogState, onCloseRequest = onCloseRequest) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(Res.string.startup_progress_format, state.percent, stringResource(state.step)))
                HorizontalProgressBar(
                    modifier = Modifier.fillMaxWidth(),
                    progress = state.percent.toFloat() / 100f,
                )
            }
        }
    }
}

@Composable
internal fun UpdateAvailableDialog(
    state: StartupState.UpdateAvailable,
    onInstall: () -> Unit,
    onSkip: () -> Unit,
) {
    val dialogState = rememberDialogState(size = DpSize(460.dp, 190.dp))
    val title = stringResource(Res.string.startup_update_available_title)

    StartupDialogFrame(title = title, state = dialogState, onCloseRequest = onSkip) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(
                    Res.string.startup_update_available_body,
                    AppBuildInfo.version,
                    state.latestVersion,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                DefaultButton(onClick = onSkip) {
                    Text(stringResource(Res.string.action_skip_for_now))
                }
                Spacer(Modifier.width(8.dp))
                DefaultButton(onClick = onInstall) {
                    Text(stringResource(Res.string.action_update_now))
                }
            }
        }
    }
}

@Composable
internal fun DownloadingUpdateDialog(
    state: StartupState.DownloadingUpdate,
    onCloseRequest: () -> Unit,
) {
    val dialogState = rememberDialogState(size = DpSize(520.dp, 150.dp))
    val title = stringResource(Res.string.startup_update_downloading_title)

    StartupDialogFrame(title = title, state = dialogState, onCloseRequest = onCloseRequest) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(Res.string.startup_update_downloading_format, state.version, state.percent))
            HorizontalProgressBar(
                modifier = Modifier.fillMaxWidth(),
                progress = state.percent.toFloat() / 100f,
            )
        }
    }
}

@Composable
internal fun StartupErrorDialog(
    throwable: Throwable,
    onCloseRequest: () -> Unit,
) {
    val errorDialogState = rememberDialogState(size = DpSize(620.dp, 180.dp))
    val title = stringResource(Res.string.error_startup_title)
    val bannerText = throwable.message ?: stringResource(Res.string.error_unknown)

    StartupDialogFrame(title = title, state = errorDialogState, onCloseRequest = onCloseRequest) {
        InlineErrorBanner(
            modifier = Modifier.fillMaxSize(),
            style = JewelTheme.inlineBannerStyle.error,
            title = title,
            text = bannerText,
        )
    }
}
