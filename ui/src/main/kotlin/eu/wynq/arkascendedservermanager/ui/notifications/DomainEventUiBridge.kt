package eu.wynq.arkascendedservermanager.ui.notifications

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.error_unknown
import arkascendedservermanager.ui.generated.resources.server_install_error_steamcmd_path_not_configured
import arkascendedservermanager.ui.generated.resources.server_install_toast_failed
import arkascendedservermanager.ui.generated.resources.server_install_toast_success
import arkascendedservermanager.ui.generated.resources.server_power_kill_failed
import arkascendedservermanager.ui.generated.resources.server_power_start_failed
import arkascendedservermanager.ui.generated.resources.server_power_stop_failed
import arkascendedservermanager.ui.generated.resources.server_save_failed
import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.DomainEvents
import eu.wynq.arkascendedservermanager.appapi.PowerOperation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString

/**
 * Translates headless [DomainEvent]s from `:app-core` into localized desktop toast banners.
 */
object DomainEventUiBridge {
    fun bind(
        eventBus: DomainEvents,
        scope: CoroutineScope,
    ): Job =
        scope.launch {
            eventBus.events.collect { event ->
                val unknown = getString(Res.string.error_unknown)
                val (type, text, timeout) =
                    when (event) {
                        is DomainEvent.InstallCompleted ->
                            Triple(
                                ToastBannerType.SUCCESS,
                                getString(Res.string.server_install_toast_success, event.profileName),
                                5_000L,
                            )
                        is DomainEvent.InstallFailed ->
                            Triple(
                                ToastBannerType.ERROR,
                                getString(
                                    Res.string.server_install_toast_failed,
                                    event.profileName,
                                    event.reason ?: unknown,
                                ),
                                null,
                            )
                        is DomainEvent.InstallSteamCmdNotConfigured ->
                            Triple(
                                ToastBannerType.ERROR,
                                getString(Res.string.server_install_error_steamcmd_path_not_configured),
                                null,
                            )
                        is DomainEvent.PowerOperationFailed -> {
                            val reason = event.reason?.takeIf { it.isNotBlank() } ?: unknown
                            val message =
                                when (event.operation) {
                                    PowerOperation.START ->
                                        getString(
                                            Res.string.server_power_start_failed,
                                            event.profileName,
                                            reason,
                                        )
                                    PowerOperation.STOP ->
                                        getString(
                                            Res.string.server_power_stop_failed,
                                            event.profileName,
                                            reason,
                                        )
                                    PowerOperation.KILL ->
                                        getString(
                                            Res.string.server_power_kill_failed,
                                            event.profileName,
                                            reason,
                                        )
                                }
                            Triple(ToastBannerType.ERROR, message, null)
                        }
                        is DomainEvent.ServerOperationFailed -> {
                            // The other operations say so where they were started; a save can start in many places.
                            if (event.operation != "update") return@collect
                            val reason = event.reason ?: unknown
                            Triple(ToastBannerType.ERROR, getString(Res.string.server_save_failed, reason), null)
                        }
                        is DomainEvent.WebhookFailed,
                        is DomainEvent.SettingsSaveFailed,
                        is DomainEvent.ClusterOperationFailed,
                        -> return@collect
                    }

                withContext(Dispatchers.Main) {
                    ToastBannerManager.show(type = type, text = text, timeoutMillis = timeout)
                }
            }
        }
}
