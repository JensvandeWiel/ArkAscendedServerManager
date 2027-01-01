package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_active_event_hint
import arkascendedservermanager.ui.generated.resources.server_details_active_event_label
import arkascendedservermanager.ui.generated.resources.server_details_custom_dynamic_config_url_hint
import arkascendedservermanager.ui.generated.resources.server_details_custom_live_tuning_url_hint
import arkascendedservermanager.ui.generated.resources.server_details_custom_live_tuning_url_label
import arkascendedservermanager.ui.generated.resources.server_details_disable_battleye_hint
import arkascendedservermanager.ui.generated.resources.server_details_disable_battleye_label
import arkascendedservermanager.ui.generated.resources.server_details_disable_custom_cosmetics_hint
import arkascendedservermanager.ui.generated.resources.server_details_disable_custom_cosmetics_label
import arkascendedservermanager.ui.generated.resources.server_details_easter_colors_hint
import arkascendedservermanager.ui.generated.resources.server_details_easter_colors_label
import arkascendedservermanager.ui.generated.resources.server_details_force_respawn_dinos_hint
import arkascendedservermanager.ui.generated.resources.server_details_force_respawn_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_group_server_options
import arkascendedservermanager.ui.generated.resources.server_details_idle_player_kick_enabled_hint
import arkascendedservermanager.ui.generated.resources.server_details_idle_player_kick_enabled_label
import arkascendedservermanager.ui.generated.resources.server_details_idle_player_kick_time_hint
import arkascendedservermanager.ui.generated.resources.server_details_no_dinos_hint
import arkascendedservermanager.ui.generated.resources.server_details_no_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_server_locale_hint
import arkascendedservermanager.ui.generated.resources.server_details_server_locale_label
import arkascendedservermanager.ui.generated.resources.server_details_slots_hint
import arkascendedservermanager.ui.generated.resources.server_details_slots_label
import arkascendedservermanager.ui.generated.resources.server_details_use_dynamic_config_hint
import arkascendedservermanager.ui.generated.resources.server_details_use_dynamic_config_label
import arkascendedservermanager.ui.generated.resources.server_details_use_event_colors_hint
import arkascendedservermanager.ui.generated.resources.server_details_use_event_colors_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.server.defaultValueString
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormNullableTextField
import eu.wynq.arkascendedservermanager.ui.components.FormOptionalTextField
import eu.wynq.arkascendedservermanager.ui.components.FormSelectField
import eu.wynq.arkascendedservermanager.ui.components.FormSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormToggleableNullableTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource

