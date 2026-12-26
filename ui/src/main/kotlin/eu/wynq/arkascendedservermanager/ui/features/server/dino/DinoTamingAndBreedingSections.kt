package eu.wynq.arkascendedservermanager.ui.features.server.dino

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_dino_allow_cryo_fridge_saddle_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_allow_cryo_fridge_saddle_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_anyone_imprint_cuddle_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_anyone_imprint_cuddle_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_cuddle_grace_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_cuddle_grace_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_cuddle_interval_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_cuddle_interval_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_cuddle_lose_quality_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_cuddle_lose_quality_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_food_consumption_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_food_consumption_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_imprint_amount_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_imprint_amount_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_imprinting_stat_scale_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_imprinting_stat_scale_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_mature_speed_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_baby_mature_speed_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_breeding_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_cryo_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_disable_cryopod_enemy_check_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_disable_cryopod_enemy_check_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_disable_cryopod_fridge_requirement_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_disable_cryopod_fridge_requirement_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_disable_imprint_buff_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_disable_imprint_buff_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_egg_hatch_speed_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_egg_hatch_speed_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_food_drain_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_food_drain_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_gacha_unhappy_caves_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_gacha_unhappy_caves_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_level_up_animations_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_level_up_animations_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_mating_interval_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_mating_interval_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_mating_speed_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_mating_speed_multiplier_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_other_header
import arkascendedservermanager.ui.generated.resources.server_details_dino_taming_header
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.ui.components.FormCheckboxField
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.GroupHeader
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@Composable
internal fun ColumnScope.dinoTamingAndBreedingSections(
    server: Server,
    component: ServerComponent,
) {
    server.run {
        GroupHeader(stringResource(Res.string.server_details_dino_taming_header))
        FormFloatSliderField(
            value = gameUserSettings.serverSettings.dinoCharacterFoodDrainMultiplier,
            onValueChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(dinoCharacterFoodDrainMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_food_drain_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_food_drain_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormCheckboxField(
            checked = gameUserSettings.serverSettings.allowAnyoneBabyImprintCuddle,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(allowAnyoneBabyImprintCuddle = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_anyone_imprint_cuddle_label),
            hint = stringResource(Res.string.server_details_dino_anyone_imprint_cuddle_hint),
        )
        FormCheckboxField(
            checked = gameUserSettings.serverSettings.disableImprintDinoBuff,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(disableImprintDinoBuff = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_disable_imprint_buff_label),
            hint = stringResource(Res.string.server_details_dino_disable_imprint_buff_hint),
        )
        FormCheckboxField(
            checked = gameUserSettings.serverSettings.forceGachaUnhappyInCaves,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(forceGachaUnhappyInCaves = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_gacha_unhappy_caves_label),
            hint = stringResource(Res.string.server_details_dino_gacha_unhappy_caves_hint),
        )

        GroupHeader(stringResource(Res.string.server_details_dino_breeding_header))
        FormFloatSliderField(
            value = game.shooterGameMode.matingIntervalMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(matingIntervalMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_mating_interval_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_mating_interval_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.matingSpeedMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(matingSpeedMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_mating_speed_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_mating_speed_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.eggHatchSpeedMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(eggHatchSpeedMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_egg_hatch_speed_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_egg_hatch_speed_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.babyMatureSpeedMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(babyMatureSpeedMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_baby_mature_speed_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_baby_mature_speed_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.babyFoodConsumptionSpeedMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode = it.shooterGameMode.copy(babyFoodConsumptionSpeedMultiplier = newval),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_baby_food_consumption_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_baby_food_consumption_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.babyImprintAmountMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(babyImprintAmountMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_baby_imprint_amount_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_baby_imprint_amount_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.babyImprintingStatScaleMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode = it.shooterGameMode.copy(babyImprintingStatScaleMultiplier = newval),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_baby_imprinting_stat_scale_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_baby_imprinting_stat_scale_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.babyCuddleIntervalMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(babyCuddleIntervalMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_baby_cuddle_interval_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_baby_cuddle_interval_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.babyCuddleGracePeriodMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(babyCuddleGracePeriodMultiplier = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_baby_cuddle_grace_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_baby_cuddle_grace_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.babyCuddleLoseImprintQualitySpeedMultiplier,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                babyCuddleLoseImprintQualitySpeedMultiplier = newval,
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_baby_cuddle_lose_quality_multiplier_label),
            hint = stringResource(Res.string.server_details_dino_baby_cuddle_lose_quality_multiplier_hint),
            valueRange = 0.0f..10.0f,
            showManualInput = true,
            allowOutsideRange = true,
            labelPosition = eu.wynq.arkascendedservermanager.ui.components.LabelPosition.Above,
        )

        GroupHeader(stringResource(Res.string.server_details_dino_cryo_header))
        FormCheckboxField(
            checked = gameUserSettings.serverSettings.allowCryoFridgeOnSaddle,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(allowCryoFridgeOnSaddle = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_allow_cryo_fridge_saddle_label),
            hint = stringResource(Res.string.server_details_dino_allow_cryo_fridge_saddle_hint),
        )
        FormCheckboxField(
            checked = gameUserSettings.serverSettings.disableCryopodEnemyCheck,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(disableCryopodEnemyCheck = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_disable_cryopod_enemy_check_label),
            hint = stringResource(Res.string.server_details_dino_disable_cryopod_enemy_check_hint),
        )
        FormCheckboxField(
            checked = gameUserSettings.serverSettings.disableCryopodFridgeRequirement,
            onCheckedChange = { newval ->
                component.updateServerGameUserSettings {
                    it.copy(serverSettings = it.serverSettings.copy(disableCryopodFridgeRequirement = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_disable_cryopod_fridge_requirement_label),
            hint = stringResource(Res.string.server_details_dino_disable_cryopod_fridge_requirement_hint),
        )

        GroupHeader(stringResource(Res.string.server_details_dino_other_header))
        FormCheckboxField(
            checked = game.shooterGameMode.useDinoLevelUpAnimations,
            onCheckedChange = { newval ->
                component.updateServerGame {
                    it.copy(shooterGameMode = it.shooterGameMode.copy(useDinoLevelUpAnimations = newval))
                }
            },
            label = stringResource(Res.string.server_details_dino_level_up_animations_label),
            hint = stringResource(Res.string.server_details_dino_level_up_animations_hint),
        )
    }
}
