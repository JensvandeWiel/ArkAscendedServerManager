@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_download_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_download_items_label
import arkascendedservermanager.ui.generated.resources.server_details_download_survivors_label
import arkascendedservermanager.ui.generated.resources.server_details_upload_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_upload_items_label
import arkascendedservermanager.ui.generated.resources.server_details_upload_survivors_label
import arkascendedservermanager.ui.generated.resources.shared_need_members
import arkascendedservermanager.ui.generated.resources.transfers_apply
import arkascendedservermanager.ui.generated.resources.transfers_apply_hint
import arkascendedservermanager.ui.generated.resources.transfers_tribute
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import eu.wynq.arkascendedservermanager.appapi.ClusterSummaryDto
import eu.wynq.arkascendedservermanager.appapi.changes.USER
import eu.wynq.arkascendedservermanager.appapi.changes.shareFrom
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

/** A transfer switch: on means allowed, while the INI key says what is prevented. */
private data class TransferKey(
    val key: String,
    val title: StringResource,
    val prevented: (ServerSettings) -> Boolean,
    val prevent: ServerSettings.(Boolean) -> ServerSettings,
)

private val transferKeys =
    listOf(
        TransferKey(
            "NoTributeDownloads",
            Res.string.transfers_tribute,
            { it.noTributeDownloads },
            { copy(noTributeDownloads = it) },
        ),
        TransferKey(
            "PreventDownloadSurvivors",
            Res.string.server_details_download_survivors_label,
            { it.preventDownloadSurvivors },
            { copy(preventDownloadSurvivors = it) },
        ),
        TransferKey(
            "PreventUploadSurvivors",
            Res.string.server_details_upload_survivors_label,
            { it.preventUploadSurvivors },
            { copy(preventUploadSurvivors = it) },
        ),
        TransferKey(
            "PreventDownloadItems",
            Res.string.server_details_download_items_label,
            { it.preventDownloadItems },
            { copy(preventDownloadItems = it) },
        ),
        TransferKey(
            "PreventUploadItems",
            Res.string.server_details_upload_items_label,
            { it.preventUploadItems },
            { copy(preventUploadItems = it) },
        ),
        TransferKey(
            "PreventDownloadDinos",
            Res.string.server_details_download_dinos_label,
            { it.preventDownloadDinos },
            { copy(preventDownloadDinos = it) },
        ),
        TransferKey(
            "PreventUploadDinos",
            Res.string.server_details_upload_dinos_label,
            { it.preventUploadDinos },
            { copy(preventUploadDinos = it) },
        ),
    )

@Composable
internal fun TransfersPage(
    component: ClustersComponent,
    cluster: ClusterSummaryDto,
) {
    val all by component.servers.collectAsState()
    val members = all.values.filter { it.cluster?.id?.toString() == cluster.id }
    val first = members.firstOrNull()
    if (first == null) {
        Text(stringResource(Res.string.shared_need_members), variant = TextVariant.Muted)
        return
    }
    val shared = remember(cluster.id) { component.configuration.shared(Scope.Cluster(cluster.id)) }
    // The cluster's values where it has them, else the first member's.
    var values by remember(cluster.id, shared) {
        mutableStateOf((shared?.template ?: first).gameUserSettings.serverSettings)
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        Text(stringResource(Res.string.transfers_apply_hint), variant = TextVariant.Muted, scale = TextScale.Sm)
        transferKeys.forEach { transfer ->
            Switch(
                !transfer.prevented(values),
                { allowed -> values = transfer.prevent(values, !allowed) },
                stringResource(transfer.title),
            )
        }
        Button(
            stringResource(Res.string.transfers_apply),
            {
                val template = shared?.template ?: first
                val ini = template.gameUserSettings
                val source = first.copy(gameUserSettings = ini.copy(serverSettings = values))
                val ids = transferKeys.map { "$USER|[ServerSettings] ${it.key}" }.toSet()
                component.configuration.share(Scope.Cluster(cluster.id), shareFrom(shared, source, ids))
                ToastBannerManager.show(ToastBannerType.SUCCESS, "Transfer settings applied")
            },
        )
    }
}
