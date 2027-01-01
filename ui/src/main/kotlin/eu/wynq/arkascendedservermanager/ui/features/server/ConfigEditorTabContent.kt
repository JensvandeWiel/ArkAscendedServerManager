package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.config_editor_apply_changes
import arkascendedservermanager.ui.generated.resources.config_editor_game_ini_label
import arkascendedservermanager.ui.generated.resources.config_editor_game_user_settings_ini_label
import arkascendedservermanager.ui.generated.resources.config_editor_warning_custom_fields
import arkascendedservermanager.ui.generated.resources.config_editor_warning_text
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.CodeEditor
import com.rotaros.rui.components.Tone
import com.rotaros.rui.syntax.IniGrammar
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@Composable
fun ConfigEditorTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value

    model.server?.run {
        val originalGameIni = remember(game) { ConfigCodec.serializeGame(game) }
        val originalGusIni = remember(gameUserSettings) { ConfigCodec.serializeGameUserSettings(gameUserSettings) }
        val editedGameIni = remember(game) { mutableStateOf(originalGameIni) }
        val editedGameUserSettingsIni = remember(gameUserSettings) { mutableStateOf(originalGusIni) }

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Alert(
                title = stringResource(Res.string.config_editor_warning_text),
                description = stringResource(Res.string.config_editor_warning_custom_fields),
                tone = Tone.Warning,
            )
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                // The editor marks the lines that differ from the saved text.
                CodeEditor(
                    value = editedGameIni.value,
                    onValueChange = { editedGameIni.value = it },
                    label = stringResource(Res.string.config_editor_game_ini_label),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    grammar = IniGrammar,
                    compareTo = originalGameIni,
                )
                CodeEditor(
                    value = editedGameUserSettingsIni.value,
                    onValueChange = { editedGameUserSettingsIni.value = it },
                    label = stringResource(Res.string.config_editor_game_user_settings_ini_label),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    grammar = IniGrammar,
                    compareTo = originalGusIni,
                )
            }
            Button(
                text = stringResource(Res.string.config_editor_apply_changes),
                variant = ButtonVariant.Accent,
                size = ControlSize.Sm,
                onClick = {
                    val gameResult = ConfigCodec.deserializeGame(editedGameIni.value)
                    val gusResult = ConfigCodec.deserializeGameUserSettings(editedGameUserSettingsIni.value)

                    val errors =
                        buildList {
                            gameResult.exceptionOrNull()?.let { ex ->
                                add("Game.ini: (${ex::class}) ${ex.message}")
                            }
                            gusResult.exceptionOrNull()?.let { ex ->
                                add("GameUserSettings.ini: (${ex::class}) ${ex.message}")
                            }
                        }

                    if (errors.isEmpty()) {
                        gameResult.getOrNull()?.let { parsed -> component.updateServerGame { parsed } }
                        gusResult.getOrNull()?.let { parsed -> component.updateServerGameUserSettings { parsed } }
                        ToastBannerManager.show(
                            ToastBannerType.SUCCESS,
                            "Configs applied successfully, make sure to save the profile as well, " +
                                "otherwise they won't be applied",
                        )
                    } else {
                        ToastBannerManager.show(
                            ToastBannerType.ERROR,
                            "Invalid configs: ${errors.joinToString("; ")}",
                            timeoutMillis = null,
                        )
                    }
                },
            )
        }
    }
}