@Composable
fun ServerOptionsSection(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val serverOptionsGroupLabel = stringResource(Res.string.server_details_group_server_options)
    val idlePlayerKickTimeHint = stringResource(Res.string.server_details_idle_player_kick_time_hint)
    val idlePlayerKickEnabledLabel = stringResource(Res.string.server_details_idle_player_kick_enabled_label)
    val idlePlayerKickEnabledHint = stringResource(Res.string.server_details_idle_player_kick_enabled_hint)
    val useDynamicConfigLabel = stringResource(Res.string.server_details_use_dynamic_config_label)
    val useDynamicConfigHint = stringResource(Res.string.server_details_use_dynamic_config_hint)
    val customDynamicConfigUrlHint = stringResource(Res.string.server_details_custom_dynamic_config_url_hint)
    val customLiveTuningUrlLabel = stringResource(Res.string.server_details_custom_live_tuning_url_label)
    val customLiveTuningUrlHint = stringResource(Res.string.server_details_custom_live_tuning_url_hint)
    val slotsLabel = stringResource(Res.string.server_details_slots_label)
    val slotsHint = stringResource(Res.string.server_details_slots_hint)
    val serverLocaleLabel = stringResource(Res.string.server_details_server_locale_label)
    val serverLocaleHint = stringResource(Res.string.server_details_server_locale_hint)
    val disableBattlEyeLabel = stringResource(Res.string.server_details_disable_battleye_label)
    val disableBattlEyeHint = stringResource(Res.string.server_details_disable_battleye_hint)
    val disableCustomCosmeticsLabel = stringResource(Res.string.server_details_disable_custom_cosmetics_label)
    val disableCustomCosmeticsHint = stringResource(Res.string.server_details_disable_custom_cosmetics_hint)
    val forceRespawnDinosLabel = stringResource(Res.string.server_details_force_respawn_dinos_label)
    val forceRespawnDinosHint = stringResource(Res.string.server_details_force_respawn_dinos_hint)
    val noDinosLabel = stringResource(Res.string.server_details_no_dinos_label)
    val noDinosHint = stringResource(Res.string.server_details_no_dinos_hint)
    val easterColorsLabel = stringResource(Res.string.server_details_easter_colors_label)
    val easterColorsHint = stringResource(Res.string.server_details_easter_colors_hint)
    val useEventColorsLabel = stringResource(Res.string.server_details_use_event_colors_label)
    val useEventColorsHint = stringResource(Res.string.server_details_use_event_colors_hint)
    val activeEventLabel = stringResource(Res.string.server_details_active_event_label)
    val activeEventHint = stringResource(Res.string.server_details_active_event_hint)

    model.server?.run {
        SectionHeader(serverOptionsGroupLabel)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FormCheckboxField(
                settings.options.enableIdlePlayerKick,
                onCheckedChange = { newValue ->
                    component.updateServerOptions {
                        it.copy(enableIdlePlayerKick = newValue)
                    }
                },
                label = idlePlayerKickEnabledLabel,
                hint = idlePlayerKickEnabledHint,
            )
            FormSliderField(
                value = gameUserSettings.serverSettings.kickIdlePlayersPeriod,
                onValueChange = { newValue ->
                    component.updateServerGameUserSettings {
                        it.copy(serverSettings = it.serverSettings.copy(kickIdlePlayersPeriod = newValue))
                    }
                },
                label = null,
                valueRange = 0..7200,
                hint = idlePlayerKickTimeHint,
                allowOutsideRange = true,
                showManualInput = true,
                enabled = settings.options.enableIdlePlayerKick,
                error =
                    if (settings.options.enableIdlePlayerKick) {
                        !gameUserSettings.serverSettings
                            .validateKickIdlePlayersPeriod()
                    } else {
                        false
                    },
            )
        }
        FormToggleableNullableTextField(
            value = gameUserSettings.serverSettings.customDynamicConfigUrl,
            onValueChange = { newValue: String? ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(customDynamicConfigUrl = newValue))
                }
            },
            enabled = settings.options.useDynamicConfig,
            onEnabledChange = { newValue ->
                component.updateServerOptions {
                    it.copy(useDynamicConfig = newValue)
                }
            },
            label = useDynamicConfigLabel,
            hint = useDynamicConfigHint,
            fieldHint = customDynamicConfigUrlHint,
            error = !gameUserSettings.serverSettings.validateCustomDynamicConfigUrl(),
        )
        FormOptionalTextField(
            value = gameUserSettings.serverSettings.customLiveTuningUrl,
            onValueChange = { newValue ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(customLiveTuningUrl = newValue))
                }
            },
            defaultValue =
                checkNotNull(ServerSettings::customLiveTuningUrl.defaultValueString) {
                    "Missing default for customLiveTuningUrl"
                },
            label = customLiveTuningUrlLabel,
            hint = customLiveTuningUrlHint,
        )
        FormSliderField(
            value = settings.administration.slots,
            onValueChange = { newValue ->
                component.updateServerAdministrationSettings {
                    it.copy(slots = newValue)
                }
            },
            label = slotsLabel,
            valueRange = 1..250,
            error = !settings.administration.validateSlots(),
            hint = slotsHint,
            allowOutsideRange = true,
            showManualInput = true,
        )
        FormSelectField(
            value = settings.administration.culture,
            onValueChange = { newValue ->
                component.updateServerAdministrationSettings {
                    it.copy(culture = newValue)
                }
            },
            options = settings.administration.locales,
            optionLabel = { localeOption ->
                localeOption ?: ""
            },
            label = serverLocaleLabel,
            hint = serverLocaleHint,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.fillMaxWidth().weight(1f)) {
                FormCheckboxField(
                    settings.options.noBattlEye,
                    onCheckedChange = { newValue ->
                        component.updateServerOptions {
                            it.copy(noBattlEye = newValue)
                        }
                    },
                    label = disableBattlEyeLabel,
                    hint = disableBattlEyeHint,
                )
                FormCheckboxField(
                    settings.options.disableCustomCosmetics,
                    onCheckedChange = { newValue ->
                        component.updateServerOptions {
                            it.copy(disableCustomCosmetics = newValue)
                        }
                    },
                    label = disableCustomCosmeticsLabel,
                    hint = disableCustomCosmeticsHint,
                )
                FormCheckboxField(
                    settings.options.forceRespawnDinos,
                    onCheckedChange = { newValue ->
                        component.updateServerOptions {
                            it.copy(forceRespawnDinos = newValue)
                        }
                    },
                    label = forceRespawnDinosLabel,
                    hint = forceRespawnDinosHint,
                )
            }
            Column(Modifier.fillMaxWidth().weight(1f)) {
                FormCheckboxField(
                    settings.options.noDinos,
                    onCheckedChange = { newValue ->
                        component.updateServerOptions {
                            it.copy(noDinos = newValue)
                        }
                    },
                    label = noDinosLabel,
                    hint = noDinosHint,
                )
                FormCheckboxField(
                    settings.options.easterColors,
                    onCheckedChange = { newValue ->
                        component.updateServerOptions {
                            it.copy(easterColors = newValue)
                        }
                    },
                    label = easterColorsLabel,
                    hint = easterColorsHint,
                )
                FormCheckboxField(
                    settings.options.useEventColors,
                    onCheckedChange = { newValue ->
                        component.updateServerOptions {
                            it.copy(useEventColors = newValue)
                        }
                    },
                    label = useEventColorsLabel,
                    hint = useEventColorsHint,
                )
            }
        }
        FormNullableTextField(
            value = settings.administration.activeEvent,
            onValueChange = { newValue ->
                component.updateServerAdministrationSettings {
                    it.copy(activeEvent = newValue?.trim())
                }
            },
            label = activeEventLabel,
            hint = activeEventHint,
            error = !settings.administration.validateActiveEvent(),
        )
    }
}
