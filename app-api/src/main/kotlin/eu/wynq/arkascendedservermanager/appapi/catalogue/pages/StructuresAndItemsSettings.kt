package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.gameSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.optionSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.serverSetting
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.appapi.server.Options

internal val structuresAndItemsSettings =
    CategorySettings(
        SettingCategory.STRUCTURES_AND_ITEMS,
        listOf(
            SettingSection(
                id = "structures_and_items_sec_0",
                header = "Structure limits",
                fields =
                    listOf(
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::structureResistanceMultiplier,
                            ) { copy(structureResistanceMultiplier = it) },
                            label = "Structure resistance multiplier",
                            hint =
                                "Scales how much damage structures take. Higher " +
                                    "values make structures tougher.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::structurePreventResourceRadiusMultiplier) {
                                copy(structurePreventResourceRadiusMultiplier = it)
                            },
                            label = "Resource prevention radius multiplier",
                            hint =
                                "Scales the radius around structures where resources " +
                                    "cannot respawn.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            serverSetting(
                                ServerSettings::theMaxStructuresInRange,
                            ) { copy(theMaxStructuresInRange = it) },
                            label = "Max structures in range",
                            hint =
                                "Maximum number of structures that can be built " +
                                    "within the hard-coded range. Default is 10500.",
                            min = 0,
                            max = 50000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::ignoreLimitMaxStructuresInRangeTypeFlag) {
                                copy(ignoreLimitMaxStructuresInRangeTypeFlag = it)
                            },
                            label = "Ignore structure type limit",
                            hint = "If enabled, the structure limit ignores structure type flags.",
                        ),
                    ),
            ),
            SettingSection(
                id = "structures_and_items_sec_1",
                header = "Platform saddles",
                fields =
                    listOf(
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::perPlatformMaxStructuresMultiplier,
                            ) { copy(perPlatformMaxStructuresMultiplier = it) },
                            label = "Per-platform structure multiplier",
                            hint =
                                "Multiplier for the number of structures allowed on a " +
                                    "platform saddle.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(ServerSettings::platformSaddleBuildAreaBoundsMultiplier) {
                                copy(platformSaddleBuildAreaBoundsMultiplier = it)
                            },
                            label = "Platform build area multiplier",
                            hint = "Multiplier for the build area bounds around platform saddles.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            serverSetting(
                                ServerSettings::maxPlatformSaddleStructureLimit,
                            ) { copy(maxPlatformSaddleStructureLimit = it) },
                            label = "Max structures per platform saddle",
                            hint =
                                "Maximum number of structures allowed on a single " +
                                    "platform saddle. Default is 75.",
                            min = 0,
                            max = 1000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::overrideStructurePlatformPrevention,
                            ) { copy(overrideStructurePlatformPrevention = it) },
                            label = "Override platform prevention",
                            hint =
                                "If enabled, allows structures on platform saddles " +
                                    "where ARK would normally prevent them.",
                        ),
                    ),
            ),
            SettingSection(
                id = "structures_and_items_sec_2",
                header = "Pickup",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::alwaysAllowStructurePickup,
                            ) { copy(alwaysAllowStructurePickup = it) },
                            label = "Always allow structure pickup",
                            hint = "If enabled, disables the pickup timer for structures.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::structurePickupTimeAfterPlacement,
                            ) { copy(structurePickupTimeAfterPlacement = it) },
                            label = "Pickup time after placement (seconds)",
                            hint =
                                "Seconds after placement during which a structure can " +
                                    "be picked up. Default is 30.",
                            min = 0.0f,
                            max = 300.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::structurePickupHoldDuration,
                            ) { copy(structurePickupHoldDuration = it) },
                            label = "Pickup hold duration (seconds)",
                            hint = "Seconds the pickup key must be held. Default is 0.5.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "structures_and_items_sec_3",
                header = "Decay",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::disableStructureDecayPvE,
                            ) { copy(disableStructureDecayPvE = it) },
                            label = "Disable PvE structure decay",
                            hint = "If enabled, PvE structures do not decay.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::pvEStructureDecayPeriodMultiplier,
                            ) { copy(pvEStructureDecayPeriodMultiplier = it) },
                            label = "PvE decay period multiplier",
                            hint = "Scales the PvE structure decay period.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::pvPStructureDecay) { copy(pvPStructureDecay = it) },
                            label = "Enable PvP structure decay",
                            hint =
                                "If enabled, structures decay on PvP servers even " +
                                    "while offline protection is active.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::autoDestroyOldStructuresMultiplier,
                            ) { copy(autoDestroyOldStructuresMultiplier = it) },
                            label = "Auto-destroy old structures multiplier",
                            hint =
                                "Scales the auto-destroy timer for old structures. " +
                                    "Requires the AutoDestroyStructures launch flag below.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            optionSetting(Options::autoDestroyStructures) { copy(autoDestroyStructures = it) },
                            label = "Enable auto-destroy structures flag",
                            hint =
                                "Adds -AutoDestroyStructures to the launch line; " +
                                    "required for the multiplier above to have any effect.",
                        ),
                    ),
            ),
            SettingSection(
                id = "structures_and_items_sec_4",
                header = "Turrets",
                fields =
                    listOf(
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::hardLimitTurretsInRange,
                            ) { copy(hardLimitTurretsInRange = it) },
                            label = "Hard turret limit",
                            hint = "If enabled, enforces the hard turret limit.",
                        ),
                        Field.Toggle(
                            gameSetting(ShooterGameMode::limitTurretsInRange) { copy(limitTurretsInRange = it) },
                            label = "Limit turrets in range",
                            hint = "If enabled, limits the number of automated turrets in range.",
                        ),
                        Field.IntSlider(
                            gameSetting(ShooterGameMode::limitTurretsNum) { copy(limitTurretsNum = it) },
                            label = "Max turrets in range",
                            hint = "Maximum number of turrets in range. Default is 100.",
                            min = 0,
                            max = 1000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.FloatSlider(
                            gameSetting(ShooterGameMode::limitTurretsRange) { copy(limitTurretsRange = it) },
                            label = "Turret limit range",
                            hint =
                                "Radius, in Unreal units, used for the turret limit. " +
                                    "Default is 10000.",
                            min = 0.0f,
                            max = 50000.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "structures_and_items_sec_5",
                header = "Items",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::clampItemStats) { copy(clampItemStats = it) },
                            label = "Clamp item stats",
                            hint =
                                "If enabled, item stats are clamped. Per-stat clamps " +
                                    "are planned for the Tables tab.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::itemStackSizeMultiplier,
                            ) { copy(itemStackSizeMultiplier = it) },
                            label = "Item stack size multiplier",
                            hint = "Global multiplier for item stack sizes.",
                            min = 0.0f,
                            max = 100.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "structures_and_items_sec_6",
                header = "Wireless crafting",
                fields =
                    listOf(
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::disableWirelessCrafting,
                            ) { copy(disableWirelessCrafting = it) },
                            label = "Disable wireless crafting",
                            hint = "If enabled, disables wireless crafting entirely.",
                        ),
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::disableWirelessCraftingForPlayers,
                            ) { copy(disableWirelessCraftingForPlayers = it) },
                            label = "Disable for players",
                            hint = "If enabled, players cannot craft wirelessly.",
                        ),
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::disableWirelessCraftingForDinos,
                            ) { copy(disableWirelessCraftingForDinos = it) },
                            label = "Disable for dinos",
                            hint = "If enabled, dinos cannot craft wirelessly.",
                        ),
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::disableWirelessCraftingForStructures,
                            ) { copy(disableWirelessCraftingForStructures = it) },
                            label = "Disable for structures",
                            hint = "If enabled, structures cannot craft wirelessly.",
                        ),
                        Field.IntSlider(
                            gameSetting(
                                ShooterGameMode::wirelessCraftingRangeOverride,
                            ) { copy(wirelessCraftingRangeOverride = it) },
                            label = "Wireless crafting range",
                            hint = "Wireless crafting range in Unreal units. Default is 3000.",
                            min = 0,
                            max = 10000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "structures_and_items_sec_7",
                header = "Generators",
                fields =
                    listOf(
                        Field.IntSlider(
                            gameSetting(ShooterGameMode::limitGeneratorsNum) { copy(limitGeneratorsNum = it) },
                            label = "Max generators in range",
                            hint = "Maximum number of generators in range. Default is 3.",
                            min = 0,
                            max = 100,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            gameSetting(ShooterGameMode::limitGeneratorsRange) { copy(limitGeneratorsRange = it) },
                            label = "Generator limit range",
                            hint =
                                "Radius, in Unreal units, for the generator limit. " +
                                    "Default is 15000.",
                            min = 0,
                            max = 50000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
        ),
    )
