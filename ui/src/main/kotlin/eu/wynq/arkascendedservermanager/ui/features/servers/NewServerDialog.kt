package eu.wynq.arkascendedservermanager.ui.features.servers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.new_server_create
import arkascendedservermanager.ui.generated.resources.new_server_folder
import arkascendedservermanager.ui.generated.resources.new_server_folder_hint
import arkascendedservermanager.ui.generated.resources.new_server_folder_invalid
import arkascendedservermanager.ui.generated.resources.new_server_folder_taken
import arkascendedservermanager.ui.generated.resources.new_server_map
import arkascendedservermanager.ui.generated.resources.new_server_name
import arkascendedservermanager.ui.generated.resources.new_server_title
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Select
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.isValidPath
import eu.wynq.arkascendedservermanager.ui.components.FormPathField
import eu.wynq.arkascendedservermanager.ui.features.server.general.officialAsaMaps
import org.jetbrains.compose.resources.stringResource
import java.nio.file.Path

/** The folder a new server goes in while the user has not chosen one. */
internal fun defaultServerFolder(
    dataPath: String,
    name: String,
): String {
    val slug =
        name
            .trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    if (dataPath.isBlank() || slug.isEmpty()) return ""
    return Path.of(dataPath, "servers", slug).toString()
}

@Composable
fun NewServerDialog(
    dataPath: String,
    isTaken: (folder: String) -> Boolean,
    onCreate: (NewServer) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var map by remember { mutableStateOf(officialAsaMaps.first()) }
    var chosen by remember { mutableStateOf<String?>(null) }
    val folder = chosen ?: defaultServerFolder(dataPath, name)
    val taken = remember(folder) { folder.isNotEmpty() && isTaken(folder) }
    val invalid = folder.isNotEmpty() && !isValidPath(folder)
    val cancel = stringResource(Res.string.action_cancel)
    val create = stringResource(Res.string.new_server_create)
    val nameLabel = stringResource(Res.string.new_server_name)
    val mapLabel = stringResource(Res.string.new_server_map)

    Dialog(
        open = true,
        onClose = onDismiss,
        title = stringResource(Res.string.new_server_title),
        actions = {
            Button(cancel, onDismiss, variant = ButtonVariant.Outline)
            Button(
                create,
                { onCreate(NewServer(name.trim(), map, folder)) },
                variant = ButtonVariant.Accent,
                enabled = name.isNotBlank() && folder.isNotEmpty() && !taken && !invalid,
            )
        },
    ) {
        Input(name, { name = it }, nameLabel, size = ControlSize.Sm)
        Select(officialAsaMaps.map { Option(it, it) }, map, { map = it }, mapLabel, size = ControlSize.Sm)
        FormPathField(
            value = folder,
            onValueChange = { chosen = it },
            label = stringResource(Res.string.new_server_folder),
            hint =
                when {
                    taken -> stringResource(Res.string.new_server_folder_taken)
                    invalid -> stringResource(Res.string.new_server_folder_invalid)
                    else -> stringResource(Res.string.new_server_folder_hint)
                },
            error = taken || invalid,
        )
    }
}
