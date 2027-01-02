package eu.wynq.arkascendedservermanager.ui.features.players

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.page_players
import com.rotaros.rui.components.ScrollArea
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** The global lists, which every server gets. */
@Composable
fun PlayersScreen() {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        PageHeader(stringResource(Res.string.page_players)) {}
        ScrollArea(Modifier.weight(1f).fillMaxSize()) {
            Column(Modifier.padding(end = Spacing.medium)) { PlayersAccess(clusterId = null) }
        }
    }
}
