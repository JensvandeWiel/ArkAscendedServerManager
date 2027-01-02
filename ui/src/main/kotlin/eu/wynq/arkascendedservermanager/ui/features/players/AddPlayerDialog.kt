package eu.wynq.arkascendedservermanager.ui.features.players

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.access_add
import arkascendedservermanager.ui.generated.resources.access_admin
import arkascendedservermanager.ui.generated.resources.access_banned
import arkascendedservermanager.ui.generated.resources.access_join
import arkascendedservermanager.ui.generated.resources.access_list
import arkascendedservermanager.ui.generated.resources.access_name
import arkascendedservermanager.ui.generated.resources.access_whitelist
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.console_bans_add_invalid
import arkascendedservermanager.ui.generated.resources.console_bans_add_label
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Select
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.access.AccessLists
import eu.wynq.arkascendedservermanager.appapi.access.set
import eu.wynq.arkascendedservermanager.appapi.rcon.isPlayerId
import org.jetbrains.compose.resources.stringResource

/** For a player who has not been seen on any server. */
@Composable
internal fun AddPlayerDialog(
    access: AccessLists,
    clusterId: String?,
    onClose: () -> Unit,
) {
    var eosId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(AccessKind.ADMIN) }
    val cancel = stringResource(Res.string.action_cancel)
    val add = stringResource(Res.string.access_add)
    val kinds =
        listOf(
            Option(AccessKind.ADMIN, stringResource(Res.string.access_admin)),
            Option(AccessKind.JOIN_WHEN_FULL, stringResource(Res.string.access_join)),
            Option(AccessKind.WHITELIST, stringResource(Res.string.access_whitelist)),
            Option(AccessKind.BAN, stringResource(Res.string.access_banned)),
        )
    val valid = isPlayerId(eosId)

    Dialog(
        open = true,
        onClose = onClose,
        title = add,
        actions = {
            Button(cancel, onClose, variant = ButtonVariant.Outline)
            Button(
                add,
                {
                    access.set(kind, eosId, name.ifBlank { eosId }, clusterId, true)
                    onClose()
                },
                enabled = valid,
            )
        },
    ) {
        Input(
            eosId,
            { eosId = it.trim() },
            stringResource(Res.string.console_bans_add_label),
            error = stringResource(Res.string.console_bans_add_invalid).takeIf { eosId.isNotEmpty() && !valid },
        )
        Input(name, { name = it }, stringResource(Res.string.access_name))
        Select(kinds, kind, { kind = it }, stringResource(Res.string.access_list))
    }
}
