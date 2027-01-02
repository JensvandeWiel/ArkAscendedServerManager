package eu.wynq.arkascendedservermanager.ui.features.clusters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.page_all_servers
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Orientation
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.TabsVariant
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.components.SidePanel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val NAV_WIDTH = 13f

/** What applies to every server at once. */
@Composable
fun AllServersScreen(component: ClustersComponent) {
    val model by component.model.subscribeAsState()
    val shown = features.filter { it.allServers != null }
    val page = model.page.takeIf { it.allServers != null } ?: shown.first()

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        PageHeader(stringResource(Res.string.page_all_servers)) {}
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
            SidePanel(NAV_WIDTH) {
                TabList(
                    shown.map { Option(it, stringResource(it.title)) },
                    page,
                    component::show,
                    Modifier.fillMaxWidth(),
                    orientation = Orientation.Vertical,
                    variant = TabsVariant.Ghost,
                )
            }
            ScrollArea(Modifier.weight(1f).fillMaxSize()) {
                Column(Modifier.fillMaxWidth().padding(end = Spacing.medium, bottom = Spacing.medium)) {
                    page.allServers?.invoke(component)
                }
            }
        }
    }
}
