package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.ServerTabSchemaDto
import eu.wynq.arkascendedservermanager.ui.components.LazyOptionList
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.components.LocalPageTitle
import eu.wynq.arkascendedservermanager.ui.features.server.general.ClusterSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.ClusterTributeSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.MapAndModsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.MotdSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.NameSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.PasswordsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.PortsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.SavesSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.ServerOptionsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.TransferSection
import eu.wynq.arkascendedservermanager.ui.features.server.search.customTabSearchIndex
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import kotlin.uuid.ExperimentalUuidApi

/** A part of a settings category that is written by hand; its name matches the `source` of the search entries. */
internal typealias CustomSection = Pair<String, @Composable (ServerComponent) -> Unit>

internal val customSections: Map<ServerDetailsTab, List<CustomSection>> =
    mapOf(
        ServerDetailsTab.GENERAL to
            listOf(
                "NameSection" to { component -> NameSection(component) },
                "PortsSection" to { component -> PortsSection(component) },
                "ServerOptionsSection" to { component -> ServerOptionsSection(component) },
                "MotdSection" to { component -> MotdSection(component) },
                "SavesSection" to { component -> SavesSection(component) },
            ),
        ServerDetailsTab.ADMIN_AND_SECURITY to
            listOf("PasswordsSection" to { component -> PasswordsSection(component) }),
        ServerDetailsTab.MAP_AND_MODS to
            listOf("MapAndModsSection" to { component -> MapAndModsSection(component) }),
        ServerDetailsTab.TRANSFERS to
            listOf(
                "ClusterSection" to { component -> ClusterSection(component) },
                "TransferSection" to { component -> TransferSection(component) },
                "ClusterTributeSection" to { component -> ClusterTributeSection(component) },
            ),
    )

/** The category a tab's options are shown in. */
internal val ServerDetailsTab.shownOn: ServerDetailsTab
    get() = if (this == ServerDetailsTab.MANAGEMENT) ServerDetailsTab.GENERAL else this

/** One settings category: its hand-written sections, then the options of its [schemas]. */
@OptIn(ExperimentalUuidApi::class)
@Composable
internal fun CategoryContent(
    component: ServerComponent,
    tab: ServerDetailsTab,
    schemas: List<ServerTabSchemaDto>,
) {
    val server =
        component.model
            .subscribeAsState()
            .value.server ?: return
    val navigation = LocalOptionSearchNavigation.current
    var changedOnly by remember(tab) { mutableStateOf(false) }
    // Taken when the filter is turned on, so that an option does not vanish while it is being edited.
    val shownIds =
        remember(tab, changedOnly) {
            if (changedOnly) changedFieldIds(server, schemas) else null
        }
    // A search result may be filtered out, so a search turns the filter off.
    var seenToken by remember(tab) { mutableStateOf(navigation?.targetToken ?: 0) }
    if (navigation != null && navigation.targetToken != seenToken) {
        seenToken = navigation.targetToken
        changedOnly = false
    }

    val sections = if (changedOnly) emptyList() else customSections[tab].orEmpty()
    val shown = schemas.map { it.onlyFields(shownIds) }
    val stateLabels = powerEventStates.associateWith { getPowerStateLabel(it) }
    val searchIndex =
        remember(tab, shown, stateLabels) {
            val names = customSections[tab].orEmpty().map { it.first }
            var offset = sections.size
            buildMap {
                if (names.isNotEmpty()) {
                    putAll(customTabSearchIndex(ServerDetailsTab.GENERAL) { names.indexOf(it.source) })
                    putAll(customTabSearchIndex(tab) { names.indexOf(it.source) })
                }
                shown.forEach { schema ->
                    schemaSearchIndex(schema, stateLabels).forEach { (name, item) -> put(name, item + offset) }
                    offset += schemaItemCount(schema)
                }
            }
        }

    CategoryTitle(tab) {
        // Hand-written settings have no single default to compare with.
        if (customSections[tab] == null) ChangedOnlySwitch(changedOnly) { changedOnly = it }
    }
    // A new list per category keeps the scroll position of one from leaking into the next.
    val title = categoryTitle(tab)
    key(tab, changedOnly) {
        CompositionLocalProvider(LocalPageTitle provides title) {
            LazyOptionList(searchIndex = searchIndex) {
                sections.forEach { (name, section) ->
                    item(key = name) { section(component) }
                }
                shown.forEach { schema -> schemaItems(component, server, schema) }
            }
        }
    }
}
