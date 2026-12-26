package eu.wynq.arkascendedservermanager.ui.features.settings

import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.settings_save_failed
import arkascendedservermanager.ui.generated.resources.settings_steamcmd_path_changed_restart_required
import arkascendedservermanager.ui.generated.resources.settings_update_channel_changed_restart_required
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import eu.wynq.arkascendedservermanager.appcore.SettingsService
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannel
import eu.wynq.arkascendedservermanager.ui.helpers.UpdateChannelStore
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class SettingsComponent(
    componentContext: ComponentContext,
) : ComponentContext by componentContext,
    KoinComponent {
    val settingsService: SettingsService by inject()
    private val appScope: CoroutineScope by inject()
    private val _model: MutableValue<SettingsModel>
    val model: Value<SettingsModel> get() = _model

    init {
        val initialSettings = settingsService.settings.value
        val initialChannel = UpdateChannelStore.current()
        _model =
            MutableValue(
                SettingsModel(
                    dataPath = initialSettings?.dataPath ?: "",
                    initialDataPath = initialSettings?.dataPath ?: "",
                    steamCmdPath = initialSettings?.steamcmdPath ?: "",
                    initialSteamCmdPath = initialSettings?.steamcmdPath ?: "",
                    updateChannel = initialChannel,
                    initialUpdateChannel = initialChannel,
                ),
            )
    }

    fun onDataPathChanged(value: String) {
        val updatedModel = _model.value.copy(dataPath = value)
        _model.value = updatedModel.copy(dataPathError = !updatedModel.isDataPathValid())
    }

    fun onSteamCmdPathChanged(value: String) {
        val updatedModel = _model.value.copy(steamCmdPath = value)
        _model.value = updatedModel.copy(steamCmdPathError = !updatedModel.isSteamCmdPathValid())
    }

    fun onUpdateChannelChanged(value: UpdateChannel) {
        _model.value = _model.value.copy(updateChannel = value)
    }

    fun saveSettings() {
        val currentModel = _model.value
        if (!currentModel.isDataPathValid()) {
            _model.value = currentModel.copy(dataPathError = true)
            return
        }

        if (!currentModel.isSteamCmdPathValid()) {
            _model.value = currentModel.copy(steamCmdPathError = true)
            return
        }

        if (!currentModel.isDirty()) return

        val saveResult =
            settingsService.updateSettings(
                Settings(
                    dataPath = currentModel.dataPath,
                    steamcmdPath = currentModel.steamCmdPath,
                ),
            )

        val saveError = saveResult.exceptionOrNull()?.message ?: settingsService.error.value
        if (saveResult.isFailure || saveError != null) {
            val message = saveError ?: "Unknown error"
            appScope.launch {
                ToastBannerManager.show(
                    type = ToastBannerType.ERROR,
                    title = getString(Res.string.settings_save_failed),
                    text = message,
                )
            }
            _model.value = currentModel.copy(dataPathError = true, steamCmdPathError = true)
        } else {
            UpdateChannelStore.save(currentModel.updateChannel)
            if (currentModel.steamCmdPath != currentModel.initialSteamCmdPath) {
                appScope.launch {
                    ToastBannerManager.show(
                        type = ToastBannerType.INFO,
                        text = getString(Res.string.settings_steamcmd_path_changed_restart_required),
                    )
                }
            }
            if (currentModel.updateChannel != currentModel.initialUpdateChannel) {
                appScope.launch {
                    ToastBannerManager.show(
                        type = ToastBannerType.INFO,
                        text = getString(Res.string.settings_update_channel_changed_restart_required),
                    )
                }
            }
            _model.value =
                currentModel.copy(
                    dataPathError = false,
                    steamCmdPathError = false,
                    initialDataPath = currentModel.dataPath,
                    initialSteamCmdPath = currentModel.steamCmdPath,
                    initialUpdateChannel = currentModel.updateChannel,
                )
        }
    }
}
