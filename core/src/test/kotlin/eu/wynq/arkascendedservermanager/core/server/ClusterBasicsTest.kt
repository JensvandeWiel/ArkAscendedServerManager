@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.server

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.allowingTransfers
import eu.wynq.arkascendedservermanager.appapi.ini.blocksTransfers
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.server.portClashes
import eu.wynq.arkascendedservermanager.appapi.server.tokenizeStartupString
import eu.wynq.arkascendedservermanager.appapi.server.withFreePorts
import eu.wynq.arkascendedservermanager.core.db.DatabaseBackup
import java.nio.file.Files
import java.time.LocalDateTime
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ClusterBasicsTest {
    private fun server(
        name: String,
        administration: Administration,
    ) = Server(
        id = Uuid.random(),
        profileName = name,
        installationLocation = "C:\\Ark\\$name",
        settings = Settings(administration = administration),
        gameUserSettings = GameUserSettings(),
        game = Game(),
    )

    @Test
    fun `new servers allow transfers`() {
        assertFalse(GameUserSettings.createForNewServer("a").serverSettings.blocksTransfers)
        val blocked = GameUserSettings().serverSettings.copy(preventUploadDinos = true)
        assertTrue(blocked.blocksTransfers)
        assertFalse(blocked.allowingTransfers().blocksTransfers)
    }

    @Test
    fun `a new server gets ports nobody uses, including the neighbour of a game port`() {
        val first = Administration()
        val second = Administration().withFreePorts(listOf(first))

        assertEquals(7779, second.serverPort)
        assertEquals(27016, second.queryPort)
        assertEquals(27021, second.rconPort)
        assertEquals(emptyList(), portClashes(listOf(server("a", first), server("b", second))))
    }

    @Test
    fun `reports ports that two servers want`() {
        val clashes = portClashes(listOf(server("a", Administration()), server("b", Administration())))

        assertEquals(listOf(7777, 7778, 27015, 27020), clashes.map { it.port })
        assertEquals(listOf("a", "b"), clashes.first().servers.map { it.profileName })
    }

    @Test
    fun `a cluster folder with a space survives the launch line`() {
        val administration = Administration(clusterId = "mine", clusterDirOverride = "C:\\Ark Data")
        val line = administration.toStartupScriptArguments().joinToString(" ")

        assertTrue("""-ClusterDirOverride="C:\Ark Data"""" in line)
        assertTrue("-ClusterDirOverride=C:\\Ark Data" in tokenizeStartupString(line))
    }

    @Test
    fun `keeps the last five database backups`() {
        val directory = Files.createTempDirectory("aasm-backup")
        val database = directory.resolve("app.db.mv.db")
        assertNull(DatabaseBackup.backup(database))
        database.writeText("data")

        repeat(7) { DatabaseBackup.backup(database, now = LocalDateTime.of(2027, 1, 1, 0, 0, it)) }

        val kept =
            directory
                .resolve("backups")
                .listDirectoryEntries()
                .map { it.fileName.toString() }
                .sorted()
        assertEquals(5, kept.size)
        assertTrue(kept.first().startsWith("20270101-000002"))
        directory.toFile().deleteRecursively()
    }
}
