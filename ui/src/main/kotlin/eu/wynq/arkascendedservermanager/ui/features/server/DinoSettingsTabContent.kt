package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_dino_settings_tab
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.ui.components.optionScrollState
import eu.wynq.arkascendedservermanager.ui.features.server.dino.dinoCoreSections
import eu.wynq.arkascendedservermanager.ui.features.server.dino.dinoPerLevelTamedAddSection
import eu.wynq.arkascendedservermanager.ui.features.server.dino.dinoPerLevelTamedAffinitySection
import eu.wynq.arkascendedservermanager.ui.features.server.dino.dinoPerLevelTamedSection
import eu.wynq.arkascendedservermanager.ui.features.server.dino.dinoPerLevelWildSection
import eu.wynq.arkascendedservermanager.ui.features.server.dino.dinoTamingAndBreedingSections
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.GroupHeader
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.component.scrollbarContentSafePadding
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@Composable
fun DinoSettingsTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value

    VerticallyScrollableContainer(scrollState = optionScrollState()) {
        Column(
            modifier = Modifier.padding(end = scrollbarContentSafePadding()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            model.server?.let { server ->
                GroupHeader(stringResource(Res.string.server_details_dino_settings_tab))
                dinoCoreSections(server, component)
                dinoTamingAndBreedingSections(server, component)
                dinoPerLevelTamedSection(server, component)
                dinoPerLevelTamedAddSection(server, component)
                dinoPerLevelTamedAffinitySection(server, component)
                dinoPerLevelWildSection(server, component)
            }
        }
    }
}
