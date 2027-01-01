package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.config_editor_game_ini_label
import arkascendedservermanager.ui.generated.resources.config_editor_game_user_settings_ini_label
import arkascendedservermanager.ui.generated.resources.config_editor_warning_text
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.CodeEditor
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.Tone
import com.rotaros.rui.syntax.IniGrammar
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

/** One config file at a time. Edits go into the server as they are typed and are saved with everything else. */
@OptIn(ExperimentalUuidApi::class)
@Composable
fun ConfigEditorTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val server = model.server ?: return
    val saved = model.initialServer ?: return
    var file by rememberSaveable { mutableStateOf(IniFile.GAME) }
    val gameLabel = stringResource(Res.string.config_editor_game_ini_label)
    val userLabel = stringResource(Res.string.config_editor_game_user_settings_ini_label)
    val label = if (file == IniFile.GAME) gameLabel else userLabel

    val written =
        remember(file, server) {
            if (file == IniFile.GAME) {
                ConfigCodec.serializeGame(server.game)
            } else {
                ConfigCodec.serializeGameUserSettings(server.gameUserSettings)
            }
        }
    val original =
        remember(file, saved) {
            if (file == IniFile.GAME) {
                ConfigCodec.serializeGame(saved.game)
            } else {
                ConfigCodec.serializeGameUserSettings(saved.gameUserSettings)
            }
        }
    val draft = model.draft(file)

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        SegmentedControl(
            listOf(Option(IniFile.GAME, gameLabel), Option(IniFile.GAME_USER_SETTINGS, userLabel)),
            file,
            { file = it },
            label,
            hideLabel = true,
            size = ControlSize.Sm,
        )
        CodeEditor(
            value = draft?.text ?: written,
            onValueChange = { component.editIni(file, it) },
            label = label,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            hideLabel = true,
            grammar = IniGrammar,
            // The editor marks the lines that differ from the saved text.
            compareTo = original,
        )
        draft?.error?.let { Message(it, tone = Tone.Error) }
        Message(stringResource(Res.string.config_editor_warning_text), tone = Tone.Warning)
    }
}
