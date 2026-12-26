package eu.wynq.arkascendedservermanager.ui.features.server.dino

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_crafting_speed_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_crafting_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_food_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_food_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_fortitude_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_fortitude_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_health_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_health_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_melee_damage_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_melee_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_movement_speed_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_movement_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_oxygen_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_oxygen_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_stamina_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_stamina_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_stats_tamed_add_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_stats_tamed_add_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_temperature_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_temperature_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_torpidity_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_torpidity_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_water_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_water_label
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_weight_hint
import arkascendedservermanager.ui.generated.resources.server_details_dino_per_level_weight_label
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.ui.components.CheckboxSectionHeader
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
@Composable
internal fun ColumnScope.dinoPerLevelTamedAddSection(
    server: Server,
    component: ServerComponent,
) {
    server.run {
        CheckboxSectionHeader(
            checked = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
            onCheckedChange = { newVal ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    if (newVal) {
                                        ShooterGameMode
                                            .createPerLevelStatsMultiplierDinoTamedAddDefault()
                                    } else {
                                        null
                                    },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_stats_tamed_add_label),
            hint = stringResource(Res.string.server_details_dino_per_level_stats_tamed_add_hint),
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(0) ?: 0.14f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[0] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_health_label),
            hint = stringResource(Res.string.server_details_dino_per_level_health_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(1) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[1] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_stamina_label),
            hint = stringResource(Res.string.server_details_dino_per_level_stamina_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(2) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[2] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_torpidity_label),
            hint = stringResource(Res.string.server_details_dino_per_level_torpidity_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(3) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[3] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_oxygen_label),
            hint = stringResource(Res.string.server_details_dino_per_level_oxygen_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(4) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[4] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_food_label),
            hint = stringResource(Res.string.server_details_dino_per_level_food_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(5) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[5] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_water_label),
            hint = stringResource(Res.string.server_details_dino_per_level_water_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(6) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[6] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_temperature_label),
            hint = stringResource(Res.string.server_details_dino_per_level_temperature_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(7) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[7] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_weight_label),
            hint = stringResource(Res.string.server_details_dino_per_level_weight_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(8) ?: 0.14f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[8] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_melee_damage_label),
            hint = stringResource(Res.string.server_details_dino_per_level_melee_damage_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(9) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[9] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_movement_speed_label),
            hint = stringResource(Res.string.server_details_dino_per_level_movement_speed_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(10) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[10] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_fortitude_label),
            hint = stringResource(Res.string.server_details_dino_per_level_fortitude_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
        FormFloatSliderField(
            value = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd?.get(11) ?: 1.0f,
            onValueChange = { newval ->
                component.updateServerGame {
                    it.copy(
                        shooterGameMode =
                            it.shooterGameMode.copy(
                                perLevelStatsMultiplierDinoTamedAdd =
                                    it.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd
                                        ?.toMutableMap()
                                        ?.apply {
                                            this[11] =
                                                newval
                                        },
                            ),
                    )
                }
            },
            label = stringResource(Res.string.server_details_dino_per_level_crafting_speed_label),
            hint = stringResource(Res.string.server_details_dino_per_level_crafting_speed_hint),
            valueRange = 0.01f..25.0f,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = game.shooterGameMode.perLevelStatsMultiplierDinoTamedAdd != null,
        )
    }
}
