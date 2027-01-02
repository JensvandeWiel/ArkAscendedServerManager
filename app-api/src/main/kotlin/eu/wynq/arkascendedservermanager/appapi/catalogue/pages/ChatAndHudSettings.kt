package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.gameSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.serverSetting
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode

internal val chatAndHudSettings =
    CategorySettings(
        SettingCategory.CHAT_AND_HUD,
        listOf(
            SettingSection(
                id = "chat_and_hud_sec_0",
                header = "Chat",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::adminLogging) { copy(adminLogging = it) },
                            label = "Log admin commands",
                            hint = "If enabled, all admin commands are written to the in-game chat.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::globalVoiceChat) { copy(globalVoiceChat = it) },
                            label = "Global voice chat",
                            hint = "If enabled, voice chat is global instead of proximity based.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::proximityChat) { copy(proximityChat = it) },
                            label = "Proximity chat",
                            hint = "If enabled, players can hear nearby voice chat.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::dontAlwaysNotifyPlayerJoined,
                            ) { copy(dontAlwaysNotifyPlayerJoined = it) },
                            label = "Disable join notifications",
                            hint = "If enabled, player join notifications are globally disabled.",
                        ),
                    ),
            ),
            SettingSection(
                id = "chat_and_hud_sec_1",
                header = "Word filter",
                fields =
                    listOf(
                        Field.Text(
                            serverSetting(ServerSettings::badWordListUrl) { copy(badWordListUrl = it) },
                            label = "Bad word list URL",
                            hint =
                                "URL to the bad-word list. ASA official: " +
                                    "http://cdn2.arkdedicated.com/asa/badwords.txt. Leave " +
                                    "empty to use ARK's default.",
                        ),
                        Field.Text(
                            serverSetting(ServerSettings::badWordWhiteListUrl) { copy(badWordWhiteListUrl = it) },
                            label = "Bad word whitelist URL",
                            hint =
                                "URL to the allow-word list. ASA official: " +
                                    "http://cdn2.arkdedicated.com/asa/goodwords.txt. " +
                                    "Leave empty to use ARK's default.",
                        ),
                    ),
            ),
            SettingSection(
                id = "chat_and_hud_sec_2",
                header = "HUD and visuals",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::serverCrosshair) { copy(serverCrosshair = it) },
                            label = "Show crosshair",
                            hint = "If disabled, the crosshair is hidden for all players.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::showMapPlayerLocation) { copy(showMapPlayerLocation = it) },
                            label = "Show player location on map",
                            hint =
                                "If disabled, players cannot see their exact position " +
                                    "on the map.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::allowThirdPersonPlayer) { copy(allowThirdPersonPlayer = it) },
                            label = "Allow third-person camera",
                            hint = "If disabled, third-person camera is disabled on the server.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::allowHitMarkers) { copy(allowHitMarkers = it) },
                            label = "Allow hit markers",
                            hint = "If disabled, optional markers for ranged attacks are hidden.",
                        ),
                        Field.Toggle(
                            serverSetting(
                                ServerSettings::allowHideDamageSourceFromLogs,
                            ) { copy(allowHideDamageSourceFromLogs = it) },
                            label = "Hide damage source in tribe logs",
                            hint = "If enabled, the source of damage is hidden in tribe logs.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::showFloatingDamageText) { copy(showFloatingDamageText = it) },
                            label = "Floating damage text",
                            hint = "If enabled, damage numbers float above the target.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::serverForceNoHud) { copy(serverForceNoHud = it) },
                            label = "Force no HUD",
                            hint = "If enabled, the HUD is hidden for every player.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::preventSpawnAnimations) { copy(preventSpawnAnimations = it) },
                            label = "Prevent spawn animations",
                            hint = "If enabled, spawn animations are skipped.",
                        ),
                    ),
            ),
            SettingSection(
                id = "chat_and_hud_sec_3",
                header = "Gamma",
                fields =
                    listOf(
                        Field.Toggle(
                            serverSetting(ServerSettings::disablePvEGamma) { copy(disablePvEGamma = it) },
                            label = "Disable gamma in PvE",
                            hint = "If enabled, the gamma console command is blocked in PvE mode.",
                        ),
                        Field.Toggle(
                            serverSetting(ServerSettings::enablePvPGamma) { copy(enablePvPGamma = it) },
                            label = "Allow gamma in PvP",
                            hint = "If enabled, players can change gamma in PvP mode.",
                        ),
                    ),
            ),
            SettingSection(
                id = "chat_and_hud_sec_4",
                header = "Photo mode",
                fields =
                    listOf(
                        Field.Toggle(
                            gameSetting(ShooterGameMode::disablePhotoMode) { copy(disablePhotoMode = it) },
                            label = "Disable photo mode",
                            hint = "If enabled, photo mode is disabled on the server.",
                        ),
                        Field.IntSlider(
                            gameSetting(ShooterGameMode::photoModeRangeLimit) { copy(photoModeRangeLimit = it) },
                            label = "Photo mode range limit",
                            hint =
                                "Maximum distance between the photo-mode camera and " +
                                    "the player, in Unreal units. Default is 3000.",
                            min = 0,
                            max = 10000,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
        ),
    )
