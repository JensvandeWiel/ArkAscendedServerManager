package eu.wynq.arkascendedservermanager.appapi.catalogue.pages

import eu.wynq.arkascendedservermanager.appapi.catalogue.CategorySettings
import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingCategory
import eu.wynq.arkascendedservermanager.appapi.catalogue.SettingSection
import eu.wynq.arkascendedservermanager.appapi.catalogue.administrationSetting
import eu.wynq.arkascendedservermanager.appapi.server.Administration

internal val managementSettings =
    CategorySettings(
        SettingCategory.MANAGEMENT,
        listOf(
            SettingSection(
                id = "management_sec_0",
                header = "Automatic management",
                fields =
                    listOf(
                        Field.Toggle(
                            administrationSetting(Administration::restartAfterCrash) { copy(restartAfterCrash = it) },
                            label = "Restart after crash",
                            hint =
                                "Automatically restart the server if it crashes, this " +
                                    "is done within 5 seconds of the server crashing.",
                        ),
                        Field.Toggle(
                            administrationSetting(
                                Administration::sendServerUpdatesToDiscord,
                            ) { copy(sendServerUpdatesToDiscord = it) },
                            label = "Discord webhook",
                            hint =
                                "Setups a webhook to send server power state updates " +
                                    "to a discord channel.",
                        ),
                        Field.Text(
                            administrationSetting(
                                Administration::sendServerUpdatesWebhookUrl,
                            ) { copy(sendServerUpdatesWebhookUrl = it) },
                            label = "Webhook URL",
                            hint = "The URL of the webhook to send server updates to.",
                            enabledWhen = { it.settings.administration.sendServerUpdatesToDiscord },
                        ),
                    ),
            ),
            SettingSection(
                id = "management_events",
                fields =
                    listOf(
                        Field.PowerEvents(
                            administrationSetting(
                                Administration::sendServerUpdatesEvents,
                            ) { copy(sendServerUpdatesEvents = it) },
                            label = """Send "%1${'$'}s" updates""",
                            hint =
                                "Whether to send an update when the server changes to " +
                                    """"%1${'$'}s" state.""",
                            enabledWhen = { it.settings.administration.sendServerUpdatesToDiscord },
                        ),
                    ),
            ),
        ),
    )
