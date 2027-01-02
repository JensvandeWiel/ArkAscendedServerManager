@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.cluster_edit
import arkascendedservermanager.ui.generated.resources.cluster_folder_hint
import arkascendedservermanager.ui.generated.resources.cluster_healthy
import arkascendedservermanager.ui.generated.resources.cluster_id_hint
import arkascendedservermanager.ui.generated.resources.cluster_identity
import arkascendedservermanager.ui.generated.resources.cluster_issue_fix
import arkascendedservermanager.ui.generated.resources.cluster_issue_folder
import arkascendedservermanager.ui.generated.resources.cluster_issue_mods
import arkascendedservermanager.ui.generated.resources.cluster_issue_overridden
import arkascendedservermanager.ui.generated.resources.cluster_issue_password
import arkascendedservermanager.ui.generated.resources.cluster_issue_ports
import arkascendedservermanager.ui.generated.resources.cluster_issue_rcon
import arkascendedservermanager.ui.generated.resources.cluster_issue_script
import arkascendedservermanager.ui.generated.resources.cluster_issue_transfers
import arkascendedservermanager.ui.generated.resources.cluster_issue_versions
import arkascendedservermanager.ui.generated.resources.cluster_start_all
import arkascendedservermanager.ui.generated.resources.cluster_stop_all
import arkascendedservermanager.ui.generated.resources.cluster_update_all
import arkascendedservermanager.ui.generated.resources.clusters_data
import arkascendedservermanager.ui.generated.resources.clusters_id
import arkascendedservermanager.ui.generated.resources.clusters_open
import arkascendedservermanager.ui.generated.resources.clusters_save_name
import com.rotaros.rui.components.Alert
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterIssue
import eu.wynq.arkascendedservermanager.appapi.cluster.IssueKind
import eu.wynq.arkascendedservermanager.appapi.cluster.clusterHealth
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.model.isValidGameClusterId
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

private const val NAME_WIDTH = 7f

private val issueTexts =
    mapOf(
        IssueKind.TRANSFERS_BLOCKED to Res.string.cluster_issue_transfers,
        IssueKind.PORT_CLASH to Res.string.cluster_issue_ports,
        IssueKind.FOLDER_MISSING to Res.string.cluster_issue_folder,
        IssueKind.SCRIPT_OUTDATED to Res.string.cluster_issue_script,
        IssueKind.RCON_OFF to Res.string.cluster_issue_rcon,
        IssueKind.ADMIN_PASSWORD_EMPTY to Res.string.cluster_issue_password,
        IssueKind.SETTINGS_OVERRIDDEN to Res.string.cluster_issue_overridden,
        IssueKind.MODS_DIFFER to Res.string.cluster_issue_mods,
        IssueKind.VERSIONS_DIFFER to Res.string.cluster_issue_versions,
    )

@Composable
internal fun ClusterOverview(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
) {
    val all by component.servers.collectAsState()
    val members = all.values.filter { it.cluster?.id?.toString() == cluster.id }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.large)) {
        Health(component, cluster, members, all.values)
        Identity(component, cluster)
        if (members.isNotEmpty()) PowerButtons(component, members)
        Members(component, cluster)
    }
}

@Composable
private fun Health(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
    members: List<Server>,
    all: Collection<Server>,
) {
    if (members.isEmpty()) return
    var checked by remember(cluster.id) { mutableStateOf(0) }
    val issues by produceState<List<ClusterIssue>?>(null, cluster, members, checked) {
        value =
            withContext(Dispatchers.IO) {
                clusterHealth(members, all, component.operations.facts(cluster, members))
            }
    }
    val found = issues.orEmpty()
    if (issues?.isEmpty() == true) Alert(stringResource(Res.string.cluster_healthy), tone = Tone.Success)
    val fix = stringResource(Res.string.cluster_issue_fix)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        found.forEach { issue ->
            val about = issue.servers.joinToString { it.profileName }
            Alert(
                stringResource(issueTexts.getValue(issue.kind)),
                description = listOf(about, issue.detail).filter { it.isNotEmpty() }.joinToString(": "),
                tone = Tone.Warning,
                actions =
                    if (component.configuration.canFix(issue)) {
                        {
                            Button(
                                fix,
                                {
                                    component.configuration.fix(cluster, issue)
                                    checked++
                                },
                                variant = ButtonVariant.Outline,
                                size = ControlSize.Sm,
                            )
                        }
                    } else {
                        null
                    },
            )
        }
    }
}

@Composable
private fun Identity(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
) {
    var editing by remember(cluster.id) { mutableStateOf(false) }
    val title = stringResource(Res.string.cluster_identity)
    val open = stringResource(Res.string.clusters_open)

    ItemList(title) {
        ListItem(
            title = cluster.gameId,
            start = { FactName(stringResource(Res.string.clusters_id)) },
            end = {
                Button(
                    stringResource(Res.string.cluster_edit),
                    { editing = true },
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                )
            },
        )
        ListItem(
            title = cluster.directory.orEmpty(),
            start = { FactName(stringResource(Res.string.clusters_data)) },
            divider = false,
            end = {
                Button(
                    open,
                    { cluster.directory?.takeIf(String::isNotBlank)?.let(::openFolder) },
                    variant = ButtonVariant.Ghost,
                    size = ControlSize.Sm,
                    enabled = !cluster.directory.isNullOrBlank(),
                )
            },
        )
    }
    if (editing) IdentityDialog(component, cluster) { editing = false }
}

@Composable
private fun FactName(text: String) {
    Text(text, Modifier.width(rem(NAME_WIDTH)), variant = TextVariant.Muted)
}

@Composable
private fun IdentityDialog(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
    onClose: () -> Unit,
) {
    var gameId by remember { mutableStateOf(cluster.gameId) }
    var folder by remember { mutableStateOf(cluster.folder.orEmpty()) }
    val cancel = stringResource(Res.string.action_cancel)
    val save = stringResource(Res.string.clusters_save_name)

    Dialog(
        open = true,
        onClose = onClose,
        title = stringResource(Res.string.cluster_identity),
        actions = {
            Button(cancel, onClose, variant = ButtonVariant.Outline)
            Button(
                save,
                {
                    component.configuration.setIdentity(cluster, gameId, folder.trim().ifEmpty { null })
                    onClose()
                },
                variant = ButtonVariant.Accent,
                enabled = isValidGameClusterId(gameId),
            )
        },
    ) {
        val validId = isValidGameClusterId(gameId)
        Input(
            gameId,
            { gameId = it },
            stringResource(Res.string.clusters_id),
            hint = stringResource(Res.string.cluster_id_hint),
            error = if (validId) null else stringResource(Res.string.cluster_id_hint),
        )
        Input(
            folder,
            { folder = it },
            stringResource(Res.string.clusters_data),
            hint = stringResource(Res.string.cluster_folder_hint),
        )
    }
}

@Composable
private fun PowerButtons(
    component: ClustersComponent,
    members: List<Server>,
) {
    var confirmingStop by remember { mutableStateOf(false) }
    val start = stringResource(Res.string.cluster_start_all)
    val stop = stringResource(Res.string.cluster_stop_all)
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ButtonGroup(start, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
            Button(start, { component.operations.startAll(members) })
            Button(stop, { confirmingStop = true })
            Button(stringResource(Res.string.cluster_update_all), { component.operations.updateAll(members) })
        }
    }
    if (confirmingStop) {
        ConfirmationDialog(
            onConfirm = {
                confirmingStop = false
                component.operations.stopAll(members)
            },
            onDismiss = { confirmingStop = false },
            title = stop,
            message = "Stop all running servers in this cluster?",
        )
    }
}
