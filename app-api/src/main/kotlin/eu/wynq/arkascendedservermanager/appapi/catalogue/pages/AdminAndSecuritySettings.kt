package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.optionSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.serverSetting
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.server.Options

internal val adminAndSecuritySettings =
    CategorySettings(
        SettingCategory.ADMIN_AND_SECURITY,
        listOf(
            SettingSection(
                id = "admin_and_security_sec_0",
                header = "Lists and URLs",
                fields =
                    listOf(
                        Field.OptionalText(
                            serverSetting(ServerSettings::banListUrl) { copy(banListUrl = it) },
                            label = "Ban list URL",
                            hint = "Ban list URL, sets the global ban list.",
                            turnedOnAs = "https://cdn2.arkdedicated.com/asa/BanList.txt",
                        ),
                        Field.Text(
                            serverSetting(ServerSettings::adminListUrl) { copy(adminListUrl = it) },
                            label = "Admin list URL",
                            hint =
                                "URL to the admin list. ARK fetches it periodically; " +
                                    "the format matches the ban list.",
                        ),
                        Field.Text(
                            serverSetting(
                                ServerSettings::cosmeticWhitelistOverride,
                            ) { copy(cosmeticWhitelistOverride = it) },
                            label = "Cosmetic whitelist override URL",
                            hint =
                                "URL to a comma-separated custom-cosmetic whitelist " +
                                    "(ModID|dynamic download|blueprints).",
                        ),
                    ),
            ),
            SettingSection(
                id = "admin_and_security_sec_1",
                header = "Character tracking",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::useCharacterTracker) { copy(useCharacterTracker = it) },
                            label = "Use character tracker",
                            hint =
                                "If enabled, ARK tracks character data for the " +
                                    "server. Default is off.",
                        ),
                    ),
            ),
            SettingSection(
                id = "admin_and_security_sec_2",
                header = "Cheat and dupe protection",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::useItemDupeCheck) { copy(useItemDupeCheck = it) },
                            label = "Item dupe check",
                            hint =
                                "Adds extra item dupe protection. Can affect mods, so " +
                                    "test before enabling on a modded server.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::forceDupeLog) { copy(forceDupeLog = it) },
                            label = "Force dupe log",
                            hint = "Forces dupe logging even when dupe-log deletes are enabled.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::disableDupeLogDeletes) { copy(disableDupeLogDeletes = it) },
                            label = "Disable dupe log deletes",
                            hint = "Prevents ARK from deleting dupe-log entries.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::ignoreDupedItems) { copy(ignoreDupedItems = it) },
                            label = "Ignore duped items",
                            hint =
                                "If a duped item is detected it is ignored rather " +
                                    "than deleted. This does not disable the checks.",
                        ),
                        Field.FloatSlider(
                            serverSetting(
                                ServerSettings::updateAllowedCheatersInterval,
                            ) { copy(updateAllowedCheatersInterval = it) },
                            label = "Allowed cheaters refresh interval (seconds)",
                            hint =
                                "Seconds between refreshes of the allowed-cheaters " +
                                    "list. Default is 600.",
                            min = 0.0f,
                            max = 3600.0f,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "admin_and_security_sec_3",
                header = "Mesh protection",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::serverEnableMeshChecking,
                            ) { copy(serverEnableMeshChecking = it) },
                            label = "Enable mesh checking",
                            hint = "If enabled, the server checks for players under the mesh.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::enableMeshBitingProtection,
                            ) { copy(enableMeshBitingProtection = it) },
                            label = "Enable mesh biting protection",
                            hint = "If enabled, protects against mesh biting.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noUnderMeshChecking) { copy(noUnderMeshChecking = it) },
                            label = "Disable under-mesh checking",
                            hint = "Launch flag that disables anti-mesh checking entirely.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noUnderMeshKilling) { copy(noUnderMeshKilling = it) },
                            label = "Disable under-mesh killing",
                            hint =
                                "Launch flag that disables anti-mesh kills but keeps " +
                                    "teleporting.",
                        ),
                    ),
            ),
        ),
    )
