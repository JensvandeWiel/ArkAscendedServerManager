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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.shared_column_cluster
import arkascendedservermanager.ui.generated.resources.shared_column_overrides
import arkascendedservermanager.ui.generated.resources.shared_column_setting
import arkascendedservermanager.ui.generated.resources.shared_column_source
import arkascendedservermanager.ui.generated.resources.shared_column_where
import arkascendedservermanager.ui.generated.resources.shared_empty
import arkascendedservermanager.ui.generated.resources.shared_filter
import arkascendedservermanager.ui.generated.resources.shared_filter_all
import arkascendedservermanager.ui.generated.resources.shared_filter_shared
import arkascendedservermanager.ui.generated.resources.shared_from
import arkascendedservermanager.ui.generated.resources.shared_hint
import arkascendedservermanager.ui.generated.resources.shared_need_members
import arkascendedservermanager.ui.generated.resources.shared_share
import arkascendedservermanager.ui.generated.resources.shared_stop
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Column
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.Select
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.changes.ServerChange
import eu.wynq.arkascendedservermanager.appapi.changes.overriddenSettings
import eu.wynq.arkascendedservermanager.appapi.changes.settingId
import eu.wynq.arkascendedservermanager.appapi.changes.shareFrom
import eu.wynq.arkascendedservermanager.appapi.changes.shareableSettings
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

private const val SOURCE_WIDTH = 16f
private const val NAME_WEIGHT = 1.6f
private const val VALUE_LENGTH = 30
private const val TABLE_HEIGHT = 30f

private data class SharedRow(
    val setting: ServerChange,
    val cluster: String,
    val source: String,
    val overriddenBy: String,
)

@Composable
internal fun SharedSettingsPage(
    component: ClustersComponent,
    scope: Scope,
) {
    val all by component.servers.collectAsState()
    val members = all.values.filter { scope == Scope.Manager || it.cluster?.id?.toString() == scope.id }
    if (members.isEmpty()) {
        Text(stringResource(Res.string.shared_need_members), variant = TextVariant.Muted)
        return
    }
    var revision by remember(scope) { mutableStateOf(0) }
    val shared = remember(scope, revision, members) { component.configuration.shared(scope) }
    var sourceId by remember(scope) { mutableStateOf(members.first().id) }
    var onlyShared by remember { mutableStateOf(false) }
    val source = members.firstOrNull { it.id == sourceId } ?: members.first()
    val rows =
        remember(members, source, shared) {
            sharedRows(members, source, shared) { member ->
                val own = member.cluster?.takeIf { scope == Scope.Manager }
                own?.let { component.configuration.shared(Scope.Cluster(it.id.toString()))?.keys }.orEmpty()
            }
        }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(stringResource(Res.string.shared_hint), variant = TextVariant.Muted, scale = TextScale.Sm)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.Bottom,
        ) {
            Select(
                members.map { Option(it.id, it.profileName) },
                source.id,
                { sourceId = it },
                stringResource(Res.string.shared_from),
                Modifier.width(rem(SOURCE_WIDTH)),
                size = ControlSize.Sm,
            )
            SegmentedControl(
                listOf(
                    Option(false, stringResource(Res.string.shared_filter_all)),
                    Option(true, stringResource(Res.string.shared_filter_shared, shared?.keys?.size ?: 0)),
                ),
                onlyShared,
                { onlyShared = it },
                stringResource(Res.string.shared_filter),
                hideLabel = true,
                size = ControlSize.Sm,
            )
        }
        SharedTable(
            rows.filter { !onlyShared || it.setting.settingId in shared?.keys.orEmpty() },
            onShare = {
                component.configuration.share(scope, shareFrom(shared, source, it))
                revision++
            },
            onStop = {
                component.configuration.unshare(scope, it)
                revision++
            },
        )
    }
}

private fun sharedRows(
    members: List<Server>,
    source: Server,
    shared: SharedSettings?,
    sharedElsewhere: (Server) -> Set<String>,
): List<SharedRow> {
    val overrides =
        shared
            ?.let { current ->
                members.flatMap { member ->
                    val elsewhere = sharedElsewhere(member)
                    overriddenSettings(member, current)
                        .map { it.settingId }
                        .filterNot { it in elsewhere }
                        .map { it to member }
                }
            }.orEmpty()
            .groupBy({ it.first }, { it.second.profileName })
    val clusterValues = shared?.let { shareableSettings(listOf(it.template)) }.orEmpty().associateBy { it.settingId }
    val sourceValues = shareableSettings(listOf(source)).associateBy { it.settingId }
    return shareableSettings(members).map { setting ->
        val id = setting.settingId
        SharedRow(
            setting = setting,
            cluster = if (id in shared?.keys.orEmpty()) shown(setting, clusterValues[id]?.new) else "",
            source = shown(setting, sourceValues[id]?.new),
            overriddenBy = overrides[id].orEmpty().joinToString(),
        )
    }
}

private fun shown(
    setting: ServerChange,
    value: String?,
): String {
    val text = value.orEmpty()
    return when {
        setting.name.contains("password", ignoreCase = true) && text.isNotEmpty() -> "****"
        text.length > VALUE_LENGTH -> text.take(VALUE_LENGTH) + "..."
        else -> text.ifEmpty { "-" }
    }
}

@Composable
private fun SharedTable(
    rows: List<SharedRow>,
    onShare: (Set<String>) -> Unit,
    onStop: (Set<String>) -> Unit,
) {
    val share = stringResource(Res.string.shared_share)
    val stop = stringResource(Res.string.shared_stop)
    val empty = stringResource(Res.string.shared_empty)
    DataTable(
        rows = rows,
        columns =
            listOf(
                Column("name", stringResource(Res.string.shared_column_setting), { it.setting.name }, NAME_WEIGHT),
                Column("where", stringResource(Res.string.shared_column_where), { whereIs(it.setting) }),
                Column("cluster", stringResource(Res.string.shared_column_cluster), { it.cluster }),
                Column("source", stringResource(Res.string.shared_column_source), { it.source }),
                Column("overrides", stringResource(Res.string.shared_column_overrides), { it.overriddenBy }),
            ),
        key = { it.setting.settingId },
        label = stringResource(Res.string.shared_column_setting),
        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.small),
        searchable = true,
        filterRow = false,
        selectable = true,
        actions = { ticked ->
            ButtonGroup(share, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
                Button(share, { onShare(ticked) }, enabled = ticked.isNotEmpty())
                Button(stop, { onStop(ticked) }, enabled = ticked.isNotEmpty())
            }
        },
        empty = { Text(empty, Modifier.padding(Spacing.medium), variant = TextVariant.Muted) },
        mobile = TableMobile.Scroll,
        maxHeight = rem(TABLE_HEIGHT),
    )
}

private fun whereIs(setting: ServerChange): String =
    setting.file?.let { "$it ${setting.key.substringBeforeLast(' ')}" } ?: "Launch"
