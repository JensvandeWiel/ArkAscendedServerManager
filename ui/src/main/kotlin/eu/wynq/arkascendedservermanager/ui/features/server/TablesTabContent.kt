@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.ui.components.LazyOptionList
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.features.server.search.customTabSearchIndex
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
import org.koin.compose.koinInject

/** Item position of each searchable label key in the list below. */
internal val tablesSearchItems: Map<String, Int> =
    mapOf(
        "server_details_tables_harvest_resource_label" to 5,
        "server_details_tables_engram_overrides_label" to 6,
        "server_details_tables_prevent_breeding_label" to 7,
        "server_details_tables_teleports_label" to 8,
        "server_details_tables_exclude_items_label" to 9,
        "server_details_tables_wild_damage_label" to 11,
        "server_details_tables_wild_resistance_label" to 12,
        "server_details_tables_tamed_damage_label" to 13,
        "server_details_tables_tamed_resistance_label" to 14,
        "server_details_tables_tamed_speed_label" to 15,
        "server_details_tables_tamed_stamina_label" to 16,
        "server_details_tables_dino_spawns_label" to 17,
        "server_details_tables_npc_replacements_label" to 18,
        "server_details_tables_prevent_tame_label" to 19,
        "server_details_tables_stack_overrides_label" to 20,
        "server_details_tables_engram_auto_unlocks_label" to 21,
        "server_details_tables_engram_index_overrides_label" to 22,
        "server_details_tables_level_engram_points_label" to 23,
        "server_details_tables_item_stat_clamps_label" to 24,
        "server_details_tables_enable_item_stat_clamps_label" to 24,
        "server_details_tables_mutagen_label" to 25,
        "server_details_tables_enable_mutagen_label" to 25,
        "server_details_tables_mutagen_bred_label" to 26,
        "server_details_player_per_level_health_label" to 25,
        "server_details_player_per_level_stamina_label" to 25,
        "server_details_player_per_level_torpidity_label" to 25,
        "server_details_player_per_level_oxygen_label" to 25,
        "server_details_player_per_level_food_label" to 25,
        "server_details_player_per_level_water_label" to 25,
        "server_details_player_per_level_temperature_label" to 25,
        "server_details_player_per_level_weight_label" to 25,
        "server_details_player_per_level_melee_damage_label" to 25,
        "server_details_player_per_level_movement_speed_label" to 25,
        "server_details_player_per_level_fortitude_label" to 25,
        "server_details_player_per_level_crafting_speed_label" to 25,
    )

@Composable
fun TablesTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value
    val catalog = koinInject<CatalogApi>()

    val searchIndex =
        remember { customTabSearchIndex(ServerDetailsTab.TABLES) { tablesSearchItems[it.key] } }

    model.server?.run {
        LazyOptionList(searchIndex = searchIndex) {
            item(key = "tables_0") {
                SectionHeader(stringResource(Res.string.server_details_tables_tab))
            }
            item(key = "tables_1") {
                Text(stringResource(Res.string.server_details_tables_intro))
            }
            item(key = "tables_2") {
                Text(
                    stringResource(Res.string.server_details_tables_catalog_info, catalog.generatedAt),
                    variant = TextVariant.Muted,
                )
            }
            item(key = "tables_3") {
                Text(stringResource(Res.string.server_details_tables_invalid_row), variant = TextVariant.Muted)
            }
            item(key = "tables_4") {
                SectionHeader(stringResource(Res.string.server_details_tables_verified_header))
            }
            item(key = "tables_5") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_harvest_resource_label),
                    hint = stringResource(Res.string.server_details_tables_harvest_resource_hint),
                    entries = catalog.resources,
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
                    entries = catalog.creatures,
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
                SectionHeader(stringResource(Res.string.server_details_tables_experimental_header))
            }
            item(key = "tables_11") {
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_wild_damage_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = catalog.creatures,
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
                    entries = catalog.creatures,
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
                    entries = catalog.creatures,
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
                    entries = catalog.creatures,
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
                    entries = catalog.creatures,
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
                    entries = catalog.creatures,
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
                    entries = catalog.creatures,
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
