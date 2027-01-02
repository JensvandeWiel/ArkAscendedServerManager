@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.copy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import arkascendedservermanager.ui.generated.resources.copy_all
import arkascendedservermanager.ui.generated.resources.copy_confirm
import arkascendedservermanager.ui.generated.resources.copy_custom
import arkascendedservermanager.ui.generated.resources.copy_entries_format
import arkascendedservermanager.ui.generated.resources.copy_from
import arkascendedservermanager.ui.generated.resources.copy_identity
import arkascendedservermanager.ui.generated.resources.copy_more
import arkascendedservermanager.ui.generated.resources.copy_no_differences
import arkascendedservermanager.ui.generated.resources.copy_no_match
import arkascendedservermanager.ui.generated.resources.copy_no_targets
import arkascendedservermanager.ui.generated.resources.copy_nothing
import arkascendedservermanager.ui.generated.resources.copy_option
import arkascendedservermanager.ui.generated.resources.copy_other
import arkascendedservermanager.ui.generated.resources.copy_restart_format
import arkascendedservermanager.ui.generated.resources.copy_same
import arkascendedservermanager.ui.generated.resources.copy_search
import arkascendedservermanager.ui.generated.resources.copy_summary_format
import arkascendedservermanager.ui.generated.resources.copy_title
import arkascendedservermanager.ui.generated.resources.copy_to
import arkascendedservermanager.ui.generated.resources.copy_whole_cluster
import arkascendedservermanager.ui.generated.resources.review_unset
import arkascendedservermanager.ui.generated.resources.server_section_tables
import arkascendedservermanager.ui.generated.resources.settings_off
import arkascendedservermanager.ui.generated.resources.settings_on
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Checkbox
import com.rotaros.rui.components.DataTable
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Message
import com.rotaros.rui.components.MultiCombobox
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Orientation
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Select
import com.rotaros.rui.components.Separator
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.TableMobile
import com.rotaros.rui.components.TabsVariant
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.Tone
import com.rotaros.rui.table.TableData
import com.rotaros.rui.table.TableQuery
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.changes.CopyItem
import eu.wynq.arkascendedservermanager.appapi.changes.ServerChange
import eu.wynq.arkascendedservermanager.appapi.changes.SettingPage
import eu.wynq.arkascendedservermanager.appapi.changes.applyCopy
import eu.wynq.arkascendedservermanager.appapi.changes.copyItems
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.components.LocalContentToEdge
import eu.wynq.arkascendedservermanager.ui.components.ResizableDialogs
import eu.wynq.arkascendedservermanager.ui.components.SidePanel
import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import eu.wynq.arkascendedservermanager.ui.features.server.categoryTitle
import eu.wynq.arkascendedservermanager.ui.features.server.settingsGroups
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import com.rotaros.rui.components.Column as TableColumn

private const val WIDTH = 72f
private const val HEIGHT = 50f
private const val NAV_WIDTH = 14f
private const val SOURCE_WIDTH = 16f

private const val VALUE_LENGTH = 40
private const val TABLE_HEADER = 3f

/** Everything the window holds; [targets] never includes the [source]. */
private data class Choice(
    val source: Uuid,
    val targets: Set<Uuid>,
    val selected: Set<String> = emptySet(),
    val category: ServerDetailsTab? = null,
    val identity: Boolean = false,
    val query: String = "",
)

@Composable
fun CopySettingsDialog(
    sourceId: Uuid,
    targetIds: Set<Uuid>,
    onClose: () -> Unit,
) {
    val serversService = koinInject<ServersService>()
    val servers by serversService.servers.collectAsState()
    var choice by remember { mutableStateOf(Choice(sourceId, targetIds - sourceId)) }

    val source = servers[choice.source] ?: return
    val targets = servers.values.filter { it.id in choice.targets && it.id != source.id }
    val items = remember(source, targets) { copyItems(source, targets) }
    val shown = items.filter { choice.identity || !it.identity }
    val chosen = shown.filter { it.id in choice.selected }
    val changed = targets.filter { target -> chosen.any { target.id in it.changes } }

    val title = stringResource(Res.string.copy_title)
    val cancel = stringResource(Res.string.action_cancel)
    val confirm = stringResource(Res.string.copy_confirm)
    ResizableDialogs(WIDTH, HEIGHT) {
        Dialog(
            open = true,
            onClose = onClose,
            title = title,
            maxWidth = rem(WIDTH),
            // Fill the window, with the buttons at its bottom.
            resizable = true,
            scroll = false,
            actions = {
                Summary(chosen.size, changed, Modifier.weight(1f).align(Alignment.CenterVertically))
                Button(cancel, onClose, variant = ButtonVariant.Outline)
                Button(
                    confirm,
                    {
                        saveCopies(serversService, changed.map { applyCopy(source, it, chosen) })
                        onClose()
                    },
                    variant = ButtonVariant.Accent,
                    enabled = changed.isNotEmpty(),
                )
            },
        ) {
            Servers(servers.values.toList(), source, choice) { choice = it }
            Filters(choice) { choice = it }
            // One column, so the line beside the categories meets the ones above and below.
            Column(Modifier.weight(1f)) {
                Separator()
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        targets.isEmpty() -> Empty(stringResource(Res.string.copy_no_targets))
                        shown.isEmpty() -> Empty(stringResource(Res.string.copy_no_differences))
                        else -> Differences(source, targets, shown, choice) { choice = it }
                    }
                }
                Separator()
            }
        }
    }
}

