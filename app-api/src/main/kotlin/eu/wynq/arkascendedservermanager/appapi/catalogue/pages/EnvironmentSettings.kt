package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.gameSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.serverSetting
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode

internal val environmentSettings =
    CategorySettings(
        SettingCategory.ENVIRONMENT,
        listOf(
            SettingSection(
                id = "environment_sec_0",
                header = "Environment Multipliers",
                fields =
                    listOf(
                        Field.FloatSlider(
                            serverSetting(ServerSettings::tamingSpeedMultiplier) { copy(tamingSpeedMultiplier = it) },
                            label = "Taming Speed",
                            hint =
                                "Specifies the scaling factor for creature taming " +
                                    "speed. Higher values make taming faster.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::harvestAmountMultiplier,
                            ) { copy(harvestAmountMultiplier = it) },
                            label = "Harvest Amount",
                            hint =
                                "Specifies the scaling factor for yields from all " +
                                    "harvesting activities (chopping down trees, picking " +
                                    "berries, carving carcasses, mining rocks, etc.). " +
                                    "Higher values increase the amount of materials " +
                                    "harvested with each strike.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::harvestHealthMultiplier,
                            ) { copy(harvestHealthMultiplier = it) },
                            label = "Harvest Health",
                            hint =
                                """Specifies the scaling factor for the "health" of """ +
                                    "items that can be harvested (trees, rocks, " +
                                    "carcasses, etc.). Higher values increase the amount " +
                                    """of damage (i.e., "number of strikes") such objects """ +
                                    "can withstand before being destroyed, which results " +
                                    "in higher overall harvest yields.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::resourcesRespawnPeriodMultiplier,
                            ) { copy(resourcesRespawnPeriodMultiplier = it) },
                            label = "Resource Respawn Period",
                            hint =
                                "Specifies the scaling factor for the re-spawn rate " +
                                    "for resource nodes (trees, rocks, bushes, etc.). " +
                                    "Lower values cause nodes to re-spawn more frequently.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::resourceNoReplenishRadiusPlayers,
                            ) { copy(resourceNoReplenishRadiusPlayers = it) },
                            label = "Suppress Replenishment Radius (Players)",
                            hint =
                                "Controls how resources regrow closer or farther away " +
                                    "from players. Values higher than 1.0 increase the " +
                                    "distance around players where resources are not " +
                                    "allowed to grow back. Values between 0 and 1.0 will " +
                                    "reduce it.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::resourceNoReplenishRadiusStructures,
                            ) { copy(resourceNoReplenishRadiusStructures = it) },
                            label = "Suppress Replenishment Radius (Structures)",
                            hint =
                                "Controls how resources regrow closer or farther away " +
                                    "from structures. Values higher than 1.0 increase the " +
                                    "distance around structures where resources are not " +
                                    "allowed to grow back. Values between 0 and 1.0 will " +
                                    "reduce it.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::baseTemperatureMultiplier,
                            ) { copy(baseTemperatureMultiplier = it) },
                            label = "Base Temperature",
                            hint =
                                "Specifies the map base temperature scaling factor: " +
                                    "lower value makes the environment colder, higher " +
                                    "value makes the environment hotter.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::dayCycleSpeedScale) { copy(dayCycleSpeedScale = it) },
                            label = "Day Cycle Speed",
                            hint =
                                "Specifies the scaling factor for the passage of time " +
                                    "in the ARK, controlling how often day changes to " +
                                    "night and night changes to day. The default value 1 " +
                                    "provides the same cycle speed as the single player " +
                                    "experience (and the official public servers). Values " +
                                    "lower than 1 slow down the cycle; higher values " +
                                    "accelerate it. Base time when value is 1 appears to " +
                                    "be 1-minute real time equals approx. 28-minutes game " +
                                    "time. Thus, for an approximate 24-hour day/night " +
                                    "cycle in game, use .035 for the value.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::dayTimeSpeedScale) { copy(dayTimeSpeedScale = it) },
                            label = "Day Time Speed",
                            hint =
                                "Specifies the scaling factor for the passage of time " +
                                    "in the ARK during the day. This value determines the " +
                                    "length of each day, relative to the length of each " +
                                    "night (as specified by NightTimeSpeedScale). " +
                                    "Lowering this value increases the length of each day.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::nightTimeSpeedScale) { copy(nightTimeSpeedScale = it) },
                            label = "Night Time Speed",
                            hint =
                                "Specifies the scaling factor for the passage of time " +
                                    "in the ARK during the night. This value determines " +
                                    "the length of each night, relative to the length of " +
                                    "each day (as specified by DayTimeSpeedScale). " +
                                    "Lowering this value increases the length of each " +
                                    "night.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::globalSpoilingTimeMultiplier,
                            ) { copy(globalSpoilingTimeMultiplier = it) },
                            label = "Global Spoiling Time",
                            hint =
                                "Scales the spoiling time of perishables globally. " +
                                    "Higher values prolong the time.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::globalItemDecompositionTimeMultiplier) {
                                copy(globalItemDecompositionTimeMultiplier = it)
                            },
                            label = "Global Item Decomposition Time",
                            hint =
                                "Scales the decomposition time of dropped items, loot " +
                                    "bags etc. globally. Higher values prolong the time.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::globalCorpseDecompositionTimeMultiplier) {
                                copy(globalCorpseDecompositionTimeMultiplier = it)
                            },
                            label = "Global Corpse Decomposition Time",
                            hint =
                                "Scales the decomposition time of corpses, (player " +
                                    "and creature), globally. Higher values prolong the " +
                                    "time.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::cropDecaySpeedMultiplier,
                            ) { copy(cropDecaySpeedMultiplier = it) },
                            label = "Crop Decay Speed",
                            hint =
                                "Scales the speed of crop decay in plots. A higher " +
                                    "value decrease (by percentage) speed of crop decay " +
                                    "in plots.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::cropGrowthSpeedMultiplier,
                            ) { copy(cropGrowthSpeedMultiplier = it) },
                            label = "Crop Growth Speed",
                            hint =
                                "Scales the speed of crop growth in plots. A higher " +
                                    "value increases (by percentage) speed of crop growth.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::layEggIntervalMultiplier,
                            ) { copy(layEggIntervalMultiplier = it) },
                            label = "Lay Egg Interval",
                            hint =
                                "Scales the time between eggs are spawning / being " +
                                    "laid. Higher number increases it (by percentage).",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::poopIntervalMultiplier) { copy(poopIntervalMultiplier = it) },
                            label = "Poop Interval",
                            hint =
                                "Scales how frequently survivors can poop. Higher " +
                                    "value decreases it (by percentage).",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::hairGrowthSpeedMultiplier,
                            ) { copy(hairGrowthSpeedMultiplier = it) },
                            label = "Hair Growth Speed",
                            hint = "Scales the hair growth. Higher values increase speed of growth.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "environment_sec_1",
                header = "Earned XP Multipliers",
                fields =
                    listOf(
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::genericXPMultiplier) { copy(genericXPMultiplier = it) },
                            label = "Generic XP Multiplier",
                            hint =
                                "Scales the amount of XP earned for generic XP " +
                                    "(automatic over time).",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::craftXPMultiplier) { copy(craftXPMultiplier = it) },
                            label = "Craft XP Multiplier",
                            hint =
                                "Overrides items crafting resource requirements. See " +
                                    "Item related section for more details.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::harvestXPMultiplier) { copy(harvestXPMultiplier = it) },
                            label = "Harvest XP Multiplier",
                            hint = "Scales the amount of XP earned for harvesting.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::killXPMultiplier) { copy(killXPMultiplier = it) },
                            label = "Kill XP Multiplier",
                            hint = "Scale the amount of XP earned for a kill.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::specialXPMultiplier) { copy(specialXPMultiplier = it) },
                            label = "Special XP Multiplier",
                            hint = "Scale the amount of XP earned for SpecialEvent.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "environment_sec_2",
                header = "Environment Options",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::clampResourceHarvestDamage,
                            ) { copy(clampResourceHarvestDamage = it) },
                            label = "Clamp Resource Harvest Damage",
                            hint =
                                "If enabled, limit the damage caused by a tame to a " +
                                    "resource on harvesting based on resource remaining " +
                                    "health. Note: enabling this setting may result in " +
                                    "sensible resource harvesting reduction using high " +
                                    "damage tools or creatures.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::disableWeatherFog) { copy(disableWeatherFog = it) },
                            label = "Disable Weather Fog",
                            hint = "If enabled, disables fog.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::clampItemSpoilingTimes) { copy(clampItemSpoilingTimes = it) },
                            label = "Clamp Item Spoiling Times",
                            hint =
                                "If enabled, clamps all spoiling times to the items' " +
                                    "maximum spoiling times. Useful if any " +
                                    "infinite-spoiling exploits were used on the server " +
                                    "and you wish to clean them up. Could potentially " +
                                    "cause issues with mods that alter spoiling time, " +
                                    "hence it is an option.",
                        ),
                    ),
            ),
            SettingSection(
                id = "environment_sec_3",
                header = "Difficulty",
                fields =
                    listOf(
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::overrideOfficialDifficulty,
                            ) { copy(overrideOfficialDifficulty = it) },
                            label = "Override official difficulty",
                            hint =
                                "Sets the exact difficulty multiplier. 0 uses " +
                                    "DifficultyOffset instead.",
                            min = 0.0f,
                            max = 20.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "environment_sec_4",
                header = "Loot and consumables",
                fields =
                    listOf(
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::fishingLootQualityMultiplier,
                            ) { copy(fishingLootQualityMultiplier = it) },
                            label = "Fishing loot quality multiplier",
                            hint =
                                "Scales the quality of fishing loot. Default is 1.0; " +
                                    "1-5 is typical.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::supplyCrateLootQualityMultiplier,
                            ) { copy(supplyCrateLootQualityMultiplier = it) },
                            label = "Supply crate loot quality multiplier",
                            hint =
                                "Scales the quality of supply crate loot. Default is " +
                                    "1.0; 1-5 is typical.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::fuelConsumptionIntervalMultiplier,
                            ) { copy(fuelConsumptionIntervalMultiplier = it) },
                            label = "Fuel consumption interval multiplier",
                            hint = "Scales the interval at which fuel is consumed.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::globalPoweredBatteryDurabilityDecreasePerSecond) {
                                copy(globalPoweredBatteryDurabilityDecreasePerSecond = it)
                            },
                            label = "Battery durability loss per second",
                            hint =
                                "Durability lost per second by powered batteries. " +
                                    "Default is 3.0.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
        ),
    )
