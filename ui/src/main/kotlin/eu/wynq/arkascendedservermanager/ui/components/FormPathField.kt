@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.form_path_select_directory_title
import eu.wynq.arkascendedservermanager.ui.LocalAppWindow
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.dialogs.FileKitDialogParent
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Outline
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField
import org.jetbrains.jewel.ui.component.Tooltip
import org.jetbrains.jewel.ui.typography

@Composable
fun FormPathField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    labelPosition: LabelPosition = LabelPosition.Above,
) {
    val selectDirectoryTitle = stringResource(Res.string.form_path_select_directory_title)
    val interactionSource = remember { MutableInteractionSource() }
    val state = remember { TextFieldState(value) }
    val currentValue = rememberUpdatedState(value)
    val fileLauncher =
        rememberDirectoryPickerLauncher(
            dialogSettings =
                FileKitDialogSettings(
                    title = selectDirectoryTitle,
                    parent = LocalAppWindow.current?.let { FileKitDialogParent.awt(it) },
                ),
        ) { directory ->
            val path = directory?.absolutePath()
            if (path != null) {
                onValueChange(path)
            }
        }

    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.edit {
                replace(0, length, value)
            }
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect { nextValue ->
                if (nextValue != currentValue.value) {
                    onValueChange(nextValue)
                }
            }
    }

    val fullContent = @Composable {
        when (labelPosition) {
            LabelPosition.Inline -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        label,
                        style = JewelTheme.typography.labelTextStyle,
                        modifier =
                            Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = fileLauncher::launch,
                                enabled = enabled,
                            ),
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TextField(
                            state,
                            Modifier.fillMaxWidth(),
                            outline = if (error) Outline.Error else Outline.None,
                            readOnly = true,
                            interactionSource = interactionSource,
                            enabled = enabled,
                        )
                        Box(
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = fileLauncher::launch,
                                        enabled = enabled,
                                    ),
                        )
                    }
                }
            }

            LabelPosition.Above -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        label,
                        style = JewelTheme.typography.labelTextStyle,
                        modifier =
                            Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = fileLauncher::launch,
                                enabled = enabled,
                            ),
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TextField(
                            state,
                            Modifier.fillMaxWidth(),
                            outline = if (error) Outline.Error else Outline.None,
                            interactionSource = interactionSource,
                            readOnly = true,
                            enabled = enabled,
                        )
                        Box(
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = fileLauncher::launch,
                                        enabled = enabled,
                                    ),
                        )
                    }
                }
            }
        }
    }

    Row(modifier.optionSearchAnchor(label)) {
        if (hint != null) {
            Tooltip(tooltip = {
                Text(hint, style = JewelTheme.typography.labelTextStyle)
            }) {
                fullContent()
            }
        } else {
            fullContent()
        }
    }
}
