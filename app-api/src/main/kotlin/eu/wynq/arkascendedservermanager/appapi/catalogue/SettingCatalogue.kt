package eu.wynq.arkascendedservermanager.appapi.catalogue

import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.adminAndSecuritySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.advancedAndLaunchSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.chatAndHudSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.dinoSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.environmentSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.generalSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.managementSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.playerSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.rulesSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.structuresAndItemsSettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.pages.transferSettings

/** Every setting the manager builds a page for, in the order of the pages. */
val settingCatalogue: List<CategorySettings> =
    listOf(
        generalSettings,
        transferSettings,
        managementSettings,
        environmentSettings,
        rulesSettings,
        playerSettings,
        dinoSettings,
        structuresAndItemsSettings,
        adminAndSecuritySettings,
        advancedAndLaunchSettings,
        chatAndHudSettings,
    )
