@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.copy

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.copy_done_format
import arkascendedservermanager.ui.generated.resources.copy_failed_format
import eu.wynq.arkascendedservermanager.appapi.ServersService
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.uuid.ExperimentalUuidApi

/** Saves each server as the settings page would; one that would become invalid is left as it was. */
internal fun saveCopies(
    serversService: ServersService,
    copies: List<Server>,
) {
    val failed = copies.filter { serversService.updateServer(it).isFailure }

    CoroutineScope(Dispatchers.Main).launch {
        if (failed.isEmpty()) {
            ToastBannerManager.show(ToastBannerType.SUCCESS, getString(Res.string.copy_done_format, copies.size))
        } else {
            val names = failed.joinToString { it.profileName }
            ToastBannerManager.show(ToastBannerType.ERROR, getString(Res.string.copy_failed_format, names))
        }
    }
}
