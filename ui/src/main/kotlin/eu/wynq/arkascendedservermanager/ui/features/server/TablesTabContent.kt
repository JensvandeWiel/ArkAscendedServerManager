@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_tables_class_multiplier_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_dino_spawns_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_auto_unlocks_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_index_overrides_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_engram_overrides_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_exclude_items_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_exclude_items_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_experimental_header
import arkascendedservermanager.ui.generated.resources.server_details_tables_filter
import arkascendedservermanager.ui.generated.resources.server_details_tables_harvest_resource_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_harvest_resource_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_item_stat_clamps_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_level_engram_points_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_bred_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_bred_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_mutagen_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_npc_replacements_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_breeding_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_breeding_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_tame_hint
import arkascendedservermanager.ui.generated.resources.server_details_tables_prevent_tame_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_stack_overrides_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_resistance_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_speed_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_tamed_stamina_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_teleports_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_wild_damage_label
import arkascendedservermanager.ui.generated.resources.server_details_tables_wild_resistance_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Orientation
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.TabList
import com.rotaros.rui.components.TabsVariant
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.ScrollbarVisibility
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.ui.components.LocalOptionSearchNavigation
import eu.wynq.arkascendedservermanager.ui.components.optionScrollState
import eu.wynq.arkascendedservermanager.ui.components.searchKey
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
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Place of each searchable label key in [tables]. */
internal val tablesSearchItems: Map<String, Int> =
    mapOf(
        "server_details_tables_harvest_resource_label" to 0,
        "server_details_tables_engram_overrides_label" to 1,
        "server_details_tables_prevent_breeding_label" to 2,
        "server_details_tables_teleports_label" to 3,
        "server_details_tables_exclude_items_label" to 4,
        "server_details_tables_wild_damage_label" to 5,
        "server_details_tables_wild_resistance_label" to 6,
        "server_details_tables_tamed_damage_label" to 7,
        "server_details_tables_tamed_resistance_label" to 8,
        "server_details_tables_tamed_speed_label" to 9,
        "server_details_tables_tamed_stamina_label" to 10,
        "server_details_tables_dino_spawns_label" to 11,
        "server_details_tables_npc_replacements_label" to 12,
        "server_details_tables_prevent_tame_label" to 13,
        "server_details_tables_stack_overrides_label" to 14,
        "server_details_tables_engram_auto_unlocks_label" to 15,
        "server_details_tables_engram_index_overrides_label" to 16,
        "server_details_tables_level_engram_points_label" to 17,
        "server_details_tables_item_stat_clamps_label" to 18,
        "server_details_tables_enable_item_stat_clamps_label" to 18,
        "server_details_tables_mutagen_label" to 19,
        "server_details_tables_enable_mutagen_label" to 19,
        "server_details_tables_mutagen_bred_label" to 20,
        "server_details_player_per_level_health_label" to 19,
        "server_details_player_per_level_stamina_label" to 19,
        "server_details_player_per_level_torpidity_label" to 19,
        "server_details_player_per_level_oxygen_label" to 19,
        "server_details_player_per_level_food_label" to 19,
        "server_details_player_per_level_water_label" to 19,
        "server_details_player_per_level_temperature_label" to 19,
        "server_details_player_per_level_weight_label" to 19,
        "server_details_player_per_level_melee_damage_label" to 19,
        "server_details_player_per_level_movement_speed_label" to 19,
        "server_details_player_per_level_fortitude_label" to 19,
        "server_details_player_per_level_crafting_speed_label" to 19,
    )

private class TableSpec(
    val title: StringResource,
    val experimental: Boolean,
    val count: (ShooterGameMode) -> Int,
    val content: @Composable (ServerComponent, Game, CatalogApi) -> Unit,
)

