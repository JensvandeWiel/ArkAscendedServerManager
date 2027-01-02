@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.validation

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.appapi.ini.tables.ClassMultiplier
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ValidationTest {
    private val server =
        Server(
            id = Uuid.NIL,
            profileName = "Valid",
            installationLocation = "C:\\ark",
            settings = Settings(Administration(adminPassword = "admin")),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private fun Server.with(administration: Administration) = copy(settings = Settings(administration))

    private fun Server.with(settings: ServerSettings) =
        copy(gameUserSettings = GameUserSettings(serverSettings = settings))

    private fun Server.found() = issues().map { it.property.name to it.severity }

    @Test
    fun `the defaults break no rule`() = assertEquals(emptyList(), server.found())

    @Test
    fun `what stops a server from starting is an error`() {
        val broken =
            server.with(
                Administration(serverPort = 65_535, adminPassword = "", slots = 0, activeEvent = "Two Words"),
            )

        assertEquals(
            listOf("serverPort", "adminPassword", "slots", "activeEvent").map { it to Severity.ERROR },
            broken.found(),
        )
    }

    @Test
    fun `values outside the documented range are warnings`() {
        assertEquals(
            listOf("culture" to Severity.WARNING),
            server.with(Administration(adminPassword = "admin", culture = "xx")).found(),
        )
        assertEquals(
            listOf("maxTributeDinos", "autoSavePeriodMinutes", "banListUrl").map { it to Severity.WARNING },
            server.with(ServerSettings(maxTributeDinos = 10, autoSavePeriodMinutes = -1, banListUrl = "nope")).found(),
        )
    }

    @Test
    fun `a table row without a name is an error and a repeated one a warning`() {
        fun multipliers(vararg names: String) =
            server.copy(
                game =
                    Game(
                        shooterGameMode =
                            ShooterGameMode(dinoClassDamageMultipliers = names.map { ClassMultiplier(it, 1f) }),
                    ),
            )

        assertEquals(listOf("dinoClassDamageMultipliers" to Severity.ERROR), multipliers("").found())
        assertEquals(listOf("dinoClassDamageMultipliers" to Severity.WARNING), multipliers("Rex", "rex").found())
    }
}
