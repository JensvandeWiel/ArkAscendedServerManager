package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.Stat
import eu.wynq.arkascendedservermanager.appapi.catalogue.gameSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.serverSetting
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode

internal val playerSettings =
    CategorySettings(
        SettingCategory.PLAYER,
        listOf(
            SettingSection(
                id = "player_sec_0",
                header = "Player Settings",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::allowFlyerCarryPvE) { copy(allowFlyerCarryPvE = it) },
                            label = "Enable Flyer-Carry",
                            hint =
                                "If enabled, allows flying creatures to pick up wild " +
                                    "creatures in PvE.",
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::xpMultiplier) { copy(xpMultiplier = it) },
                            label = "XP Multiplier",
                            hint =
                                "Specifies the scaling factor for the experience " +
                                    "received by players, tribes and tames for various " +
                                    "actions. Higher values increase XP amounts awarded " +
                                    "for various actions.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::playerDamageMultiplier) { copy(playerDamageMultiplier = it) },
                            label = "Player Damage Multiplier",
                            hint =
                                "Specifies the scaling factor for the damage players " +
                                    "deal with their attacks. The default value 1 " +
                                    "provides normal damage. Higher values increase " +
                                    "damage. Lower values decrease it.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::playerResistanceMultiplier,
                            ) { copy(playerResistanceMultiplier = it) },
                            label = "Player Resistance Multiplier",
                            hint =
                                "Specifies the scaling factor for the resistance to " +
                                    "damage players receive when attacked. The default " +
                                    "value 1 provides normal damage. Higher values " +
                                    "decrease resistance, increasing damage per attack. " +
                                    "Lower values increase it, reducing damage per attack.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::playerCharacterWaterDrainMultiplier,
                            ) { copy(playerCharacterWaterDrainMultiplier = it) },
                            label = "Player Water Drain Multiplier",
                            hint =
                                "Specifies the scaling factor for player characters' " +
                                    "water consumption. Higher values increase water " +
                                    "consumption (player characters get thirsty faster).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::playerCharacterFoodDrainMultiplier,
                            ) { copy(playerCharacterFoodDrainMultiplier = it) },
                            label = "Player Food Drain Multiplier",
                            hint =
                                "Specifies the scaling factor for player characters' " +
                                    "food consumption. Higher values increase food " +
                                    "consumption (player characters get hungry faster).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::playerCharacterStaminaDrainMultiplier) {
                                copy(playerCharacterStaminaDrainMultiplier = it)
                            },
                            label = "Player Stamina Drain Multiplier",
                            hint =
                                "Specifies the scaling factor for player characters' " +
                                    "stamina consumption. Higher values increase stamina " +
                                    "consumption (player characters get tired faster).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::playerCharacterHealthRecoveryMultiplier) {
                                copy(playerCharacterHealthRecoveryMultiplier = it)
                            },
                            label = "Player Health Recovery Multiplier",
                            hint =
                                "Specifies the scaling factor for player characters' " +
                                    "health recovery. Higher values increase the recovery " +
                                    "rate (player characters heal faster).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::playerHarvestingDamageMultiplier,
                            ) { copy(playerHarvestingDamageMultiplier = it) },
                            label = "Player Harvesting Damage Multiplier",
                            hint =
                                "Scales the damage done to a harvestable item/entity " +
                                    "by a Player. A higher value increases it (by " +
                                    "percentage): the higher number, the faster the " +
                                    "survivors collects.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::craftingSkillBonusMultiplier,
                            ) { copy(craftingSkillBonusMultiplier = it) },
                            label = "Crafting Skill Bonus Multiplier",
                            hint = "Scales the bonus received from upgrading the Crafting Skill.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::maxFallSpeedMultiplier) { copy(maxFallSpeedMultiplier = it) },
                            label = "Max Fall Speed Multiplier",
                            hint =
                                "Defines the falling speed multiplier at which " +
                                    "players starts taking fall damage. The higher this " +
                                    "setting is, the longer players can fall without " +
                                    "taking fall damage.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::oxygenSwimSpeedStatMultiplier,
                            ) { copy(oxygenSwimSpeedStatMultiplier = it) },
                            label = "Oxygen swim speed multiplier",
                            hint = "Scales how much the oxygen stat contributes to swim speed.",
                            min = 0.1f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::implantSuicideCd) { copy(implantSuicideCd = it) },
                            label = "Implant suicide cooldown (seconds)",
                            hint =
                                "Cooldown before a survivor can use the implant to " +
                                    "suicide. Default is 28800 (8 hours).",
                            min = 0.0f,
                            max = 86400.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "player_base_stats",
                fields =
                    listOf(
                        Field.Stats(
                            gameSetting(
                                ShooterGameMode::playerBaseStatMultipliers,
                            ) { copy(playerBaseStatMultipliers = it) },
                            label = "Player Base Stat Multipliers",
                            hint =
                                "If enabled, changes player base stats by multiplying " +
                                    "default values. This affects start stats for new " +
                                    "spawned characters.",
                            stats =
                                listOf(
                                    Stat(
                                        index = 0,
                                        label = "Health",
                                        hint =
                                            "Specifies base multiplier for Health. Higher values " +
                                                "increase base Health; lower values decrease base " +
                                                "Health.",
                                    ),
                                    Stat(
                                        index = 1,
                                        label = "Stamina",
                                        hint =
                                            "Specifies base multiplier for Stamina. Higher " +
                                                "values increase base Stamina; lower values decrease " +
                                                "base Stamina.",
                                    ),
                                    Stat(
                                        index = 2,
                                        label = "Torpidity",
                                        hint =
                                            "Specifies base multiplier for Torpidity. Higher " +
                                                "values increase base Torpidity; lower values " +
                                                "decrease base Torpidity.",
                                    ),
                                    Stat(
                                        index = 3,
                                        label = "Oxygen",
                                        hint =
                                            "Specifies base multiplier for Oxygen. Higher values " +
                                                "increase base Oxygen; lower values decrease base " +
                                                "Oxygen.",
                                    ),
                                    Stat(
                                        index = 4,
                                        label = "Food",
                                        hint =
                                            "Specifies base multiplier for Food. Higher values " +
                                                "increase base Food; lower values decrease base Food.",
                                    ),
                                    Stat(
                                        index = 5,
                                        label = "Water",
                                        hint =
                                            "Specifies base multiplier for Water. Higher values " +
                                                "increase base Water; lower values decrease base " +
                                                "Water.",
                                    ),
                                    Stat(
                                        index = 6,
                                        label = "Temperature",
                                        hint =
                                            "Specifies base multiplier for Temperature. Higher " +
                                                "values increase base Temperature; lower values " +
                                                "decrease base Temperature.",
                                    ),
                                    Stat(
                                        index = 7,
                                        label = "Weight",
                                        hint =
                                            "Specifies base multiplier for Weight. Higher values " +
                                                "increase base Weight; lower values decrease base " +
                                                "Weight.",
                                    ),
                                    Stat(
                                        index = 8,
                                        label = "Melee Damage",
                                        hint =
                                            "Specifies base multiplier for Melee Damage. Higher " +
                                                "values increase base Melee Damage; lower values " +
                                                "decrease base Melee Damage.",
                                    ),
                                    Stat(
                                        index = 9,
                                        label = "Movement Speed",
                                        hint =
                                            "Specifies base multiplier for Movement Speed. " +
                                                "Higher values increase base Movement Speed; lower " +
                                                "values decrease base Movement Speed.",
                                    ),
                                    Stat(
                                        index = 10,
                                        label = "Fortitude",
                                        hint =
                                            "Specifies base multiplier for Fortitude. Higher " +
                                                "values increase base Fortitude; lower values " +
                                                "decrease base Fortitude.",
                                    ),
                                    Stat(
                                        index = 11,
                                        label = "Crafting Speed",
                                        hint =
                                            "Specifies base multiplier for Crafting Speed. " +
                                                "Higher values increase base Crafting Speed; lower " +
                                                "values decrease base Crafting Speed.",
                                    ),
                                ),
                            turnedOnAs = ShooterGameMode.createPlayerBaseStatMultipliersDefault(),
                            min = 0.1f,
                            max = 25.0f,
                        ),
                    ),
            ),
            SettingSection(
                id = "player_per_level_stats",
                fields =
                    listOf(
                        Field.Stats(
                            gameSetting(
                                ShooterGameMode::perLevelStatsMultiplierPlayer,
                            ) { copy(perLevelStatsMultiplierPlayer = it) },
                            label = "Per-Level Stats Multipliers",
                            hint = "If enabled, changes amount of stats gained for each level.",
                            stats =
                                listOf(
                                    Stat(
                                        index = 0,
                                        label = "Health",
                                        hint =
                                            "Specifies multiplier for health gained per level. " +
                                                "Higher values increase Health faster; lower values " +
                                                "increase Health slower.",
                                    ),
                                    Stat(
                                        index = 1,
                                        label = "Stamina",
                                        hint =
                                            "Specifies multiplier for stamina gained per level. " +
                                                "Higher values increase Stamina faster; lower values " +
                                                "increase Stamina slower.",
                                    ),
                                    Stat(
                                        index = 2,
                                        label = "Torpidity",
                                        hint =
                                            "Specifies multiplier for torpidity gained per " +
                                                "level. Higher values increase Torpidity faster; " +
                                                "lower values increase Torpidity slower.",
                                    ),
                                    Stat(
                                        index = 3,
                                        label = "Oxygen",
                                        hint =
                                            "Specifies multiplier for oxygen gained per level. " +
                                                "Higher values increase Oxygen faster; lower values " +
                                                "increase Oxygen slower.",
                                    ),
                                    Stat(
                                        index = 4,
                                        label = "Food",
                                        hint =
                                            "Specifies multiplier for food gained per level. " +
                                                "Higher values increase Food faster; lower values " +
                                                "increase Food slower.",
                                    ),
                                    Stat(
                                        index = 5,
                                        label = "Water",
                                        hint =
                                            "Specifies multiplier for water gained per level. " +
                                                "Higher values increase Water faster; lower values " +
                                                "increase Water slower.",
                                    ),
                                    Stat(
                                        index = 6,
                                        label = "Temperature",
                                        hint =
                                            "Specifies multiplier for temperature gained per " +
                                                "level. Higher values increase Temperature faster; " +
                                                "lower values increase Temperature slower.",
                                    ),
                                    Stat(
                                        index = 7,
                                        label = "Weight",
                                        hint =
                                            "Specifies multiplier for weight gained per level. " +
                                                "Higher values increase Weight faster; lower values " +
                                                "increase Weight slower.",
                                    ),
                                    Stat(
                                        index = 8,
                                        label = "Melee Damage",
                                        hint =
                                            "Specifies multiplier for melee damage gained per " +
                                                "level. Higher values increase Melee Damage faster; " +
                                                "lower values increase Melee Damage slower.",
                                    ),
                                    Stat(
                                        index = 9,
                                        label = "Movement Speed",
                                        hint =
                                            "Specifies multiplier for movement speed gained per " +
                                                "level. Higher values increase Movement Speed " +
                                                "faster; lower values increase Movement Speed slower.",
                                    ),
                                    Stat(
                                        index = 10,
                                        label = "Fortitude",
                                        hint =
                                            "Specifies multiplier for fortitude gained per " +
                                                "level. Higher values increase Fortitude faster; " +
                                                "lower values increase Fortitude slower.",
                                    ),
                                    Stat(
                                        index = 11,
                                        label = "Crafting Speed",
                                        hint =
                                            "Specifies multiplier for crafting speed gained per " +
                                                "level. Higher values increase Crafting Speed " +
                                                "faster; lower values increase Crafting Speed slower.",
                                    ),
                                ),
                            turnedOnAs = ShooterGameMode.createPerLevelStatsMultiplierPlayerDefault(),
                            min = 0.1f,
                            max = 25.0f,
                        ),
                    ),
            ),
        ),
    )
