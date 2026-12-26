@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_catalog_info
import arkascendedservermanager.ui.generated.resources.server_details_tables_class_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_exclude_items_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_exclude_items_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_experimental_header
import arkascendedservermanager.ui.generated.resources.server_details_tables_harvest_resource_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_harvest_resource_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_intro
import arkascendedservermanager.ui.generated.resources.server_details_tables_invalid_row
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_bred_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_bred_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_breeding_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_breeding_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_tame_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_tame_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tab
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_resistance_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_stamina_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_verified_header
import arkascendedservermanager.ui.generated.resources.server_details_tables_wild_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_wild_resistance_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import eu.wynq.arkascendedservermanager.core.catalog.ArkCatalogs
import eu.wynq.arkascendedservermanager.ui.components.LazyOptionList
import eu.wynq.arkascendedservermanager.ui.features.server.tables.ClassMultiplierTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.DinoSpawnWeightTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.EngramAutoUnlockTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.EngramIndexOverrideTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.EngramOverrideTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.IntListTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.IntValueTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.ItemStatClampsTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.MutagenBoostTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.NpcReplacementTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.StackOverrideTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.StringListTable
import eu.wynq.arkascendedservermanager.ui.features.server.tables.TeleportTable
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.GroupHeader
import org.jetbrains.jewel.ui.component.InfoText
import org.jetbrains.jewel.ui.component.Text

@Composable
fun TablesTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value

    model.server?.run {
        LazyOptionList {
            item(key = "tables_0") {
                GroupHeader(stringResource(Res.string.server_details_tables_tab))
            }
            item(key = "tables_1") {
                Text(stringResource(Res.string.server_details_tables_intro))
            }
            item(key = "tables_2") {
                InfoText(stringResource(Res.string.server_details_tables_catalog_info, ArkCatalogs.generatedAt))
            }
            item(key = "tables_3") {
                InfoText(stringResource(Res.string.server_details_tables_invalid_row))
            }
            item(key = "tables_4") {
                GroupHeader(stringResource(Res.string.server_details_tables_verified_header))
            }
            item(key = "tables_5") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_harvest_resource_label),
                    hint = stringResource(Res.string.server_details_tables_harvest_resource_hint),
                    entries = ArkCatalogs.resources,
                    rows = game.shooterGameMode.harvestResourceItemAmountClassMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        harvestResourceItemAmountClassMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_6") {
                EngramOverrideTable(
                    rows = game.shooterGameMode.overrideNamedEngramEntries,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        overrideNamedEngramEntries = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_7") {
                StringListTable(
                    title = stringResource(Res.string.server_details_tables_prevent_breeding_label),
                    hint = stringResource(Res.string.server_details_tables_prevent_breeding_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.preventBreedingForClassNames,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        preventBreedingForClassNames = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_8") {
                TeleportTable(
                    rows = game.shooterGameMode.cheatTeleportLocations,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode = it.shooterGameMode.copy(cheatTeleportLocations = rows),
                            )
                        }
                    },
                )
            }
            item(key = "tables_9") {
                IntValueTable(
                    title = stringResource(Res.string.server_details_tables_exclude_items_label),
                    hint = stringResource(Res.string.server_details_tables_exclude_items_hint),
                    rows = game.shooterGameMode.excludeItemIndices,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode = it.shooterGameMode.copy(excludeItemIndices = rows),
                            )
                        }
                    },
                )
            }
            item(key = "tables_10") {
                GroupHeader(stringResource(Res.string.server_details_tables_experimental_header))
            }
            item(key = "tables_11") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_wild_damage_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.dinoClassDamageMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        dinoClassDamageMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_12") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_wild_resistance_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.dinoClassResistanceMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        dinoClassResistanceMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_13") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_damage_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassDamageMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        tamedDinoClassDamageMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_14") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_resistance_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassResistanceMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        tamedDinoClassResistanceMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_15") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_speed_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassSpeedMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        tamedDinoClassSpeedMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_16") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_stamina_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassStaminaMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        tamedDinoClassStaminaMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_17") {
                DinoSpawnWeightTable(
                    rows = game.shooterGameMode.dinoSpawnWeightMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        dinoSpawnWeightMultipliers = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_18") {
                NpcReplacementTable(
                    rows = game.shooterGameMode.npcReplacements,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(npcReplacements = rows))
                        }
                    },
                )
            }
            item(key = "tables_19") {
                StringListTable(
                    title = stringResource(Res.string.server_details_tables_prevent_tame_label),
                    hint = stringResource(Res.string.server_details_tables_prevent_tame_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.preventDinoTameClassNames,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        preventDinoTameClassNames = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_20") {
                StackOverrideTable(
                    rows = game.shooterGameMode.configOverrideItemMaxQuantity,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        configOverrideItemMaxQuantity = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_21") {
                EngramAutoUnlockTable(
                    rows = game.shooterGameMode.engramEntryAutoUnlocks,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode = it.shooterGameMode.copy(engramEntryAutoUnlocks = rows),
                            )
                        }
                    },
                )
            }
            item(key = "tables_22") {
                EngramIndexOverrideTable(
                    rows = game.shooterGameMode.overrideEngramEntries,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode = it.shooterGameMode.copy(overrideEngramEntries = rows),
                            )
                        }
                    },
                )
            }
            item(key = "tables_23") {
                IntListTable(
                    rows = game.shooterGameMode.overridePlayerLevelEngramPoints,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        overridePlayerLevelEngramPoints = rows,
                                    ),
                            )
                        }
                    },
                )
            }
            item(key = "tables_24") {
                ItemStatClampsTable(
                    clamps = game.shooterGameMode.itemStatClamps,
                    onChange = { clamps ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(itemStatClamps = clamps))
                        }
                    },
                )
            }
            item(key = "tables_25") {
                MutagenBoostTable(
                    title = stringResource(Res.string.server_details_tables_mutagen_label),
                    hint = stringResource(Res.string.server_details_tables_mutagen_hint),
                    values = game.shooterGameMode.mutagenLevelBoost,
                    onChange = { values ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode = it.shooterGameMode.copy(mutagenLevelBoost = values),
                            )
                        }
                    },
                )
            }
            item(key = "tables_26") {
                MutagenBoostTable(
                    title = stringResource(Res.string.server_details_tables_mutagen_bred_label),
                    hint = stringResource(Res.string.server_details_tables_mutagen_bred_hint),
                    values = game.shooterGameMode.mutagenLevelBoostBred,
                    onChange = { values ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode =
                                    it.shooterGameMode.copy(
                                        mutagenLevelBoostBred = values,
                                    ),
                            )
                        }
                    },
                )
            }
        }
    }
}
