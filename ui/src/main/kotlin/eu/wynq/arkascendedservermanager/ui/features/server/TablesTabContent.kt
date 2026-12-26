@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import eu.wynq.arkascendedservermanager.ui.components.optionScrollState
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
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.component.scrollbarContentSafePadding

@Composable
fun TablesTabContent(component: ServerComponent) {
    val model = component.model.subscribeAsState().value

    VerticallyScrollableContainer(scrollState = optionScrollState()) {
        Column(
            modifier = Modifier.padding(end = scrollbarContentSafePadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            model.server?.run {
                GroupHeader(stringResource(Res.string.server_details_tables_tab))
                Text(stringResource(Res.string.server_details_tables_intro))
                InfoText(stringResource(Res.string.server_details_tables_catalog_info, ArkCatalogs.generatedAt))
                InfoText(stringResource(Res.string.server_details_tables_invalid_row))

                GroupHeader(stringResource(Res.string.server_details_tables_verified_header))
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
                EngramOverrideTable(
                    rows = game.shooterGameMode.overrideNamedEngramEntries,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(overrideNamedEngramEntries = rows))
                        }
                    },
                )
                StringListTable(
                    title = stringResource(Res.string.server_details_tables_prevent_breeding_label),
                    hint = stringResource(Res.string.server_details_tables_prevent_breeding_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.preventBreedingForClassNames,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(preventBreedingForClassNames = rows))
                        }
                    },
                )
                TeleportTable(
                    rows = game.shooterGameMode.cheatTeleportLocations,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(cheatTeleportLocations = rows))
                        }
                    },
                )
                IntValueTable(
                    title = stringResource(Res.string.server_details_tables_exclude_items_label),
                    hint = stringResource(Res.string.server_details_tables_exclude_items_hint),
                    rows = game.shooterGameMode.excludeItemIndices,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(excludeItemIndices = rows))
                        }
                    },
                )

                GroupHeader(stringResource(Res.string.server_details_tables_experimental_header))

                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_wild_damage_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.dinoClassDamageMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(dinoClassDamageMultipliers = rows))
                        }
                    },
                )
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_wild_resistance_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.dinoClassResistanceMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(dinoClassResistanceMultipliers = rows))
                        }
                    },
                )
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_damage_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassDamageMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(tamedDinoClassDamageMultipliers = rows))
                        }
                    },
                )
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_resistance_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassResistanceMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(
                                shooterGameMode = it.shooterGameMode.copy(tamedDinoClassResistanceMultipliers = rows),
                            )
                        }
                    },
                )
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_speed_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassSpeedMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(tamedDinoClassSpeedMultipliers = rows))
                        }
                    },
                )
                ClassMultiplierTable(
                    title = stringResource(Res.string.server_details_tables_tamed_stamina_label),
                    hint = stringResource(Res.string.server_details_tables_class_multiplier_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.tamedDinoClassStaminaMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(tamedDinoClassStaminaMultipliers = rows))
                        }
                    },
                )
                DinoSpawnWeightTable(
                    rows = game.shooterGameMode.dinoSpawnWeightMultipliers,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(dinoSpawnWeightMultipliers = rows))
                        }
                    },
                )
                NpcReplacementTable(
                    rows = game.shooterGameMode.npcReplacements,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(npcReplacements = rows))
                        }
                    },
                )
                StringListTable(
                    title = stringResource(Res.string.server_details_tables_prevent_tame_label),
                    hint = stringResource(Res.string.server_details_tables_prevent_tame_hint),
                    entries = ArkCatalogs.creatures,
                    rows = game.shooterGameMode.preventDinoTameClassNames,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(preventDinoTameClassNames = rows))
                        }
                    },
                )
                StackOverrideTable(
                    rows = game.shooterGameMode.configOverrideItemMaxQuantity,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(configOverrideItemMaxQuantity = rows))
                        }
                    },
                )
                EngramAutoUnlockTable(
                    rows = game.shooterGameMode.engramEntryAutoUnlocks,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(engramEntryAutoUnlocks = rows))
                        }
                    },
                )
                EngramIndexOverrideTable(
                    rows = game.shooterGameMode.overrideEngramEntries,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(overrideEngramEntries = rows))
                        }
                    },
                )
                IntListTable(
                    rows = game.shooterGameMode.overridePlayerLevelEngramPoints,
                    onChange = { rows ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(overridePlayerLevelEngramPoints = rows))
                        }
                    },
                )
                ItemStatClampsTable(
                    clamps = game.shooterGameMode.itemStatClamps,
                    onChange = { clamps ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(itemStatClamps = clamps))
                        }
                    },
                )
                MutagenBoostTable(
                    title = stringResource(Res.string.server_details_tables_mutagen_label),
                    hint = stringResource(Res.string.server_details_tables_mutagen_hint),
                    values = game.shooterGameMode.mutagenLevelBoost,
                    onChange = { values ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(mutagenLevelBoost = values))
                        }
                    },
                )
                MutagenBoostTable(
                    title = stringResource(Res.string.server_details_tables_mutagen_bred_label),
                    hint = stringResource(Res.string.server_details_tables_mutagen_bred_hint),
                    values = game.shooterGameMode.mutagenLevelBoostBred,
                    onChange = { values ->
                        component.updateServerGame {
                            it.copy(shooterGameMode = it.shooterGameMode.copy(mutagenLevelBoostBred = values))
                        }
                    },
                )
            }
        }
    }
}
