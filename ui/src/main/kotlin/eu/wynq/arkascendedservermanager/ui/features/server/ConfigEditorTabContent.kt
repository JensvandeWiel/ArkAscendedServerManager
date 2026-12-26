package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.config_editor_apply_changes
import arkascendedservermanager.ui.generated.resources.config_editor_game_ini_label
import arkascendedservermanager.ui.generated.resources.config_editor_game_user_settings_ini_label
import arkascendedservermanager.ui.generated.resources.config_editor_warning_custom_fields
import arkascendedservermanager.ui.generated.resources.config_editor_warning_text
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.ui.components.FormTextarea
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.Outline
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.InlineWarningBanner
import org.jetbrains.jewel.ui.component.Text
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

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InlineWarningBanner {
                Text(stringResource(Res.string.config_editor_warning_text))
                Text(stringResource(Res.string.config_editor_warning_custom_fields))
            }
            Row(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.fillMaxHeight().weight(1f)) {
                    FormTextarea(
                        value = editedGameIni.value,
                        onValueChange = { editedGameIni.value = it },
                        label = stringResource(Res.string.config_editor_game_ini_label),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        hint = stringResource(Res.string.config_editor_game_ini_label),
                        outline = if (editedGameIni.value == originalGameIni) null else Outline.Warning,
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.fillMaxHeight().weight(1f)) {
                    FormTextarea(
                        value = editedGameUserSettingsIni.value,
                        onValueChange = { editedGameUserSettingsIni.value = it },
                        label = stringResource(Res.string.config_editor_game_user_settings_ini_label),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        hint = stringResource(Res.string.config_editor_game_user_settings_ini_label),
                        outline = if (editedGameUserSettingsIni.value == originalGusIni) null else Outline.Warning,
                    )
                }
            }
            DefaultButton(onClick = {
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
                        "Configs applied successfully, make sure to save the profile as well, otherwise they won't be applied",
                    )
                } else {
                    ToastBannerManager.show(
                        ToastBannerType.ERROR,
                        "Invalid configs: ${errors.joinToString("; ")}",
                        timeoutMillis = null,
                    )
                }
            }) {
                Text(stringResource(Res.string.config_editor_apply_changes))
            }
        }
    }
}
