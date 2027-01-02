@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.cluster_page_chat
import arkascendedservermanager.ui.generated.resources.cluster_page_maintenance
import arkascendedservermanager.ui.generated.resources.cluster_page_overview
import arkascendedservermanager.ui.generated.resources.cluster_page_players
import arkascendedservermanager.ui.generated.resources.cluster_page_shared
import arkascendedservermanager.ui.generated.resources.cluster_page_transfers
import arkascendedservermanager.ui.generated.resources.clusters_add_server
import arkascendedservermanager.ui.generated.resources.clusters_create
import arkascendedservermanager.ui.generated.resources.clusters_delete
import arkascendedservermanager.ui.generated.resources.clusters_delete_blocked
import arkascendedservermanager.ui.generated.resources.clusters_delete_dialog_message
import arkascendedservermanager.ui.generated.resources.clusters_delete_dialog_title
import arkascendedservermanager.ui.generated.resources.clusters_empty_description
import arkascendedservermanager.ui.generated.resources.clusters_more
import arkascendedservermanager.ui.generated.resources.clusters_name_hint
import arkascendedservermanager.ui.generated.resources.clusters_name_label
import arkascendedservermanager.ui.generated.resources.clusters_nav_format
import arkascendedservermanager.ui.generated.resources.clusters_new
import arkascendedservermanager.ui.generated.resources.clusters_no_servers
import arkascendedservermanager.ui.generated.resources.clusters_open
import arkascendedservermanager.ui.generated.resources.clusters_remove_server
import arkascendedservermanager.ui.generated.resources.clusters_rename
import arkascendedservermanager.ui.generated.resources.clusters_rename_title
import arkascendedservermanager.ui.generated.resources.clusters_save_name
import arkascendedservermanager.ui.generated.resources.clusters_servers
import arkascendedservermanager.ui.generated.resources.clusters_title
import arkascendedservermanager.ui.generated.resources.copy_action
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.MenuScope
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Orientation
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Select
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.TabsVariant
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.ConfirmationDialog
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.components.SidePanel
import eu.wynq.arkascendedservermanager.ui.components.StatusDot
import eu.wynq.arkascendedservermanager.ui.components.color
import eu.wynq.arkascendedservermanager.ui.features.copy.CopySettingsDialog
import eu.wynq.arkascendedservermanager.ui.features.players.PlayersAccess
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

private const val NAV_WIDTH = 13f

@Composable
fun ClustersScreen(component: ClustersComponent) {
    val clusters by component.clusters.collectAsState()
    val model by component.model.subscribeAsState()

    ClusterDialogs(component, model)

    val all = clusters.values.toList()
    val selected = all.firstOrNull { it.id == model.selected } ?: all.firstOrNull()
    val new = stringResource(Res.string.clusters_new)

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        PageHeader(stringResource(Res.string.clusters_title)) {
            Button(new, { component.onNameClicked() }, variant = ButtonVariant.Accent, size = ControlSize.Sm)
        }
        if (selected == null) {
            Text(stringResource(Res.string.clusters_empty_description), variant = TextVariant.Muted)
        } else {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
                ClusterNav(component, all, selected, model.page)
                ScrollArea(Modifier.weight(1f).fillMaxSize()) {
                    ClusterDetail(component, selected, model.page)
                }
            }
        }
    }
}

private val pageTitles =
    mapOf(
        ClusterPage.OVERVIEW to Res.string.cluster_page_overview,
        ClusterPage.SHARED to Res.string.cluster_page_shared,
        ClusterPage.TRANSFERS to Res.string.cluster_page_transfers,
        ClusterPage.PLAYERS to Res.string.cluster_page_players,
        ClusterPage.CHAT to Res.string.cluster_page_chat,
        ClusterPage.MAINTENANCE to Res.string.cluster_page_maintenance,
    )

@Composable
private fun ClusterNav(
    component: ClustersComponent,
    all: List<ClusterSummaryDto>,
    selected: ClusterSummaryDto,
    page: ClusterPage,
) {
    val names = all.map { Option(it.id, stringResource(Res.string.clusters_nav_format, it.name, it.serverIds.size)) }
    SidePanel(NAV_WIDTH) {
        Select(
            names,
            selected.id,
            component::select,
            stringResource(Res.string.clusters_title),
            Modifier.fillMaxWidth(),
            hideLabel = true,
        )
        TabList(
            ClusterPage.entries.map { Option(it, stringResource(pageTitles.getValue(it))) },
            page,
            component::show,
            Modifier.fillMaxWidth().padding(top = Spacing.medium),
            orientation = Orientation.Vertical,
            variant = TabsVariant.Ghost,
        )
    }
}

