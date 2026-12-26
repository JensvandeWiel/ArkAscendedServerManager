package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_player_allow_flyer_carry_pve_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_allow_flyer_carry_pve_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_crafting_speed_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_crafting_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_food_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_food_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_fortitude_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_fortitude_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_health_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_health_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_melee_damage_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_melee_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_movement_speed_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_movement_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_multipliers_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_multipliers_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_oxygen_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_oxygen_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_stamina_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_stamina_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_temperature_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_temperature_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_torpidity_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_torpidity_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_water_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_water_label
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_weight_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_base_stat_weight_label
import arkascendedservermanager.ui.generated.resources.server_details_player_crafting_skill_bonus_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_crafting_skill_bonus_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_damage_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_damage_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_food_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_food_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_harvesting_damage_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_harvesting_damage_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_health_recovery_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_health_recovery_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_implant_suicide_cd_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_implant_suicide_cd_label
import arkascendedservermanager.ui.generated.resources.server_details_player_max_fall_speed_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_max_fall_speed_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_oxygen_swim_speed_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_oxygen_swim_speed_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_crafting_speed_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_crafting_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_food_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_food_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_fortitude_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_fortitude_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_health_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_health_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_melee_damage_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_melee_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_movement_speed_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_movement_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_oxygen_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_oxygen_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_stamina_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_stamina_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_stats_multipliers_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_stats_multipliers_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_temperature_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_temperature_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_torpidity_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_torpidity_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_water_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_water_label
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_weight_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_per_level_weight_label
import arkascendedservermanager.ui.generated.resources.server_details_player_resistance_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_resistance_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_stamina_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_stamina_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_tab
import arkascendedservermanager.ui.generated.resources.server_details_player_water_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_water_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_player_xp_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_player_xp_multiplier_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.core.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.components.optionScrollState
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.GroupHeader
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.component.scrollbarContentSafePadding
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@Composable
fun PlayerTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value

    VerticallyScrollableContainer(scrollState = optionScrollState()) {
        Column(
            modifier = Modifier.padding(end = scrollbarContentSafePadding()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            model.server?.run {
                GroupHeader(stringResource(Res.string.server_details_player_tab))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FormCheckboxField(
                            gameUserSettings.serverSettings.allowFlyerCarryPvE,
                            onCheckedChange = { newval ->
                                component.updateServerGameUserSettings {
                                    it.copy(serverSettings = it.serverSettings.copy(allowFlyerCarryPvE = newval))
                                }
                            },
                            label = stringResource(Res.string.server_details_player_allow_flyer_carry_pve_label),
                            hint = stringResource(Res.string.server_details_player_allow_flyer_carry_pve_hint),
                        )
                    }
                }

                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.xpMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(serverSettings = it.serverSettings.copy(xpMultiplier = newval))
                        }
                    },
                    label = stringResource(Res.string.server_details_player_xp_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_xp_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.playerDamageMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(serverSettings = it.serverSettings.copy(playerDamageMultiplier = newval))
                        }
                    },
                    label = stringResource(Res.string.server_details_player_damage_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_damage_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.playerResistanceMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(serverSettings = it.serverSettings.copy(playerResistanceMultiplier = newval))
                        }
                    },
                    label = stringResource(Res.string.server_details_player_resistance_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_resistance_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.playerCharacterWaterDrainMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(
                                serverSettings = it.serverSettings.copy(playerCharacterWaterDrainMultiplier = newval),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_water_drain_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_water_drain_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.playerCharacterFoodDrainMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(
                                serverSettings = it.serverSettings.copy(playerCharacterFoodDrainMultiplier = newval),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_food_drain_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_food_drain_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.playerCharacterStaminaDrainMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(
                                serverSettings = it.serverSettings.copy(playerCharacterStaminaDrainMultiplier = newval),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_stamina_drain_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_stamina_drain_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.playerCharacterHealthRecoveryMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(
                                serverSettings =
                                    it.serverSettings.copy(
                                        playerCharacterHealthRecoveryMultiplier = newval,
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_health_recovery_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_health_recovery_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = game.shooterGameMode.playerHarvestingDamageMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode = it.shooterGameMode.copy(playerHarvestingDamageMultiplier = newval),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_harvesting_damage_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_harvesting_damage_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = game.shooterGameMode.craftingSkillBonusMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(craftingSkillBonusMultiplier = newval))
                        }
                    },
                    label = stringResource(Res.string.server_details_player_crafting_skill_bonus_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_crafting_skill_bonus_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                FormFloatSliderField(
                    value = game.shooterGameMode.maxFallSpeedMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(maxFallSpeedMultiplier = newval))
                        }
                    },
                    label = stringResource(Res.string.server_details_player_max_fall_speed_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_max_fall_speed_multiplier_hint),
                    valueRange = 0.1f..5.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )
                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.oxygenSwimSpeedStatMultiplier,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(serverSettings = it.serverSettings.copy(oxygenSwimSpeedStatMultiplier = newval))
                        }
                    },
                    label = stringResource(Res.string.server_details_player_oxygen_swim_speed_multiplier_label),
                    hint = stringResource(Res.string.server_details_player_oxygen_swim_speed_multiplier_hint),
                    valueRange = 0.1f..10.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )
                FormFloatSliderField(
                    value = gameUserSettings.serverSettings.implantSuicideCd,
                    onValueChange = { newval ->
                        component.updateServerGameUserSettings {
                            it.copy(serverSettings = it.serverSettings.copy(implantSuicideCd = newval))
                        }
                    },
                    label = stringResource(Res.string.server_details_player_implant_suicide_cd_label),
                    hint = stringResource(Res.string.server_details_player_implant_suicide_cd_hint),
                    valueRange = 0.0f..86_400.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                )

                CheckboxSectionHeader(
                    checked = game.shooterGameMode.playerBaseStatMultipliers != null,
                    onCheckedChange = { newVal ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            if (newVal) {
                                                ShooterGameMode
                                                    .createPlayerBaseStatMultipliersDefault()
                                            } else {
                                                null
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_multipliers_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_multipliers_hint),
                )

                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(0) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[0] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_health_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_health_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(1) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[1] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_stamina_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_stamina_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(2) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[2] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_torpidity_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_torpidity_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(3) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[3] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_oxygen_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_oxygen_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(4) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[4] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_food_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_food_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(5) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[5] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_water_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_water_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(6) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[6] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_temperature_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_temperature_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(7) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[7] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_weight_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_weight_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(8) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[8] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_melee_damage_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_melee_damage_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(9) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[9] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_movement_speed_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_movement_speed_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(10) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[10] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_fortitude_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_fortitude_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.playerBaseStatMultipliers?.get(11) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        playerBaseStatMultipliers =
                                            it.shooterGameMode.playerBaseStatMultipliers?.toMutableMap()?.apply {
                                                this[11] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_base_stat_crafting_speed_label),
                    hint = stringResource(Res.string.server_details_player_base_stat_crafting_speed_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.playerBaseStatMultipliers != null,
                )

                CheckboxSectionHeader(
                    checked = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                    onCheckedChange = { newVal ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            if (newVal) {
                                                ShooterGameMode
                                                    .createPerLevelStatsMultiplierPlayerDefault()
                                            } else {
                                                null
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_stats_multipliers_label),
                    hint = stringResource(Res.string.server_details_player_per_level_stats_multipliers_hint),
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(0) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[0] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_health_label),
                    hint = stringResource(Res.string.server_details_player_per_level_health_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(1) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[1] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_stamina_label),
                    hint = stringResource(Res.string.server_details_player_per_level_stamina_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(2) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[2] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_torpidity_label),
                    hint = stringResource(Res.string.server_details_player_per_level_torpidity_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(3) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[3] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_oxygen_label),
                    hint = stringResource(Res.string.server_details_player_per_level_oxygen_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(4) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[4] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_food_label),
                    hint = stringResource(Res.string.server_details_player_per_level_food_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(5) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[5] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_water_label),
                    hint = stringResource(Res.string.server_details_player_per_level_water_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(6) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[6] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_temperature_label),
                    hint = stringResource(Res.string.server_details_player_per_level_temperature_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(7) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[7] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_weight_label),
                    hint = stringResource(Res.string.server_details_player_per_level_weight_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(8) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[8] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_melee_damage_label),
                    hint = stringResource(Res.string.server_details_player_per_level_melee_damage_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(9) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[9] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_movement_speed_label),
                    hint = stringResource(Res.string.server_details_player_per_level_movement_speed_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(10) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[10] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_fortitude_label),
                    hint = stringResource(Res.string.server_details_player_per_level_fortitude_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
                FormFloatSliderField(
                    value = game.shooterGameMode.perLevelStatsMultiplierPlayer?.get(11) ?: 1.0f,
                    onValueChange = { newval ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        perLevelStatsMultiplierPlayer =
                                            it.shooterGameMode.perLevelStatsMultiplierPlayer?.toMutableMap()?.apply {
                                                this[11] =
                                                    newval
                                            },
                                    ),
                            )
                        }
                    },
                    label = stringResource(Res.string.server_details_player_per_level_crafting_speed_label),
                    hint = stringResource(Res.string.server_details_player_per_level_crafting_speed_hint),
                    valueRange = 0.1f..25.0f,
                    showManualInput = true,
                    allowOutsideRange = true,
                    enabled = game.shooterGameMode.perLevelStatsMultiplierPlayer != null,
                )
            }
        }
    }
}
