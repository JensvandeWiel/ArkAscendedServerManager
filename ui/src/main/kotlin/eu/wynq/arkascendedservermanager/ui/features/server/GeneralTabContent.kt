@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.runtime.Composable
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
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun GeneralTabContent(component: ServerComponent) {
    LazyOptionList {
        item(key = "general_0") {
            NameAndPasswordsSection(component)
        }
        item(key = "general_1") {
            PortsSection(component)
        }
        item(key = "general_2") {
            MapAndModsSection(component)
        }
        item(key = "general_3") {
            SavesSection(component)
        }
        item(key = "general_4") {
            MotdSection(component)
        }
        item(key = "general_5") {
            ClusterSection(component)
        }
        item(key = "general_6") {
            TributeDownloadSection(component)
        }
        item(key = "general_7") {
            TributeUploadSection(component)
        }
        item(key = "general_8") {
            ClusterTributeSection(component)
        }
        item(key = "general_9") {
            ServerOptionsSection(component)
        }
    }
}