private val tables =
    listOf(
        TableSpec(
            Res.string.server_details_tables_harvest_resource_label,
            experimental = false,
            count = { it.harvestResourceItemAmountClassMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_engram_overrides_label,
            experimental = false,
            count = { it.overrideNamedEngramEntries.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_prevent_breeding_label,
            experimental = false,
            count = { it.preventBreedingForClassNames.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_teleports_label,
            experimental = false,
            count = { it.cheatTeleportLocations.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_exclude_items_label,
            experimental = false,
            count = { it.excludeItemIndices.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_wild_damage_label,
            experimental = true,
            count = { it.dinoClassDamageMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_wild_resistance_label,
            experimental = true,
            count = { it.dinoClassResistanceMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_tamed_damage_label,
            experimental = true,
            count = { it.tamedDinoClassDamageMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_tamed_resistance_label,
            experimental = true,
            count = { it.tamedDinoClassResistanceMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_tamed_speed_label,
            experimental = true,
            count = { it.tamedDinoClassSpeedMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_tamed_stamina_label,
            experimental = true,
            count = { it.tamedDinoClassStaminaMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_dino_spawns_label,
            experimental = true,
            count = { it.dinoSpawnWeightMultipliers.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_npc_replacements_label,
            experimental = true,
            count = { it.npcReplacements.size },
        ) { component, game, catalog ->
            NpcReplacementTable(
                rows = game.shooterGameMode.npcReplacements,
                onChange = { rows ->
                    component.updateServerGame {
                        it.copy(shooterGameMode = it.shooterGameMode.copy(npcReplacements = rows))
                    }
                },
            )
        },
        TableSpec(
            Res.string.server_details_tables_prevent_tame_label,
            experimental = true,
            count = { it.preventDinoTameClassNames.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_stack_overrides_label,
            experimental = true,
            count = { it.configOverrideItemMaxQuantity.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_engram_auto_unlocks_label,
            experimental = true,
            count = { it.engramEntryAutoUnlocks.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_engram_index_overrides_label,
            experimental = true,
            count = { it.overrideEngramEntries.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_level_engram_points_label,
            experimental = true,
            count = { it.overridePlayerLevelEngramPoints.size },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_item_stat_clamps_label,
            experimental = true,
            count = { it.itemStatClamps?.size ?: 0 },
        ) { component, game, catalog ->
            ItemStatClampsTable(
                clamps = game.shooterGameMode.itemStatClamps,
                onChange = { clamps ->
                    component.updateServerGame {
                        it.copy(shooterGameMode = it.shooterGameMode.copy(itemStatClamps = clamps))
                    }
                },
            )
        },
        TableSpec(
            Res.string.server_details_tables_mutagen_label,
            experimental = true,
            count = { it.mutagenLevelBoost?.size ?: 0 },
        ) { component, game, catalog ->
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
        },
        TableSpec(
            Res.string.server_details_tables_mutagen_bred_label,
            experimental = true,
            count = { it.mutagenLevelBoostBred?.size ?: 0 },
        ) { component, game, catalog ->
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
        },
    )

private const val NAV_WIDTH = 19f

@Composable
fun TablesTabContent(component: ServerComponent) {
    val server =
        component.model
            .subscribeAsState()
            .value.server ?: return
    val catalog = koinInject<CatalogApi>()
    var selected by rememberSaveable { mutableStateOf(0) }
    val searchIndex =
        remember { customTabSearchIndex(ServerDetailsTab.TABLES) { tablesSearchItems[it.key] } }
    val navigation = LocalOptionSearchNavigation.current
    LaunchedEffect(navigation?.targetToken) {
        navigation?.targetLabel?.let { label -> searchIndex[searchKey(label)]?.let { selected = it } }
    }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        TableNav(server.game.shooterGameMode, selected) { selected = it }
        ScrollArea(Modifier.weight(1f).fillMaxHeight(), vertical = optionScrollState()) {
            Column(
                Modifier.padding(end = Spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                tables[selected].content(component, server.game, catalog)
            }
        }
    }
}

@Composable
private fun TableNav(
    mode: ShooterGameMode,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    val filterLabel = stringResource(Res.string.server_details_tables_filter)
    val options =
        tables.map { table ->
            val title = stringResource(table.title)
            val count = table.count(mode)
            title to if (count > 0) "$title · $count" else title
        }

    Column(
        Modifier.width(rem(NAV_WIDTH)).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Input(
            filter,
            { filter = it },
            filterLabel,
            Modifier.fillMaxWidth(),
            hideLabel = true,
            placeholder = filterLabel,
            size = ControlSize.Sm,
        )
        ScrollArea(Modifier.weight(1f), scrollbar = ScrollbarVisibility.Always) {
            Column(
                Modifier.padding(end = Spacing.medium),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                listOf(false, true).forEach { experimental ->
                    val shown =
                        tables.indices.filter {
                            tables[it].experimental == experimental &&
                                options[it].first.contains(filter, ignoreCase = true)
                        }
                    if (shown.isEmpty()) return@forEach
                    if (experimental) {
                        Text(
                            stringResource(Res.string.server_details_tables_experimental_header).uppercase(),
                            Modifier.padding(start = Spacing.small, top = Spacing.small),
                            variant = TextVariant.Muted,
                        )
                    }
                    TabList(
                        shown.map { Option(it, options[it].second) },
                        selected,
                        onSelect,
                        Modifier.fillMaxWidth(),
                        orientation = Orientation.Vertical,
                        variant = TabsVariant.Ghost,
                    )
                }
            }
        }
    }
}