@Composable
private fun Servers(
    servers: List<Server>,
    source: Server,
    choice: Choice,
    onChoice: (Choice) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.Bottom,
    ) {
        Select(
            servers.map { Option(it.id, it.profileName) },
            source.id,
            { onChoice(choice.copy(source = it, targets = choice.targets - it)) },
            stringResource(Res.string.copy_from),
            Modifier.width(rem(SOURCE_WIDTH)),
        )
        MultiCombobox(
            servers.filter { it.id != source.id }.map { Option(it.id, it.profileName) },
            choice.targets - source.id,
            { onChoice(choice.copy(targets = it)) },
            stringResource(Res.string.copy_to),
            Modifier.weight(1f),
        )
        val cluster = source.cluster?.id
        val members = servers.filter { it.id != source.id && cluster != null && it.cluster?.id == cluster }
        if (members.isNotEmpty()) {
            Button(
                stringResource(Res.string.copy_whole_cluster),
                { onChoice(choice.copy(targets = members.map { it.id }.toSet())) },
                variant = ButtonVariant.Outline,
            )
        }
    }
}

@Composable
private fun Filters(
    choice: Choice,
    onChoice: (Choice) -> Unit,
) {
    Switch(
        choice.identity,
        { onChoice(choice.copy(identity = it)) },
        stringResource(Res.string.copy_identity),
        size = ControlSize.Sm,
    )
}

@Composable
private fun Empty(text: String) {
    Text(text, Modifier.padding(vertical = Spacing.medium), variant = TextVariant.Muted)
}

/** The categories with something to copy in a side panel, and the values of the open one beside it. */
@Composable
private fun Differences(
    source: Server,
    targets: List<Server>,
    items: List<CopyItem>,
    choice: Choice,
    onChoice: (Choice) -> Unit,
) {
    val order = settingsGroups.flatMap { group -> group.categories.map { it.first } }
    val matching = items.filter { it.label.contains(choice.query.trim(), ignoreCase = true) }
    val grouped = matching.groupBy { item -> item.page?.let { it.tab } }.toList()
    // Tables and what has no page come last, in that order.
    val categories =
        grouped.sortedBy { (tab, _) ->
            when (tab) {
                null -> order.size + 2
                ServerDetailsTab.CONFIG_EDITOR -> order.size + 1
                ServerDetailsTab.TABLES -> order.size
                else -> order.indexOf(tab)
            }
        }
    val open = categories.firstOrNull { it.first == choice.category } ?: categories.firstOrNull()

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        // The line ends with the panel here, not at the edge of a page.
        CompositionLocalProvider(LocalContentToEdge provides false) {
            Categories(matching, categories, open?.first, choice, onChoice)
        }
        if (open == null) {
            Empty(stringResource(Res.string.copy_no_match))
            return@Row
        }
        val rows = open.second
        val ids = rows.map { it.id }.toSet()
        Column(
            Modifier.weight(1f).padding(top = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Heading(tabName(open.first), scale = HeadingScale.Md)
            BoxWithConstraints(Modifier.weight(1f)) {
                DataTable(
                    TableData(rows),
                    columns(source, targets),
                    key = { it.id },
                    label = tabName(open.first),
                    query = TableQuery(pageSize = null),
                    onQueryChange = {},
                    selected = choice.selected intersect ids,
                    onSelectedChange = { onChoice(choice.copy(selected = choice.selected - ids + it)) },
                    filterRow = false,
                    mobile = TableMobile.Scroll,
                    maxHeight = maxHeight - rem(TABLE_HEADER),
                )
            }
        }
    }
}

@Composable
private fun Categories(
    matching: List<CopyItem>,
    categories: List<Pair<ServerDetailsTab?, List<CopyItem>>>,
    open: ServerDetailsTab?,
    choice: Choice,
    onChoice: (Choice) -> Unit,
) {
    val search = stringResource(Res.string.copy_search)
    val more = stringResource(Res.string.copy_more)
    val options =
        categories.map { (tab, inCategory) ->
            val count = "${inCategory.count { it.id in choice.selected }}/${inCategory.size}"
            val group = settingsGroups.firstOrNull { group -> group.categories.any { it.first == tab } }?.title
            Option(tab, "${tabName(tab)}  $count", group = group?.let { stringResource(it) } ?: more)
        }
    SidePanel(NAV_WIDTH) {
        Input(
            choice.query,
            { onChoice(choice.copy(query = it)) },
            search,
            size = ControlSize.Sm,
            hideLabel = true,
            placeholder = search,
        )
        SelectAll(matching, choice, onChoice)
        Separator()
        ScrollArea(Modifier.weight(1f).padding(top = Spacing.small)) {
            TabList(
                options,
                open,
                { onChoice(choice.copy(category = it)) },
                Modifier.fillMaxWidth().padding(end = Spacing.medium),
                orientation = Orientation.Vertical,
                variant = TabsVariant.Ghost,
            )
        }
    }
}

