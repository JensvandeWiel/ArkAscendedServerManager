@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import eu.wynq.arkascendedservermanager.ui.components.LazyOptionList
import eu.wynq.arkascendedservermanager.ui.features.server.general.ClusterSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.ClusterTributeSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.MapAndModsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.MotdSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.NameAndPasswordsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.PortsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.SavesSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.ServerOptionsSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.TributeDownloadSection
import eu.wynq.arkascendedservermanager.ui.features.server.general.TributeUploadSection
import eu.wynq.arkascendedservermanager.ui.features.server.search.customTabSearchIndex
import kotlin.uuid.ExperimentalUuidApi

/** List order of the General tab; names match the `source` of the generated search entries. */
internal val generalSections: List<Pair<String, @Composable (ServerComponent) -> Unit>> =
    listOf(
        "NameAndPasswordsSection" to { component -> NameAndPasswordsSection(component) },
        "PortsSection" to { component -> PortsSection(component) },
        "MapAndModsSection" to { component -> MapAndModsSection(component) },
        "SavesSection" to { component -> SavesSection(component) },
        "MotdSection" to { component -> MotdSection(component) },
        "ClusterSection" to { component -> ClusterSection(component) },
        "TributeDownloadSection" to { component -> TributeDownloadSection(component) },
        "TributeUploadSection" to { component -> TributeUploadSection(component) },
        "ClusterTributeSection" to { component -> ClusterTributeSection(component) },
        "ServerOptionsSection" to { component -> ServerOptionsSection(component) },
    )

@Composable
fun GeneralTabContent(component: ServerComponent) {
    val sectionNames = generalSections.map { it.first }
    val searchIndex =
        remember { customTabSearchIndex(ServerDetailsTab.GENERAL) { sectionNames.indexOf(it.source) } }

    LazyOptionList(searchIndex = searchIndex) {
        generalSections.forEachIndexed { index, (_, section) ->
            item(key = "general_$index") {
                section(component)
            }
        }
    }
}
