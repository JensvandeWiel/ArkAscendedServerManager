package eu.wynq.arkascendedservermanager.ui.features.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.automation_delete
import arkascendedservermanager.ui.generated.resources.automation_delete_message
import arkascendedservermanager.ui.generated.resources.automation_delete_title
import arkascendedservermanager.ui.generated.resources.automation_edit
import arkascendedservermanager.ui.generated.resources.automation_empty
import arkascendedservermanager.ui.generated.resources.automation_enabled
import arkascendedservermanager.ui.generated.resources.automation_hint
import arkascendedservermanager.ui.generated.resources.automation_inherited
import arkascendedservermanager.ui.generated.resources.automation_new
import arkascendedservermanager.ui.generated.resources.automation_title
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.Automations
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.alsoRunsOn
import eu.wynq.arkascendedservermanager.appapi.jobs.belongsOn
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The automations of the servers of [scope], to be changed here. Those set for more servers run here too and are only
 * named.
 */
@Composable
internal fun AutomationsPage(scope: Scope) {
    val automations = koinInject<Automations>()
    val all by automations.all.collectAsState()
    val known by koinInject<ServersService>().servers.collectAsState()
    val servers = known.values.sortedBy { it.profileName.lowercase() }
    var editing by remember(scope) { mutableStateOf<Automation?>(null) }
    var creating by remember(scope) { mutableStateOf(false) }
    var deleting by remember(scope) { mutableStateOf<Automation?>(null) }
    val own = all.filter { it.belongsOn(scope, servers) }.sortedBy { it.name.lowercase() }
    val wider = all.filter { it.enabled && it.alsoRunsOn(scope, servers) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Header { creating = true }
        if (own.isEmpty()) {
            Text(stringResource(Res.string.automation_empty), variant = TextVariant.Muted)
        } else {
            ItemList(stringResource(Res.string.automation_title)) {
                own.forEachIndexed { index, automation ->
                    AutomationRow(
                        automation,
                        servers,
                        divider = index < own.lastIndex,
                        onEnabled = { automations.save(automation.copy(enabled = it)) },
                        onEdit = { editing = automation },
                        onDelete = { deleting = automation },
                    )
                }
            }
        }
        if (wider.isNotEmpty()) {
            Text(
                stringResource(Res.string.automation_inherited, wider.joinToString { it.name }),
                variant = TextVariant.Muted,
                scale = TextScale.Sm,
            )
        }
    }

    if (creating || editing != null) {
        AutomationDialog(scope, servers, editing, automations::save) {
            creating = false
            editing = null
        }
    }
    deleting?.let { automation ->
        ConfirmationDialog(
            onConfirm = {
                automations.delete(automation.id)
                deleting = null
            },
            onDismiss = { deleting = null },
            title = stringResource(Res.string.automation_delete_title, automation.name),
            message = stringResource(Res.string.automation_delete_message),
            confirmLabel = stringResource(Res.string.automation_delete),
        )
    }
}

@Composable
private fun Header(onNew: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.automation_hint),
            Modifier.weight(1f),
            variant = TextVariant.Muted,
            scale = TextScale.Sm,
        )
        Button(stringResource(Res.string.automation_new), onNew, variant = ButtonVariant.Accent, size = ControlSize.Sm)
    }
}

@Composable
private fun AutomationRow(
    automation: Automation,
    servers: List<Server>,
    divider: Boolean,
    onEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    ListItem(
        title = automation.name,
        description = summary(automation) + " - " + targetNames(automation.scope, servers),
        divider = divider,
        end = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(
                    automation.enabled,
                    onEnabled,
                    stringResource(Res.string.automation_enabled),
                    hideLabel = true,
                    size = ControlSize.Sm,
                )
                val edit = stringResource(Res.string.automation_edit)
                ButtonGroup(edit, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
                    Button(edit, onEdit)
                    IconButton(
                        RuiIcons.Trash2,
                        stringResource(Res.string.automation_delete),
                        onDelete,
                        variant = ButtonVariant.Outline,
                        size = ControlSize.Sm,
                    )
                }
            }
        },
    )
}
