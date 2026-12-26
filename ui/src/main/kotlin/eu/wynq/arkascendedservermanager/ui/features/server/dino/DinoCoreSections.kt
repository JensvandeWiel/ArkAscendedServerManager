package eu.wynq.arkascendedservermanager.ui.features.server.dino

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_dino_allow_raid_dino_feeding_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_allow_raid_dino_feeding_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_damage_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_damage_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_destroy_over_level_clamp_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_destroy_over_level_clamp_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_destroy_over_soft_limit_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_destroy_over_soft_limit_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_harvesting_damage_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_harvesting_damage_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_health_recovery_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_health_recovery_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_max_personal_tamed_dinos_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_max_personal_tamed_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_max_tamed_dinos_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_max_tamed_dinos_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_other_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_passive_tame_interval_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_passive_tame_interval_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_raid_food_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_raid_food_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_raid_settings_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_resistance_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_resistance_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_soft_tame_limit_countdown_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_soft_tame_limit_countdown_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_soft_tame_limit_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_soft_tame_limit_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_stamina_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_stamina_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_tame_limits_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_damage_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_damage_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_food_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_food_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_resistance_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_resistance_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_torpor_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_tamed_torpor_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_turret_damage_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_turret_damage_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_wild_food_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_wild_food_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_wild_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_wild_torpor_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_wild_torpor_drain_multiplier_label
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormSliderField
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.GroupHeader
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@Composable
internal fun ColumnScope.dinoCoreSections(
    server: Server,
    component: ServerComponent,
) {
    server.run {
        GroupHeader(stringResource(Res.string.server_details_dino_raid_settings_header))
        FormCheckboxField(
            gameUserSettings.serverSettings.allowRaidDinoFeeding,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(allowRaidDinoFeeding = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_allow_raid_dino_feeding_label),
            hint = stringResource(Res.string.server_details_dino_allow_raid_dino_feeding_hint),
        )
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.raidDinoCharacterFoodDrainMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(
                        serverSettings = it.serverSettings.copy(raidDinoCharacterFoodDrainMultiplier = newval),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_raid_food_drain_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_raid_food_drain_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )

        GroupHeader(stringResource(Res.string.server_details_dino_tame_limits_header))
        FormSliderField(
            value = gameUserSettings.serverSettings.maxPersonalTamedDinos,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(maxPersonalTamedDinos = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_max_personal_tamed_dinos_label),
            hint = stringResource(Res.string.server_details_dino_max_personal_tamed_dinos_hint),
            valueRange = 0..10000,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormSliderField(
            value = gameUserSettings.serverSettings.maxTamedDinos,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(maxTamedDinos = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_max_tamed_dinos_label),
            hint = stringResource(Res.string.server_details_dino_max_tamed_dinos_hint),
            valueRange = 0..10000,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormSliderField(
            value = gameUserSettings.serverSettings.maxTamedDinosSoftTameLimit,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(maxTamedDinosSoftTameLimit = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_soft_tame_limit_label),
            hint = stringResource(Res.string.server_details_dino_soft_tame_limit_hint),
            valueRange = 0..10000,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormSliderField(
            value = gameUserSettings.serverSettings.maxTamedDinosSoftTameLimitCountdownForDeletionDuration,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(
                        serverSettings =
                            it.serverSettings.copy(
                                maxTamedDinosSoftTameLimitCountdownForDeletionDuration = newval,
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_soft_tame_limit_countdown_label),
            hint = stringResource(Res.string.server_details_dino_soft_tame_limit_countdown_hint),
            valueRange = 0..604_800,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormCheckboxField(
            checked = gameUserSettings.serverSettings.destroyTamesOverTheSoftTameLimit,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(destroyTamesOverTheSoftTameLimit = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_destroy_over_soft_limit_label),
            hint = stringResource(Res.string.server_details_dino_destroy_over_soft_limit_hint),
        )
        FormSliderField(
            value = game.shooterGameMode.destroyTamesOverLevelClamp,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(destroyTamesOverLevelClamp = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_destroy_over_level_clamp_label),
            hint = stringResource(Res.string.server_details_dino_destroy_over_level_clamp_hint),
            valueRange = 0..5000,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )

        GroupHeader(stringResource(Res.string.server_details_dino_tamed_header))
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.dinoCharacterHealthRecoveryMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(
                        serverSettings = it.serverSettings.copy(dinoCharacterHealthRecoveryMultiplier = newval),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_health_recovery_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_health_recovery_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.dinoCharacterStaminaDrainMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(
                        serverSettings = it.serverSettings.copy(dinoCharacterStaminaDrainMultiplier = newval),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_stamina_drain_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_stamina_drain_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.tamedDinoDamageMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(tamedDinoDamageMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_tamed_damage_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_tamed_damage_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.tamedDinoResistanceMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(tamedDinoResistanceMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_tamed_resistance_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_tamed_resistance_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.tamedDinoCharacterFoodDrainMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                tamedDinoCharacterFoodDrainMultiplier = newval,
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_tamed_food_drain_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_tamed_food_drain_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.tamedDinoTorporDrainMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(tamedDinoTorporDrainMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_tamed_torpor_drain_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_tamed_torpor_drain_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.dinoHarvestingDamageMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(dinoHarvestingDamageMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_harvesting_damage_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_harvesting_damage_multiplier_hint),
            valueRange = 0.1f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.passiveTameIntervalMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(passiveTameIntervalMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_passive_tame_interval_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_passive_tame_interval_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )

        GroupHeader(stringResource(Res.string.server_details_dino_wild_header))
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.dinoDamageMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(dinoDamageMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_damage_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_damage_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.dinoResistanceMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(dinoResistanceMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_resistance_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_resistance_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.wildDinoCharacterFoodDrainMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                wildDinoCharacterFoodDrainMultiplier = newval,
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_wild_food_drain_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_wild_food_drain_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.wildDinoTorporDrainMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(wildDinoTorporDrainMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_wild_torpor_drain_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_wild_torpor_drain_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )

        GroupHeader(stringResource(Res.string.server_details_dino_other_header))
        FormFloatSliderField(
            value = game.shooterGameMode.dinoTurretDamageMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(dinoTurretDamageMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_turret_damage_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_turret_damage_multiplier_hint),
            valueRange = 0.1f..5.0f,
            showManualInput = true,
            allowOutsideRange = true,
        )
    }
}
