@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.copy

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.copy_done_format
import arkascendedservermanager.ui.generated.resources.copy_failed_format
import eu.wynq.arkascendedservermanager.appapi.ServerInfoService
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.uuid.ExperimentalUuidApi

private val logger = KotlinLogging.logger {}

/** Saves each server as the settings page would; one that would become invalid is left as it was. */
internal fun saveCopies(
    serversService: ServersService,
    infoService: ServerInfoService,
    copies: List<Server>,
) {
    val failed =
        copies.filterNot { copy ->
            val before = serversService.servers.value[copy.id]
            val broken = !copy.validate() && before?.validate() == true
            !broken &&
                serversService
                    .updateServer(copy)
                    .mapCatching { infoService.createStartupScript(copy).getOrThrow() }
                    .onFailure { logger.error(it) { "Failed to copy settings to ${copy.profileName} (${copy.id})" } }
                    .isSuccess
        }

    CoroutineScope(Dispatchers.Main).launch {
        if (failed.isEmpty()) {
            ToastBannerManager.show(ToastBannerType.SUCCESS, getString(Res.string.copy_done_format, copies.size))
        } else {
            val names = failed.joinToString { it.profileName }
            ToastBannerManager.show(ToastBannerType.ERROR, getString(Res.string.copy_failed_format, names))
        }
    }
}
