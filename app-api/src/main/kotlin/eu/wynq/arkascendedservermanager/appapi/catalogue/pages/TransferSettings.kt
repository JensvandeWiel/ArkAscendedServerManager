package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.optionSetting
import eu.wynq.arkascendedservermanager.appapi.catalogue.serverSetting
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.server.Options

internal val transferSettings =
    CategorySettings(
        SettingCategory.TRANSFERS,
        listOf(
            SettingSection(
                id = "tribute",
                header = "Cluster Tribute Options",
                fields =
                    listOf(
                        Field.Toggle(
                            optionSetting(Options::noTransferFromFiltering) { copy(noTransferFromFiltering = it) },
                            label = "No Transfer From Filtering",
                            hint =
                                "Prevents ARK Data usage between single player and " +
                                    "servers that do not have a cluster ID. Even with a " +
                                    "cluster ID set, keep this enabled to fully disable code " +
                                    "paths that allow it.",
                        ),
                        Field.IntSlider(
                            serverSetting(ServerSettings::maxTributeDinos) { copy(maxTributeDinos = it) },
                            label = "Max Tribute Dino Uploads",
                            hint =
                                "Limits number of dinosaurs that can be uploaded in a " +
                                    "tribute. Default is 20. Range is 20-100.",
                            min = 20,
                            max = 100,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.IntSlider(
                            serverSetting(ServerSettings::maxTributeItems) { copy(maxTributeItems = it) },
                            label = "Max Tribute Item Uploads",
                            hint =
                                "Limits number of items that can be uploaded in a " +
                                    "tribute. Default is 50. Range is 50-100.",
                            min = 50,
                            max = 100,
                            manualInput = true,
                            outsideRange = true,
                        ),
                        Field.OptionalInt(
                            serverSetting(
                                ServerSettings::minimumDinoReuploadInterval,
                            ) { copy(minimumDinoReuploadInterval = it) },
                            label = "Minimum dino re-upload interval (seconds)",
                            hint =
                                "Cool-down between allowed creature re-uploads, in " +
                                    "seconds. 43200 is 12 hours (official servers). Leave " +
                                    "unchecked to use ARK's default.",
                            turnedOnAs = 0,
                            max = 86400,
                            manualInput = true,
                            outsideRange = true,
                        ),
                    ),
            ),
        ),
    )
