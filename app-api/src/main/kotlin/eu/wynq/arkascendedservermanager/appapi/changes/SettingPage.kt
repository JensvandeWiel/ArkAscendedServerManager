package eu.wynq.arkascendedservermanager.appapi.changes

import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory

/** The page of a server's settings where a value is edited. */
enum class SettingPage {
    GENERAL,
    ADMIN_AND_SECURITY,
    MAP_AND_MODS,
    TRANSFERS,
    ENVIRONMENT,
    RULES,
    PLAYER,
    DINO_SETTINGS,
    STRUCTURES_AND_ITEMS,
    CHAT_AND_HUD,
    ADVANCED_AND_LAUNCH,
    TABLES,
    CONFIG_EDITOR,
    ;

    companion object {
        /** Management is shown on the general page; every other category is a page of its own. */
        fun of(category: SettingCategory): SettingPage =
            if (category == SettingCategory.MANAGEMENT) GENERAL else valueOf(category.name)
    }
}