/** Ticks every difference in every category; with a search, every one that matches it. */
@Composable
private fun SelectAll(
    items: List<CopyItem>,
    choice: Choice,
    onChoice: (Choice) -> Unit,
) {
    val ids = items.map { it.id }.toSet()
    val all = ids.isNotEmpty() && choice.selected.containsAll(ids)
    Checkbox(
        all,
        { onChoice(choice.copy(selected = if (it) choice.selected + ids else choice.selected - ids)) },
        stringResource(Res.string.copy_all),
        Modifier.padding(vertical = Spacing.small),
        indeterminate = !all && ids.any { it in choice.selected },
        size = ControlSize.Sm,
    )
}

@Composable
private fun tabName(tab: ServerDetailsTab?): String =
    when (tab) {
        null -> stringResource(Res.string.copy_other)
        ServerDetailsTab.TABLES -> stringResource(Res.string.server_section_tables)
        ServerDetailsTab.CONFIG_EDITOR -> stringResource(Res.string.copy_custom)
        else -> categoryTitle(tab)
    }

@Composable
private fun columns(
    source: Server,
    targets: List<Server>,
): List<TableColumn<CopyItem>> {
    val words =
        Words(
            on = stringResource(Res.string.settings_on),
            off = stringResource(Res.string.settings_off),
            unset = stringResource(Res.string.review_unset),
            same = stringResource(Res.string.copy_same),
        )
    val entries = stringResource(Res.string.copy_entries_format)

    fun sourceValue(item: CopyItem): String {
        val change = item.changes.values.first()
        return words.value(change.new, change.newCount, item.inverted, entries)
    }

    return listOf(
        TableColumn(id = "option", header = stringResource(Res.string.copy_option), value = { it.label }, weight = 2f),
        TableColumn(id = "source", header = source.profileName, value = ::sourceValue),
    ) +
        targets.map { target ->
            TableColumn(
                id = target.id.toString(),
                header = target.profileName,
                value = { item: CopyItem ->
                    item.changes[target.id]?.let { words.target(it, item.inverted, entries) } ?: words.same
                },
            )
        }
}

private data class Words(
    val on: String,
    val off: String,
    val unset: String,
    val same: String,
) {
    fun target(
        change: ServerChange,
        inverted: Boolean,
        entries: String,
    ) = value(change.old, change.oldCount, inverted, entries)

    fun value(
        value: String?,
        count: Int?,
        inverted: Boolean,
        entries: String,
    ): String =
        when {
            count != null -> entries.replace("%1\$d", count.toString())
            value.isNullOrEmpty() -> unset
            value.equals("true", ignoreCase = true) -> if (inverted) off else on
            value.equals("false", ignoreCase = true) -> if (inverted) on else off
            value.startsWith("(") -> entries.replace("%1\$d", "1")
            value.length > VALUE_LENGTH -> value.take(VALUE_LENGTH) + "…"
            else -> value
        }
}

@Composable
private fun Summary(
    count: Int,
    changed: List<Server>,
    modifier: Modifier,
) {
    val powerCoordinator = koinInject<PowerCoordinator>()
    val running =
        changed.count { server ->
            key(server.id) {
                val state by powerCoordinator.getPowerState(server).collectAsState()
                state == PowerState.Running || state == PowerState.Starting
            }
        }
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (count == 0) {
                stringResource(Res.string.copy_nothing)
            } else {
                stringResource(Res.string.copy_summary_format, count, changed.size)
            },
            variant = TextVariant.Muted,
        )
        if (running > 0) Message(stringResource(Res.string.copy_restart_format, running), tone = Tone.Warning)
    }
}

private val SettingPage.tab: ServerDetailsTab
    get() =
        when (this) {
            SettingPage.GENERAL -> ServerDetailsTab.GENERAL
            SettingPage.ADMIN_AND_SECURITY -> ServerDetailsTab.ADMIN_AND_SECURITY
            SettingPage.MAP_AND_MODS -> ServerDetailsTab.MAP_AND_MODS
            SettingPage.TRANSFERS -> ServerDetailsTab.TRANSFERS
            SettingPage.ENVIRONMENT -> ServerDetailsTab.ENVIRONMENT
            SettingPage.RULES -> ServerDetailsTab.RULES
            SettingPage.PLAYER -> ServerDetailsTab.PLAYER
            SettingPage.DINO_SETTINGS -> ServerDetailsTab.DINO_SETTINGS
            SettingPage.STRUCTURES_AND_ITEMS -> ServerDetailsTab.STRUCTURES_AND_ITEMS
            SettingPage.CHAT_AND_HUD -> ServerDetailsTab.CHAT_AND_HUD
            SettingPage.ADVANCED_AND_LAUNCH -> ServerDetailsTab.ADVANCED_AND_LAUNCH
            SettingPage.TABLES -> ServerDetailsTab.TABLES
            SettingPage.CONFIG_EDITOR -> ServerDetailsTab.CONFIG_EDITOR
        }
