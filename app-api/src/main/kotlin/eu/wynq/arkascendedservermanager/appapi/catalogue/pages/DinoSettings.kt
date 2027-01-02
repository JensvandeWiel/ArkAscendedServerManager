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

internal val dinoSettings =
    CategorySettings(
        SettingCategory.DINO_SETTINGS,
        listOf(
            SettingSection(
                id = "dino_settings_sec_0",
                header = "Raid Settings",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::allowRaidDinoFeeding) { copy(allowRaidDinoFeeding = it) },
                            label = "Allow Raid Dino Feeding",
                            hint =
                                "If enabled, allows Titanosaurs to be permanently " +
                                    "tamed (namely allow them to be fed). Note: in The " +
                                    "Island only spawns a maximum of 3 Titanosaurs, so 3 " +
                                    "tamed ones should ultimately block any more ones " +
                                    "from spawning.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::raidDinoCharacterFoodDrainMultiplier,
                            ) { copy(raidDinoCharacterFoodDrainMultiplier = it) },
                            label = "Raid Food Drain Multiplier",
                            hint =
                                "Affects how quickly the food drains on such raid " +
                                    "dinos (e.g.: Titanosaurus).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_1",
                header = "Tame Limits",
                fields =
                    listOf(
                        Field.IntSlider(
                            serverSetting(ServerSettings::maxPersonalTamedDinos) { copy(maxPersonalTamedDinos = it) },
                            label = "Max Personal Tamed Dinos",
                            hint =
                                "Sets a per-tribe creature tame limit (500 on " +
                                    "official PvE servers, 300 in official PvP servers). " +
                                    "The default value of 0 disables such limit.",
                            min = 0,
                            max = 10000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            serverSetting(ServerSettings::maxTamedDinos) { copy(maxTamedDinos = it) },
                            label = "Max Tamed Dinos",
                            hint =
                                "Sets the maximum number of tame creatures on a " +
                                    "server, this is a global cap. Note: although at code " +
                                    "level it is defined as a floating-point number, it " +
                                    "is suggested to use an integer instead.",
                            min = 0,
                            max = 10000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            serverSetting(
                                ServerSettings::maxTamedDinosSoftTameLimit,
                            ) { copy(maxTamedDinosSoftTameLimit = it) },
                            label = "Soft tame limit",
                            hint = "Tames above this limit are marked for cryo. Default is 5000.",
                            min = 0,
                            max = 10000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            serverSetting(ServerSettings::maxTamedDinosSoftTameLimitCountdownForDeletionDuration) {
                                copy(maxTamedDinosSoftTameLimitCountdownForDeletionDuration = it)
                            },
                            label = "Soft limit deletion countdown (seconds)",
                            hint =
                                "Seconds before tames over the soft limit are " +
                                    "deleted. Default is 604800 (7 days).",
                            min = 0,
                            max = 604800,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::destroyTamesOverTheSoftTameLimit,
                            ) { copy(destroyTamesOverTheSoftTameLimit = it) },
                            label = "Destroy tames over soft limit",
                            hint =
                                "If enabled, tames over the soft limit are destroyed " +
                                    "when the countdown ends.",
                        ),
                        Field.IntSlider(
                            gameSetting(
                                ShooterGameMode::destroyTamesOverLevelClamp,
                            ) { copy(destroyTamesOverLevelClamp = it) },
                            label = "Destroy tames over level",
                            hint = "Destroys tames above this level. 0 disables the clamp.",
                            min = 0,
                            max = 5000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_2",
                header = "Tamed Dinos",
                fields =
                    listOf(
                        Field.FloatSlider(
                            serverSetting(ServerSettings::dinoCharacterHealthRecoveryMultiplier) {
                                copy(dinoCharacterHealthRecoveryMultiplier = it)
                            },
                            label = "Dino Health Recovery Multiplier",
                            hint =
                                """Specifies the scaling factor for creatures\' health """ +
                                    "recovery. Higher values increase the recovery rate " +
                                    "(creatures heal faster).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::dinoCharacterStaminaDrainMultiplier,
                            ) { copy(dinoCharacterStaminaDrainMultiplier = it) },
                            label = "Dino Stamina Drain Multiplier",
                            hint =
                                """Specifies the scaling factor for creatures\' stamina """ +
                                    "consumption. Higher values increase stamina " +
                                    "consumption (creatures get tired faster).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::tamedDinoDamageMultiplier,
                            ) { copy(tamedDinoDamageMultiplier = it) },
                            label = "Damage Multiplier",
                            hint =
                                "Specifies the scaling factor for the damage tame " +
                                    "creatures deal with their attacks. The default value " +
                                    "1 provides normal damage. Higher values increase " +
                                    "damage. Lower values decrease it.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::tamedDinoResistanceMultiplier,
                            ) { copy(tamedDinoResistanceMultiplier = it) },
                            label = "Resistance Multiplier",
                            hint =
                                "Specifies the scaling factor for the resistance to " +
                                    "damage tame creatures receive when attacked. The " +
                                    "default value 1 provides normal damage. Higher " +
                                    "values decrease resistance, increasing damage per " +
                                    "attack. Lower values increase it, reducing damage " +
                                    "per attack.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::tamedDinoCharacterFoodDrainMultiplier) {
                                copy(tamedDinoCharacterFoodDrainMultiplier = it)
                            },
                            label = "Food Drain Multiplier",
                            hint = "Scales how fast tame creatures consume food.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::tamedDinoTorporDrainMultiplier,
                            ) { copy(tamedDinoTorporDrainMultiplier = it) },
                            label = "Torpor Drain Multiplier",
                            hint = "Scales how fast tamed creatures lose torpor.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::dinoHarvestingDamageMultiplier,
                            ) { copy(dinoHarvestingDamageMultiplier = it) },
                            label = "Dino Harvesting Damage Multiplier",
                            hint =
                                "Scales the damage done to a harvestable item/entity " +
                                    "by a tame. A higher number increases (by percentage) " +
                                    "the speed of harvesting.",
                            min = 0.1f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::passiveTameIntervalMultiplier,
                            ) { copy(passiveTameIntervalMultiplier = it) },
                            label = "Passive Tame Interval Multiplier",
                            hint =
                                "Scales how often a survivor gets tame requests for " +
                                    "passive tame creatures.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_3",
                header = "Wild Dinos",
                fields =
                    listOf(
                        Field.FloatSlider(
                            serverSetting(ServerSettings::dinoDamageMultiplier) { copy(dinoDamageMultiplier = it) },
                            label = "Damage Multiplier",
                            hint =
                                "Specifies the scaling factor for the damage wild " +
                                    "creatures deal with their attacks. The default value " +
                                    "1 provides normal damage. Higher values increase " +
                                    "damage. Lower values decrease it.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::dinoResistanceMultiplier,
                            ) { copy(dinoResistanceMultiplier = it) },
                            label = "Resistance Multiplier",
                            hint =
                                "Specifies the scaling factor for the resistance to " +
                                    "damage wild creatures receive when attacked. The " +
                                    "default value 1 provides normal damage. Higher " +
                                    "values decrease resistance, increasing damage per " +
                                    "attack. Lower values increase it, reducing damage " +
                                    "per attack.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::wildDinoCharacterFoodDrainMultiplier,
                            ) { copy(wildDinoCharacterFoodDrainMultiplier = it) },
                            label = "Food Drain Multiplier",
                            hint = "Scales how fast wild creatures consume food.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::wildDinoTorporDrainMultiplier,
                            ) { copy(wildDinoTorporDrainMultiplier = it) },
                            label = "Torpor Drain Multiplier",
                            hint = "Scales how fast wild creatures lose torpor.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_4",
                header = "Other",
                fields =
                    listOf(
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::dinoTurretDamageMultiplier,
                            ) { copy(dinoTurretDamageMultiplier = it) },
                            label = "Dino Turret Damage Multiplier",
                            hint =
                                "Scales the damage done by Turrets towards a " +
                                    "creature. A higher value increases it (by " +
                                    "percentage).",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_5",
                header = "Taming",
                fields =
                    listOf(
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::dinoCharacterFoodDrainMultiplier,
                            ) { copy(dinoCharacterFoodDrainMultiplier = it) },
                            label = "Dino food drain multiplier",
                            hint = "Scales food consumption for all dinos. Default is 1.0.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::allowAnyoneBabyImprintCuddle,
                            ) { copy(allowAnyoneBabyImprintCuddle = it) },
                            label = "Anyone can imprint-cuddle",
                            hint =
                                "If enabled, any player can take care of a baby, not " +
                                    "just the imprinter.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::disableImprintDinoBuff) { copy(disableImprintDinoBuff = it) },
                            label = "Disable imprint buff",
                            hint = "If enabled, the imprint stat buff is not applied.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::forceGachaUnhappyInCaves,
                            ) { copy(forceGachaUnhappyInCaves = it) },
                            label = "Gacha unhappy in caves",
                            hint = "If enabled, Gachas are unhappy when placed in caves.",
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_6",
                header = "Breeding and imprinting",
                fields =
                    listOf(
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::matingIntervalMultiplier,
                            ) { copy(matingIntervalMultiplier = it) },
                            label = "Mating interval multiplier",
                            hint =
                                "Scales the time between matings. Lower values allow " +
                                    "mating more often.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::matingSpeedMultiplier) { copy(matingSpeedMultiplier = it) },
                            label = "Mating speed multiplier",
                            hint = "Scales how fast dinos mate.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::eggHatchSpeedMultiplier,
                            ) { copy(eggHatchSpeedMultiplier = it) },
                            label = "Egg hatch speed multiplier",
                            hint = "Scales how fast fertilized eggs hatch.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::babyMatureSpeedMultiplier,
                            ) { copy(babyMatureSpeedMultiplier = it) },
                            label = "Baby mature speed multiplier",
                            hint = "Scales how fast babies mature.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::babyFoodConsumptionSpeedMultiplier,
                            ) { copy(babyFoodConsumptionSpeedMultiplier = it) },
                            label = "Baby food consumption multiplier",
                            hint = "Scales how fast babies eat.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::babyImprintAmountMultiplier,
                            ) { copy(babyImprintAmountMultiplier = it) },
                            label = "Baby imprint amount multiplier",
                            hint = "Scales the imprint percentage gained per cuddle.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::babyImprintingStatScaleMultiplier,
                            ) { copy(babyImprintingStatScaleMultiplier = it) },
                            label = "Imprint stat scale multiplier",
                            hint = "Scales the stat bonus from imprinting. Set to 0 to disable it.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::babyCuddleIntervalMultiplier,
                            ) { copy(babyCuddleIntervalMultiplier = it) },
                            label = "Cuddle interval multiplier",
                            hint = "Scales how often babies want to cuddle.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::babyCuddleGracePeriodMultiplier,
                            ) { copy(babyCuddleGracePeriodMultiplier = it) },
                            label = "Cuddle grace period multiplier",
                            hint =
                                "Scales how long you can delay a cuddle before " +
                                    "imprint quality drops.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::babyCuddleLoseImprintQualitySpeedMultiplier) {
                                copy(babyCuddleLoseImprintQualitySpeedMultiplier = it)
                            },
                            label = "Cuddle quality loss multiplier",
                            hint = "Scales how fast imprint quality drops after the grace period.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_7",
                header = "Cryopods",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::allowCryoFridgeOnSaddle,
                            ) { copy(allowCryoFridgeOnSaddle = it) },
                            label = "Allow cryofridge on saddles",
                            hint =
                                "If enabled, cryofridges can be built on platform " +
                                    "saddles and rafts.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::disableCryopodEnemyCheck,
                            ) { copy(disableCryopodEnemyCheck = it) },
                            label = "Disable cryopod enemy check",
                            hint = "If enabled, the enemy proximity check for cryopods is skipped.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::disableCryopodFridgeRequirement,
                            ) { copy(disableCryopodFridgeRequirement = it) },
                            label = "Disable cryopod fridge requirement",
                            hint = "If enabled, cryopods work without a powered cryofridge.",
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_settings_sec_8",
                header = "Other",
                fields =
                    listOf(
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::useDinoLevelUpAnimations,
                            ) { copy(useDinoLevelUpAnimations = it) },
                            label = "Dino level-up animations",
                            hint = "If enabled, dinos play level-up animations.",
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_tamed_stats",
                header = "Per-Level Stats",
                fields =
                    listOf(
                        Field.Stats(
                            gameSetting(
                                ShooterGameMode::perLevelStatsMultiplierDinoTamed,
                            ) { copy(perLevelStatsMultiplierDinoTamed = it) },
                            label = "Tamed Dino Per-Level Stats",
                            hint =
                                "If enabled, changes amount of stats gained for each " +
                                    "level on tamed creatures.",
                            stats =
                                listOf(
                                    Stat(
                                        index = 0,
                                        label = "Health",
                                        hint =
                                            "Specifies multiplier for health gained per level. " +
                                                "Higher values increase Health faster; lower values " +
                                                "increase Health slower.",
                                        default = 0.2f,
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
                                        default = 0.17f,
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
                            turnedOnAs = ShooterGameMode.createPerLevelStatsMultiplierDinoTamedDefault(),
                            min = 0.01f,
                            max = 25.0f,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_tamed_add_stats",
                fields =
                    listOf(
                        Field.Stats(
                            gameSetting(
                                ShooterGameMode::perLevelStatsMultiplierDinoTamedAdd,
                            ) { copy(perLevelStatsMultiplierDinoTamedAdd = it) },
                            label = "Tamed Dino Per-Level Stats (Add)",
                            hint =
                                "If enabled, changes the amount immediately added for " +
                                    "tamed creatures.",
                            stats =
                                listOf(
                                    Stat(
                                        index = 0,
                                        label = "Health",
                                        hint =
                                            "Specifies multiplier for health gained per level. " +
                                                "Higher values increase Health faster; lower values " +
                                                "increase Health slower.",
                                        default = 0.14f,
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
                                        default = 0.14f,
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
                            turnedOnAs = ShooterGameMode.createPerLevelStatsMultiplierDinoTamedAddDefault(),
                            min = 0.01f,
                            max = 25.0f,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_tamed_aff_stats",
                fields =
                    listOf(
                        Field.Stats(
                            gameSetting(ShooterGameMode::perLevelStatsMultiplierDinoTamedAffinity) {
                                copy(perLevelStatsMultiplierDinoTamedAffinity = it)
                            },
                            label = "Tamed Dino Per-Level Stats (Affinity)",
                            hint =
                                "If enabled, changes the amount applied dependant on " +
                                    "affinity for tamed creatures.",
                            stats =
                                listOf(
                                    Stat(
                                        index = 0,
                                        label = "Health",
                                        hint =
                                            "Specifies multiplier for health gained per level. " +
                                                "Higher values increase Health faster; lower values " +
                                                "increase Health slower.",
                                        default = 0.44f,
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
                                        default = 0.44f,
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
                            turnedOnAs = ShooterGameMode.createPerLevelStatsMultiplierDinoTamedAffinityDefault(),
                            min = 0.01f,
                            max = 25.0f,
                        ),
                    ),
            ),
            SettingSection(
                id = "dino_wild_stats",
                fields =
                    listOf(
                        Field.Stats(
                            gameSetting(
                                ShooterGameMode::perLevelStatsMultiplierDinoWild,
                            ) { copy(perLevelStatsMultiplierDinoWild = it) },
                            label = "Wild Dino Per-Level Stats",
                            hint =
                                "If enabled, changes amount of stats gained for each " +
                                    "level on wild creatures.",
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
                            turnedOnAs = ShooterGameMode.createPerLevelStatsMultiplierDinoWildDefault(),
                            min = 0.01f,
                            max = 25.0f,
                        ),
                    ),
            ),
        ),
    )
