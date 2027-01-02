@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.jobs

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class TargetsTest {
    private val servers =
        List(3) {
            Server(
                id = Uuid.random(),
                profileName = "Server $it",
                installationLocation = "C:\\Ark",
                settings = Settings(),
                gameUserSettings = GameUserSettings(),
                game = Game(),
            )
        }
    private val ids = servers.map { it.id.toString() }
    private val first = Scope.Server(ids[0])

    @Test
    fun `picking servers gives the narrowest scope that says it`() {
        assertEquals(first, scopeFor(setOf(ids[0]), first, servers))
        assertEquals(Scope.Manager, scopeFor(ids.toSet(), first, servers))
        assertEquals(Scope.Manager, scopeFor(ids.toSet(), Scope.Manager, servers))
        assertEquals(Scope.Group(ids.take(2).toSet()), scopeFor(ids.take(2).toSet(), Scope.Manager, servers))
    }

    @Test
    fun `an automation for several servers is changed on their pages and on the one for all`() {
        val group = Automation("a", "a", Scope.Group(ids.take(2).toSet()), Trigger.Every(5))

        assertTrue(group.belongsOn(first, servers))
        assertTrue(group.belongsOn(Scope.Manager, servers))
        assertFalse(group.belongsOn(Scope.Server(ids[2]), servers))
        assertTrue(group.copy(scope = Scope.Manager).alsoRunsOn(first, servers))
    }
}
