@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.server

import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterFacts
import eu.wynq.arkascendedservermanager.appapi.cluster.IssueKind
import eu.wynq.arkascendedservermanager.appapi.cluster.clusterHealth
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.model.isValidGameClusterId
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.server.withFreePorts
import eu.wynq.arkascendedservermanager.core.files.makeStartupScriptString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ClusterHealthTest {
    private val cluster = Cluster(Uuid.random(), "c", gameId = "mine", directory = "C:\\Shared")

    private fun server(
        name: String,
        administration: Administration = Administration(),
    ) = Server(
        id = Uuid.random(),
        profileName = name,
        installationLocation = "C:\\Ark\\$name",
        settings = Settings(administration = administration),
        gameUserSettings = GameUserSettings.createForNewServer(name),
        game = Game(),
        cluster = cluster,
    )

    @Test
    fun `a member is launched with the cluster's id and folder`() {
        val stale = Administration(clusterId = "old", clusterDirOverride = "C:\\Old")
        val script = server("a", stale).makeStartupScriptString()

        assertTrue("-clusterid=mine" in script)
        assertTrue("-ClusterDirOverride=C:\\Shared" in script)
        assertFalse("old" in script)
    }

    @Test
    fun `finds nothing in a healthy cluster`() {
        val first = server("a")
        val second = server("b", Administration().withFreePorts(listOf(first.settings.administration)))

        assertEquals(emptyList(), clusterHealth(listOf(first, second), listOf(first, second)))
    }

    @Test
    fun `finds clashes, differing mods and what was read from disk`() {
        val first = server("a")
        val second =
            server("b").let {
                val ini = it.gameUserSettings
                val modded = ini.serverSettings.copy(activeMods = listOf(1))
                it.copy(gameUserSettings = ini.copy(serverSettings = modded))
            }
        val facts =
            ClusterFacts(
                folderExists = false,
                outdatedScripts = setOf(first.id),
                versions = mapOf(first.id to "1.0", second.id to "2.0"),
            )

        val kinds = clusterHealth(listOf(first, second), listOf(first, second), facts).map { it.kind }

        assertEquals(
            listOf(
                IssueKind.PORT_CLASH,
                IssueKind.FOLDER_MISSING,
                IssueKind.SCRIPT_OUTDATED,
                IssueKind.MODS_DIFFER,
                IssueKind.VERSIONS_DIFFER,
            ),
            kinds,
        )
    }

    @Test
    fun `refuses ids that would break the launch line`() {
        assertTrue(isValidGameClusterId("my-cluster_1"))
        assertFalse(isValidGameClusterId("my cluster"))
        assertFalse(isValidGameClusterId("a?b"))
    }
}
