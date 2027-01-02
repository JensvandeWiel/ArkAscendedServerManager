package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.administrationSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.messageSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.optionSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.serverSetting
import eu.wynq.arkascendedservermanager.appapi.ini.MessageOfTheDay
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.appapi.validation.cultures

internal val generalSettings =
    CategorySettings(
        SettingCategory.GENERAL,
        listOf(
            SettingSection(
                id = "server_options",
                header = "Server options",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::enableIdlePlayerKick) { copy(enableIdlePlayerKick = it) },
                            label = "Enable idle player kick",
                            hint =
                                "If enabled, idle players will be kicked from the server " +
                                    "after a specified amount of time.",
                        ),
                        Field.IntSlider(
                            serverSetting(ServerSettings::kickIdlePlayersPeriod) { copy(kickIdlePlayersPeriod = it) },
                            label = "Idle player kick time (seconds)",
                            hint =
                                "The amount of time (in seconds) after which idle " +
                                    "players will be kicked from the server. This option is " +
                                    "only relevant if idle player kick is enabled. (3600 " +
                                    "seconds is one hour)",
                            max = 7200,
                            manualInput = true,
                            outsideRange = true,
                            enabledWhen = { it.settings.options.enableIdlePlayerKick },
                        ),
                        Field.Toggle(
                            optionSetting(Options::useDynamicConfig) { copy(useDynamicConfig = it) },
                            label = "Use dynamic config",
                            hint = "Enables the use of the dynamic config",
                        ),
                        Field.Text(
                            serverSetting(ServerSettings::customDynamicConfigUrl) { copy(customDynamicConfigUrl = it) },
                            label = "Dynamic config URL",
                            hint = "URL for the dynamic config.",
                            enabledWhen = { it.settings.options.useDynamicConfig },
                        ),
                        Field.OptionalText(
                            serverSetting(ServerSettings::customLiveTuningUrl) { copy(customLiveTuningUrl = it) },
                            label = "Custom Live Tuning URL",
                            hint = "Direct link to the live tuning file.",
                            turnedOnAs = "https://cdn2.arkdedicated.com/asa/livetuningoverloads.json",
                        ),
                        Field.IntSlider(
                            administrationSetting(Administration::slots) { copy(slots = it) },
                            label = "Slots",
                            hint = "Sets the maximum number of players which can join this server.",
                            min = 1,
                            max = 250,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Choice(
                            administrationSetting(Administration::culture) { copy(culture = it) },
                            label = "Server Locale",
                            hint =
                                "Override the server locale. This does not affect the " +
                                    "client locale.",
                            options = cultures.toList(),
                        ),
                        Field.Toggle(
                            optionSetting(Options::noBattlEye) { copy(noBattlEye = it) },
                            label = "Disable BattlEye",
                            hint =
                                "Disable BattlEye on the server. This will also disable " +
                                    "BattlEye on the client.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::disableCustomCosmetics) { copy(disableCustomCosmetics = it) },
                            label = "Disable Custom Cosmetics",
                            hint =
                                "Disables the Custom Cosmetic system (allowing players " +
                                    "to use and display special mods that should only be " +
                                    "skins and will be downloaded automatically by the " +
                                    "connected clients).",
                        ),
                        Field.Toggle(
                            optionSetting(Options::forceRespawnDinos) { copy(forceRespawnDinos = it) },
                            label = "Force Respawn Dinos (On server launch)",
                            hint =
                                "Launch with this command to destroy all wild creatures " +
                                    "on server start-up. Note: this will only destroy wild " +
                                    "creatures that are not currently tamed.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noDinos) { copy(noDinos = it) },
                            label = "No Dinos",
                            hint =
                                "Prevents wild creatures from being spawned. Enabling " +
                                    "this option will make the following options unusable: " +
                                    "-NoDinosExceptForcedSpawn, " +
                                    "-NoDinosExceptStreamingSpawn, -NoDinosExceptManualSpawn " +
                                    "and -NoDinosExceptWaterSpawn.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::easterColors) { copy(easterColors = it) },
                            label = "Easter Colors",
                            hint = "Chance for Easter colors when creatures spawn.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::useEventColors) { copy(useEventColors = it) },
                            label = "Use event colors",
                            hint = "Enables event colors.",
                        ),
                        Field.Text(
                            administrationSetting(Administration::activeEvent) { copy(activeEvent = it) },
                            label = "Active Event",
                            hint =
                                "The active event used by the server. Leave blank to " +
                                    "disable it.",
                            trimmed = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "motd",
                header = "Message of the Day",
                fields =
                    listOf(
                        Field.PlainText(
                            messageSetting(MessageOfTheDay::message) { copy(message = it) },
                            label = "Message",
                            hint =
                                "This message will be shown to players as a welcome " +
                                    "message when they join the server.",
                            multiline = true,
                        ),
                        Field.IntSlider(
                            messageSetting(MessageOfTheDay::duration) { copy(duration = it) },
                            label = "Duration (seconds)",
                            hint = "Set how long the Message of the Day will be shown to players.",
                            max = 120,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
            SettingSection(
                id = "saves",
                header = "Saves",
                fields =
                    listOf(
                        Field.IntSlider(
                            serverSetting(ServerSettings::autoSavePeriodMinutes) { copy(autoSavePeriodMinutes = it) },
                            label = "Auto save period (minutes)",
                            hint =
                                "Set how often the server will automatically save the " +
                                    "game. Setting it to a very low value may impact " +
                                    "performance, setting this to 0 will cause constant " +
                                    "saving.",
                            max = 240,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
        ),
    )
