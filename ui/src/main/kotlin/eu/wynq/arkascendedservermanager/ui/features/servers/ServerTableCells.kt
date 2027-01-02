@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.port_clash_title
import arkascendedservermanager.ui.generated.resources.servers_mods_format
import arkascendedservermanager.ui.generated.resources.transfers_blocked_title
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import eu.wynq.arkascendedservermanager.appapi.ini.blocksTransfers
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.portClashes
import eu.wynq.arkascendedservermanager.ui.components.WarningMark
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Composable
internal fun NameCell(
    server: Server,
    portsClash: Boolean,
) {
    val mods = server.gameUserSettings.serverSettings.activeMods.size
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(server.profileName, scale = TextScale.Sm)
            if (portsClash) WarningMark(stringResource(Res.string.port_clash_title))
        }
        Text(
            listOfNotNull(
                server.settings.administration.map,
                ":${server.settings.administration.serverPort}",
                if (mods > 0) stringResource(Res.string.servers_mods_format, mods) else null,
            ).joinToString(" · "),
            variant = TextVariant.Muted,
        )
    }
}

@Composable
internal fun ClusterCell(
    server: Server,
    none: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(server.cluster?.name ?: none, scale = TextScale.Sm)
        if (server.cluster != null && server.gameUserSettings.serverSettings.blocksTransfers) {
            WarningMark(stringResource(Res.string.transfers_blocked_title))
        }
    }
}

internal fun clashingServers(servers: List<Server>): Set<Uuid> =
    portClashes(servers).flatMapTo(mutableSetOf()) { clash -> clash.servers.map { it.id } }
