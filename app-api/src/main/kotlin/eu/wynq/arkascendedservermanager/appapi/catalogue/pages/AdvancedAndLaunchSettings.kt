package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.administrationSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.optionSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.sessionSetting
import eu.wynq.arkascendedservermanager.appapi.ini.SessionSettings
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options

internal val advancedAndLaunchSettings =
    CategorySettings(
        SettingCategory.ADVANCED_AND_LAUNCH,
        listOf(
            SettingSection(
                id = "advanced_and_launch_sec_0",
                header = "Logging",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::serverGameLog) { copy(serverGameLog = it) },
                            label = "Server game log",
                            hint = "Enables the server admin log (also used by RCON getgamelog).",
                        ),
                        Field.Toggle(
                            optionSetting(
                                Options::serverGameLogIncludeTribeLogs,
                            ) { copy(serverGameLogIncludeTribeLogs = it) },
                            label = "Include tribe logs",
                            hint = "Includes tribe logs in the server log and RCON output.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::serverRconOutputTribeLogs) { copy(serverRconOutputTribeLogs = it) },
                            label = "RCON tribe logs",
                            hint =
                                "Includes tribe logs in RCON output. Requires include " +
                                    "tribe logs.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::log) { copy(log = it) },
                            label = "Write ARK log file",
                            hint = "Adds -log so ARK writes its own log file.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_1",
                header = "Performance",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::noAi) { copy(noAi = it) },
                            label = "Disable creature AI",
                            hint =
                                "Adds -NoAI. Useful for very large saves or " +
                                    "diagnostics, not for normal play.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noSound) { copy(noSound = it) },
                            label = "Disable sound",
                            hint = "Adds -nosound to save a little CPU on the server.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::oneThread) { copy(oneThread = it) },
                            label = "Single thread",
                            hint = "Adds -onethread; disables multithreading.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noPerfThreads) { copy(noPerfThreads = it) },
                            label = "Disable performance threads",
                            hint = "Adds -noperfthreads.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::forceUsePerfThreads) { copy(forceUsePerfThreads = it) },
                            label = "Force performance threads",
                            hint = "Adds -forceuseperfthreads.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::disableInOneRangeScaling) { copy(disableInOneRangeScaling = it) },
                            label = "Disable replication range scaling",
                            hint = "Adds -disabledinonetrangescaling.",
                        ),
                        Field.Toggle(
                            optionSetting(
                                Options::alwaysTickDedicatedSkeletalMeshes,
                            ) { copy(alwaysTickDedicatedSkeletalMeshes = it) },
                            label = "Always tick skeletal meshes",
                            hint =
                                "Adds -AlwaysTickDedicatedSkeletalMeshes; costs CPU " +
                                    "but fixes idle-creature collisions.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::stasisKeepControllers) { copy(stasisKeepControllers = it) },
                            label = "Keep stasis controllers",
                            hint = "Adds -StasisKeepControllers; faster un-stasis, more memory.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_2",
                header = "Stability",
                fields =
                    listOf(
                        Field.UnsetSwitch(
                            administrationSetting(
                                Administration::gbUsageToForceRestart,
                            ) { copy(gbUsageToForceRestart = it) },
                            label = "Memory guard",
                            hint =
                                "Enables -GBUsageToForceRestart; saves and restarts " +
                                    "when RAM usage exceeds the limit.",
                            turnedOnAs = 35.0f,
                        ),
                        Field.UnsetSlider(
                            administrationSetting(
                                Administration::gbUsageToForceRestart,
                            ) { copy(gbUsageToForceRestart = it) },
                            label = "Memory limit (GB)",
                            hint =
                                "RAM limit for the memory guard. Default is 35 GB; 0 " +
                                    "disables it.",
                            turnedOnAs = 35.0f,
                            min = 0.0f,
                            max = 128.0f,
                            manualInput = true,
                            outsideRange = true,
                            enabledWhen = { it.settings.administration.gbUsageToForceRestart != null },
                        ),
                        Field.Toggle(
                            optionSetting(Options::noHangDetection) { copy(noHangDetection = it) },
                            label = "Disable hang detection",
                            hint =
                                "Adds -NoHangDetection; prevents shutdown when " +
                                    "startup takes longer than 45 minutes.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::preventHibernation) { copy(preventHibernation = it) },
                            label = "Prevent hibernation",
                            hint = "Adds -PreventHibernation.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_3",
                header = "Saves",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::useStore) { copy(useStore = it) },
                            label = "Use store save format",
                            hint =
                                "Adds -usestore; stores player/tribe profiles inside " +
                                    "the world save.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::convertToStore) { copy(convertToStore = it) },
                            label = "Convert to store",
                            hint =
                                "Adds -converttostore; converts existing profiles on " +
                                    "the next world save.",
                        ),
                        Field.OptionalInt(
                            administrationSetting(
                                Administration::maxNumOfSaveBackups,
                            ) { copy(maxNumOfSaveBackups = it) },
                            label = "Max save backups",
                            hint = "Adds -MaxNumOfSaveBackups. Default is 20; 0 keeps every backup.",
                            turnedOnAs = 20,
                            min = 0,
                            max = 100,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.Text(
                            administrationSetting(
                                Administration::altSaveDirectoryName,
                            ) { copy(altSaveDirectoryName = it) },
                            label = "Alternate save directory",
                            hint =
                                "Adds ?AltSaveDirectoryName=; useful for clusters. " +
                                    "ASA still uses savedir/mapname.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_4",
                header = "Dino spawning",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::noWildBabies) { copy(noWildBabies = it) },
                            label = "No wild babies",
                            hint = "Adds -NoWildBabies; stops wild baby creatures from spawning.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noDinosExceptForcedSpawn) { copy(noDinosExceptForcedSpawn = it) },
                            label = "No dinos except forced spawns",
                            hint = "Adds -NoDinosExceptForcedSpawn.",
                        ),
                        Field.Toggle(
                            optionSetting(
                                Options::noDinosExceptStreamingSpawn,
                            ) { copy(noDinosExceptStreamingSpawn = it) },
                            label = "No dinos except streaming spawns",
                            hint = "Adds -NoDinosExceptStreamingSpawn.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noDinosExceptManualSpawn) { copy(noDinosExceptManualSpawn = it) },
                            label = "No dinos except manual spawns",
                            hint = "Adds -NoDinosExceptManualSpawn.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::noDinosExceptWaterSpawn) { copy(noDinosExceptWaterSpawn = it) },
                            label = "No dinos except water spawns",
                            hint = "Adds -NoDinosExceptWaterSpawn.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_5",
                header = "Network",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::multiHome) { copy(multiHome = it) },
                            label = "Enable multihome",
                            hint = "Adds -MULTIHOME; also set the MultiHome IP below.",
                        ),
                        Field.Text(
                            sessionSetting(SessionSettings::multiHome) { copy(multiHome = it) },
                            label = "MultiHome IP",
                            hint = "IP address ARK binds to when multihome is enabled.",
                            enabledWhen = { it.settings.options.multiHome },
                        ),
                        Field.Text(
                            administrationSetting(Administration::serverIp) { copy(serverIp = it) },
                            label = "Server IP",
                            hint = "Adds -ServerIP=. Mostly used with multihome or hosting panels.",
                        ),
                        Field.Text(
                            administrationSetting(Administration::ip) { copy(ip = it) },
                            label = "ip flag",
                            hint = "Adds -ip=.",
                        ),
                        Field.Text(
                            administrationSetting(Administration::serverPlatform) { copy(serverPlatform = it) },
                            label = "Allowed platforms",
                            hint =
                                "Adds -ServerPlatform=. Values: PC, XSX, PS5, WINGDK, " +
                                    "ALL; combine with +.",
                        ),
                        Field.Toggle(
                            optionSetting(Options::nitradoQueryPort) { copy(nitradoQueryPort = it) },
                            label = "Nitrado query port",
                            hint = "Adds -NitradoQueryPort. Only relevant on Nitrado hosting.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_6",
                header = "Mods",
                fields =
                    listOf(
                        Field.IdList(
                            optionSetting(Options::passiveMods) { copy(passiveMods = it) },
                            label = "Passive mods (CurseForge IDs)",
                            hint =
                                "Comma-separated IDs for -passivemods; loads mod data " +
                                    "without enabling gameplay.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_7",
                header = "Notifications",
                fields =
                    listOf(
                        Field.Text(
                            administrationSetting(
                                Administration::customNotificationUrl,
                            ) { copy(customNotificationUrl = it) },
                            label = "Custom notification URL",
                            hint =
                                "Adds -CustomNotificationURL= for broadcast " +
                                    "notifications. HTTP/HTTPS only.",
                        ),
                    ),
            ),
            SettingSection(
                id = "advanced_and_launch_sec_8",
                header = "Extra",
                fields =
                    listOf(
                        Field.Text(
                            administrationSetting(Administration::extraArgs) { copy(extraArgs = it) },
                            label = "Extra launch arguments",
                            hint =
                                "Raw arguments appended to the launch line, e.g. " +
                                    "-SomeFlag=value. Use with care.",
                            multiline = true,
                        ),
                    ),
            ),
        ),
    )