@Composable
private fun ClusterDetail(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
    page: ClusterPage,
) {
    val rename = stringResource(Res.string.clusters_rename)
    val more = stringResource(Res.string.clusters_more)
    val empty = cluster.serverIds.isEmpty()
    val delete =
        stringResource(if (empty) Res.string.clusters_delete else Res.string.clusters_delete_blocked)

    Column(Modifier.fillMaxWidth().padding(end = Spacing.medium)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Heading(cluster.name, Modifier.weight(1f), HeadingScale.Md)
            Button(
                rename,
                { component.onNameClicked(cluster) },
                variant = ButtonVariant.Outline,
                size = ControlSize.Sm,
            )
            Menu(trigger = { IconButton(RuiIcons.Ellipsis, more, it::toggle, size = ControlSize.Sm) }) {
                MenuItem(delete, { component.onDeleteClusterClicked(cluster) }, enabled = empty, tone = Tone.Error)
            }
        }
        Column(Modifier.padding(top = Spacing.medium, bottom = Spacing.medium)) {
            when (page) {
                ClusterPage.OVERVIEW -> ClusterOverview(component, cluster)
                ClusterPage.SHARED -> SharedSettingsPage(component, cluster)
                ClusterPage.TRANSFERS -> TransfersPage(component, cluster)
                ClusterPage.PLAYERS -> PlayersAccess(cluster.id)
                ClusterPage.CHAT -> ClusterChatPage(component, cluster)
                ClusterPage.MAINTENANCE -> MaintenancePage(cluster)
            }
        }
    }
}

@Composable
internal fun Members(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
) {
    val servers by component.servers.collectAsState()
    val members = servers.values.filter { it.cluster?.id?.toString() == cluster.id }
    val others = servers.values.filter { it.cluster?.id?.toString() != cluster.id }
    val add = stringResource(Res.string.clusters_add_server)
    val title = stringResource(Res.string.clusters_servers)

    Row(
        Modifier.fillMaxWidth().padding(bottom = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Heading(title, Modifier.weight(1f), HeadingScale.Sm)
        var copying by remember(cluster.id) { mutableStateOf(false) }
        if (copying && members.isNotEmpty()) {
            CopySettingsDialog(members.first().id, members.map { it.id }.toSet()) { copying = false }
        }
        Button(
            stringResource(Res.string.copy_action),
            { copying = true },
            Modifier.padding(end = Spacing.small),
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
            enabled = members.size > 1,
        )
        Menu(
            trigger = {
                Button(
                    add,
                    it::toggle,
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                    enabled = others.isNotEmpty(),
                )
            },
        ) {
            others.forEach { server -> AddServerItem(server) { component.configuration.addMember(cluster, server) } }
        }
    }
    if (members.isEmpty()) {
        Text(stringResource(Res.string.clusters_no_servers), variant = TextVariant.Muted)
    } else {
        ItemList(title) {
            members.forEachIndexed { index, server ->
                key(server.id) { MemberRow(component, server, divider = index < members.lastIndex) }
            }
        }
    }
}

@Composable
private fun MenuScope.AddServerItem(
    server: Server,
    onClick: () -> Unit,
) {
    val from = server.cluster?.name
    MenuItem(
        if (from == null) server.profileName else "${server.profileName} ← $from",
        onClick,
    )
}

@Composable
private fun MemberRow(
    component: ClustersComponent,
    server: Server,
    divider: Boolean,
) {
    val powerState by component.getPowerState(server).collectAsState()
    val open = stringResource(Res.string.clusters_open)
    val remove = stringResource(Res.string.clusters_remove_server)
    ListItem(
        title = server.profileName,
        description = getPowerStateLabel(powerState),
        divider = divider,
        start = { StatusDot(powerState.color) },
        end = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Button(
                    open,
                    { component.onOpenServer(server.id) },
                    variant = ButtonVariant.Outline,
                    size = ControlSize.Sm,
                )
                Button(
                    remove,
                    { component.configuration.removeMember(server) },
                    variant = ButtonVariant.Ghost,
                    size = ControlSize.Sm,
                )
            }
        },
    )
}

@Composable
private fun ClusterDialogs(
    component: ClustersComponent,
    model: ClustersModel,
) {
    model.isDeleteClusterDialogOpen?.let { cluster ->
        ConfirmationDialog(
            component::onDeletionDialogConfirmed,
            component::onDeletionDialogDismissed,
            title = stringResource(Res.string.clusters_delete_dialog_title),
            message = stringResource(Res.string.clusters_delete_dialog_message, cluster.name),
        )
    }
    model.naming?.let { naming ->
        var name by remember(naming) { mutableStateOf(naming.cluster?.name.orEmpty()) }
        val cancel = stringResource(Res.string.action_cancel)
        val renaming = naming.cluster != null
        val confirm = stringResource(if (renaming) Res.string.clusters_save_name else Res.string.clusters_create)
        Dialog(
            open = true,
            onClose = component::onNamingDismissed,
            title = stringResource(if (renaming) Res.string.clusters_rename_title else Res.string.clusters_new),
            actions = {
                Button(cancel, component::onNamingDismissed, variant = ButtonVariant.Outline)
                Button(
                    confirm,
                    { component.onNamed(name.trim()) },
                    variant = ButtonVariant.Accent,
                    enabled = name.isNotBlank(),
                )
            },
        ) {
            Input(
                name,
                { name = it },
                stringResource(Res.string.clusters_name_label),
                hint = stringResource(Res.string.clusters_name_hint),
                size = ControlSize.Sm,
            )
        }
    }
}
