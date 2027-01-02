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

internal val rulesSettings =
    CategorySettings(
        SettingCategory.RULES,
        listOf(
            SettingSection(
                id = "rules_sec_0",
                header = "Game mode",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::serverPVE) { copy(serverPVE = it) },
                            label = "Enable PvE",
                            hint = "If enabled, disables PVP and enables PvE",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::serverHardcore) { copy(serverHardcore = it) },
                            label = "Enable Hardcore Mode",
                            hint =
                                "Enables Hardcore mode (player characters revert to " +
                                    "level 1 upon death)",
                        ),
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::useSingleplayerSettings,
                            ) { copy(useSingleplayerSettings = it) },
                            label = "Use Singleplayer Settings",
                            hint =
                                "If Enabled, all game settings will be more balanced " +
                                    "for an individual player experience. Useful for " +
                                    "dedicated server with a very small amount of players.",
                        ),
                        Field.Toggle(
                            gameSetting(ShooterGameMode::showCreativeMode) { copy(showCreativeMode = it) },
                            label = "Allow Creative Mode",
                            hint =
                                "If Enabled, adds a button to the pause menu to " +
                                    "enable/disable creative mode.",
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_1",
                header = "Combat",
                fields =
                    listOf(
                        Field.Toggle(
                            gameSetting(ShooterGameMode::disableFriendlyFire) { copy(disableFriendlyFire = it) },
                            label = "Disable PvP Friendly Fire",
                            hint =
                                "If enabled prevents Friendly-Fire in PvP (among " +
                                    "tribe mates/tames/structures)",
                        ),
                        Field.Toggle(
                            gameSetting(ShooterGameMode::pvEDisableFriendlyFire) { copy(pvEDisableFriendlyFire = it) },
                            label = "Disable PvE Friendly Fire",
                            hint =
                                "If enabled prevents Friendly-Fire in PvE (among " +
                                    "tribe mates/tames/structures)",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::allowMultipleAttachedC4,
                            ) { copy(allowMultipleAttachedC4 = it) },
                            label = "Allow multiple C4 per creature",
                            hint = "If enabled, more than one C4 can be attached to a creature.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::ignorePvpMountedWeaponryRestrictions,
                            ) { copy(ignorePvpMountedWeaponryRestrictions = it) },
                            label = "Ignore mounted weapon restrictions",
                            hint =
                                "Allows mounted players to use weapons on the " +
                                    "restricted creatures.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::preventMateBoost) { copy(preventMateBoost = it) },
                            label = "Prevent mate boost",
                            hint = "If enabled, creatures do not receive the mate boost.",
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_2",
                header = "Offline protection",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::preventOfflinePvP) { copy(preventOfflinePvP = it) },
                            label = "Prevent offline PvP",
                            hint = "If enabled, players are protected from PvP while offline.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::preventOfflinePvPInterval,
                            ) { copy(preventOfflinePvPInterval = it) },
                            label = "Offline protection interval (seconds)",
                            hint =
                                "Grace period after logging out before offline " +
                                    "protection ends. 0 uses ARK's default.",
                            min = 0.0f,
                            max = 3600.0f,
                            manualInput = true,
                            outsideRange = true,
                            enabledWhen = { it.gameUserSettings.serverSettings.preventOfflinePvP },
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_3",
                header = "Building",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::allowCaveBuildingPvE) { copy(allowCaveBuildingPvE = it) },
                            label = "Enable PvE Cave Building",
                            hint =
                                "If enabled, allows building in caves when PvE mode " +
                                    "is also enabled",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::allowCaveBuildingPvP) { copy(allowCaveBuildingPvP = it) },
                            label = "Enable PvP Cave Building",
                            hint =
                                "If enabled, allows building in caves when PvP mode " +
                                    "is also enabled",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::enableExtraStructurePreventionVolumes) {
                                copy(enableExtraStructurePreventionVolumes = it)
                            },
                            label = "Prevent building in resource rich areas",
                            hint = "If enabled, disables building in specific resource-rich areas",
                        ),
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::ignoreStructuresPreventionVolumes,
                            ) { copy(ignoreStructuresPreventionVolumes = it) },
                            label = "Ignore prevention volumes",
                            hint = "If enabled, structures can be built inside prevention volumes.",
                        ),
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::disableStructurePlacementCollision,
                            ) { copy(disableStructurePlacementCollision = it) },
                            label = "Disable structure placement collision",
                            hint = "If enabled, structures can clip into terrain.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::pveAllowStructuresAtSupplyDrops,
                            ) { copy(pveAllowStructuresAtSupplyDrops = it) },
                            label = "Allow structures at supply drops",
                            hint = "If enabled, players can build near supply drops on PvE servers.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::forceAllStructureLocking,
                            ) { copy(forceAllStructureLocking = it) },
                            label = "Force structure locking",
                            hint = "If enabled, all structures start locked.",
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_4",
                header = "Supply drops",
                fields =
                    listOf(
                        Field.Toggle(
                            gameSetting(ShooterGameMode::disableLootCrates) { copy(disableLootCrates = it) },
                            label = "Disable Supply drops",
                            hint =
                                "If enabled, prevents spawning of Loot crates " +
                                    "(artifact crates will still spawn)",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::randomSupplyCratePoints,
                            ) { copy(randomSupplyCratePoints = it) },
                            label = "Randomize Supply Crate Points",
                            hint =
                                "If enabled, supply drops are in random locations. " +
                                    "Note: This setting is known to cause artifacts " +
                                    "becoming inaccessible on Ragnarok if active.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::allowCrateSpawnsOnTopOfStructures,
                            ) { copy(allowCrateSpawnsOnTopOfStructures = it) },
                            label = "Allow Crate Spawns on Top of Structures",
                            hint =
                                "If enabled, allows from-the-air Supply Crates to " +
                                    "appear on top of Structures, rather than being " +
                                    "prevented by Structures",
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_5",
                header = "Health",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::preventDiseases) { copy(preventDiseases = it) },
                            label = "Enable Diseases",
                            hint = "If enabled, completely enables diseases on the server.",
                            inverted = true,
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::nonPermanentDiseases) { copy(nonPermanentDiseases = it) },
                            label = "Non-Permanent Diseases",
                            hint =
                                "If enabled, makes permanent diseases not permanent. " +
                                    "Players will lose them if on re-spawn.",
                            enabledWhen = { !it.gameUserSettings.serverSettings.preventDiseases },
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::enableCryoSicknessPVE) { copy(enableCryoSicknessPVE = it) },
                            label = "Enable PvE Cryo Sickness",
                            hint =
                                "If enabled, enables Cryopod cooldown timer when " +
                                    "deploying a creature in PvE.",
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_6",
                header = "Tribes and alliances",
                fields =
                    listOf(
                        Field.IntSlider(
                            gameSetting(
                                ShooterGameMode::maxNumberOfPlayersInTribe,
                            ) { copy(maxNumberOfPlayersInTribe = it) },
                            label = "Max Players In Tribe",
                            hint =
                                "Sets the maximum survivors allowed in a tribe. A " +
                                    "value of 1 effectively disables tribes. The default " +
                                    "value of 0 means there is no limit.",
                            min = 0,
                            max = 100,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            serverSetting(
                                ServerSettings::tribeNameChangeCooldown,
                            ) { copy(tribeNameChangeCooldown = it) },
                            label = "Tribe Name Change Cooldown",
                            hint =
                                "Value passed to ARK unchanged. The unit is " +
                                    "ambiguous: the wiki says minutes, but the published " +
                                    "official value (172800 = 2 days) only makes sense as " +
                                    "seconds. Default is 15. Verify the unit on your " +
                                    "server before relying on a duration.",
                            min = 0,
                            max = 2880,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            gameSetting(ShooterGameMode::tribeSlotReuseCooldown) { copy(tribeSlotReuseCooldown = it) },
                            label = "Tribe Slot Reuse Cooldown (minutes)",
                            hint =
                                "Locks a tribe slot for the value in seconds, e.g. " +
                                    "3600 means 1 hour. The manager displays this in " +
                                    "minutes. Used on Official Small Tribes servers.",
                            min = 0,
                            max = 60,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::preventTribeAlliances) { copy(preventTribeAlliances = it) },
                            label = "Allow Tribe Alliances",
                            hint =
                                "If enabled, allows tribes to officially declare " +
                                    "alliances with each other.",
                            inverted = true,
                        ),
                        Field.IntSlider(
                            gameSetting(ShooterGameMode::maxAlliancesPerTribe) { copy(maxAlliancesPerTribe = it) },
                            label = "Max Alliances Per Tribe",
                            hint =
                                "If set, defines maximum alliances a tribe can form. " +
                                    "A value of 0 means no limit.",
                            min = 0,
                            max = 100,
                            manualInput = true,
                            outsideRange = true,
                            enabledWhen = { !it.gameUserSettings.serverSettings.preventTribeAlliances },
                        ),
                        Field.IntSlider(
                            gameSetting(ShooterGameMode::maxTribesPerAlliance) { copy(maxTribesPerAlliance = it) },
                            label = "Max Tribes Per Alliance",
                            hint =
                                "If set, defines maximum number of tribes allowed in " +
                                    "an alliance. A value of 0 means no limit.",
                            min = 0,
                            max = 100,
                            manualInput = true,
                            outsideRange = true,
                            enabledWhen = { !it.gameUserSettings.serverSettings.preventTribeAlliances },
                        ),
                        Field.Toggle(
                            gameSetting(ShooterGameMode::pveAllowTribeWar) { copy(pveAllowTribeWar = it) },
                            label = "Allow Tribe Warfare",
                            hint =
                                "If enabled, tribes can officially declare war on " +
                                    "each other for mutually-agreed-upon periods (PvE).",
                        ),
                        Field.Toggle(
                            gameSetting(ShooterGameMode::pveAllowTribeWarCancel) { copy(pveAllowTribeWarCancel = it) },
                            label = "Allow Cancelling Tribe Warfare",
                            hint =
                                "If enabled, allows cancellation of an agreed-upon " +
                                    "war before it has started.",
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_7",
                header = "Custom recipes",
                fields =
                    listOf(
                        Field.Toggle(
                            gameSetting(ShooterGameMode::allowCustomRecipes) { copy(allowCustomRecipes = it) },
                            label = "Allow Custom Recipes",
                            hint =
                                "If enabled, allows custom RP-oriented Recipe/Cooking " +
                                    "System (including Skill-Based results).",
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::customRecipeEffectivenessMultiplier,
                            ) { copy(customRecipeEffectivenessMultiplier = it) },
                            label = "Custom Recipe Effectiveness Multiplier",
                            hint =
                                "Scales the effectiveness of custom recipes. A higher " +
                                    "value increases (by percentage) their effectiveness.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                            enabledWhen = { it.game.shooterGameMode.allowCustomRecipes },
                        ),
                        Field.FloatSlider(
                            gameSetting(
                                ShooterGameMode::customRecipeSkillMultiplier,
                            ) { copy(customRecipeSkillMultiplier = it) },
                            label = "Custom Recipe Skill Multiplier",
                            hint =
                                "Scales the effect of the players crafting speed " +
                                    "level that is used as a base for the formula in " +
                                    "creating a custom recipe. A higher number increases " +
                                    "(by percentage) the effect.",
                            min = 0.1f,
                            max = 5.0f,
                            manualInput = true,
                            outsideRange = true,
                            enabledWhen = { it.game.shooterGameMode.allowCustomRecipes },
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_8",
                header = "Creature decay",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::disableDinoDecayPvE) { copy(disableDinoDecayPvE = it) },
                            label = "Disable dino decay in PvE",
                            hint = "If enabled, unclaimed dinos do not decay on PvE servers.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::pveDinoDecayPeriodMultiplier,
                            ) { copy(pveDinoDecayPeriodMultiplier = it) },
                            label = "PvE dino decay period multiplier",
                            hint = "Scales the PvE dino decay period.",
                            min = 0.0f,
                            max = 10.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::pvpDinoDecay) { copy(pvpDinoDecay = it) },
                            label = "PvP dino decay",
                            hint = "If enabled, unclaimed dinos decay on PvP servers.",
                        ),
                    ),
            ),
            SettingSection(
                id = "rules_sec_9",
                header = "Flying and leveling",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::forceAllowCaveFlyers) { copy(forceAllowCaveFlyers = it) },
                            label = "Force allow cave flyers",
                            hint = "Adds -ForceAllowCaveFlyers so flyers can enter caves.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::allowFlyingStaminaRecovery,
                            ) { copy(allowFlyingStaminaRecovery = it) },
                            label = "Flying stamina recovery",
                            hint = "If enabled, stamina recovers while standing on a flyer.",
                        ),
                        Field.Toggle(
                            gameSetting(ShooterGameMode::allowSpeedLeveling) { copy(allowSpeedLeveling = it) },
                            label = "Allow speed leveling",
                            hint = "If enabled, players can spend points on movement speed.",
                        ),
                        Field.Toggle(
                            gameSetting(
                                ShooterGameMode::allowFlyerSpeedLeveling,
                            ) { copy(allowFlyerSpeedLeveling = it) },
                            label = "Allow flyer speed leveling",
                            hint = "If enabled, flyers can spend points on movement speed.",
                        ),
                        Field.Toggle(
                            gameSetting(ShooterGameMode::allowUnlimitedRespecs) { copy(allowUnlimitedRespecs = it) },
                            label = "Allow unlimited respecs",
                            hint = "If enabled, players can respec without a cooldown.",
                        ),
                    ),
            ),
        ),
    )
