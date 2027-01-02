@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db

import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.rcon.KnownPlayer
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import eu.wynq.arkascendedservermanager.core.db.repositories.ClustersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.PlayersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.ServersRepository
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsRepository
import eu.wynq.arkascendedservermanager.core.files.getGusFromInstall
import eu.wynq.arkascendedservermanager.core.support.Constants
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class DatabaseRepositoriesTest {
    private lateinit var tempDir: Path
    private lateinit var db: Database

    @BeforeTest
    fun setUp() {
        tempDir = Files.createTempDirectory("aasm-db-test")
        val dbUrl = "jdbc:h2:mem:aasm_test_${Uuid.random()};DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
        Flyway
            .configure()
            .dataSource(dbUrl, DatabaseHelper.USER, DatabaseHelper.PASSWORD)
            .locations("classpath:db/migrations")
            .load()
            .migrate()
        db = Database.connect(dbUrl, DatabaseHelper.DRIVER, DatabaseHelper.USER, DatabaseHelper.PASSWORD)
        SettingsRepository.createDefaultSettings().getOrThrow()
    }

    @AfterTest
    fun tearDown() {
        TransactionManager.closeAndUnregister(db)
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `importing a server adopts its cluster id, and a new cluster uses its own id`() {
        val install = tempDir.resolve("imported")
        val script = install.resolve(Constants.STARTUP_SCRIPT_PATH)
        script.parent.createDirectories()
        script.writeText("""start "a" "C:\x\ArkAscendedServer.exe" TheIsland_WP?Port=7777 -clusterid=mine""")

        val imported = ServersRepository.importServer(install.toString()).getOrThrow()
        val cluster = ClustersRepository.getClusters().getOrThrow().single()
        val created = ClustersRepository.createCluster().getOrThrow()

        assertEquals("mine", cluster.gameId)
        assertEquals(cluster.id, imported.cluster?.id)
        assertEquals(null, imported.settings.administration.clusterId)
        assertEquals(created.id.toString(), created.gameId)
    }

    @Test
    fun `players repository keeps what is known and updates it`() {
        val player = KnownPlayer("0002a1b2", "Helena", playerId = 42)
        PlayersRepository.save(listOf(player)).getOrThrow()
        PlayersRepository.save(listOf(player.copy(banned = true, lastSeenMillis = 5))).getOrThrow()

        assertEquals(
            listOf(player.copy(banned = true, lastSeenMillis = 5)),
            PlayersRepository.getPlayers().getOrThrow(),
        )
    }

    @Test
    fun `settings repository persists both data path and steamcmd path`() {
        val customDataPath = tempDir.resolve("data").toString()
        val customSteamCmdPath = tempDir.resolve("steamcmd").toString()

        SettingsRepository
            .saveSettings(
                Settings(dataPath = customDataPath, steamcmdPath = customSteamCmdPath),
            ).getOrThrow()

        val loaded = SettingsRepository.getSettings().getOrThrow()
        assertEquals(customDataPath, loaded.dataPath)
        assertEquals(customSteamCmdPath, loaded.steamcmdPath)
        assertEquals(customDataPath, SettingsRepository.getDataPath().getOrThrow())
    }

    @Test
    fun `clusters repository loads servers relation and blocks deleting non-empty cluster`() {
        val cluster = ClustersRepository.createCluster().getOrThrow()
        val loadedEmpty = ClustersRepository.getCluster(cluster.id).getOrThrow()
        assertEquals(cluster.id, loadedEmpty.id)
        assertTrue(loadedEmpty.servers.isEmpty())

        val renamed = cluster.copy(name = "Renamed Cluster")
        ClustersRepository.saveCluster(renamed).getOrThrow()
        assertEquals("Renamed Cluster", ClustersRepository.getCluster(cluster.id).getOrThrow().name)

        SettingsRepository
            .saveSettings(
                Settings(dataPath = tempDir.toString(), steamcmdPath = tempDir.resolve("steamcmd").toString()),
            ).getOrThrow()
        val server = ServersRepository.createServer().getOrThrow()
        ServersRepository.saveServer(server.copy(cluster = renamed)).getOrThrow()

        val withServers = ClustersRepository.getCluster(cluster.id).getOrThrow()
        assertEquals(1, withServers.servers.size)
        assertEquals(server.id, withServers.servers.single().id)

        val listed = ClustersRepository.getClusters().getOrThrow()
        assertEquals(1, listed.single { it.id == cluster.id }.servers.size)

        val deleteResult = ClustersRepository.deleteCluster(withServers)
        assertTrue(deleteResult.isFailure)

        ServersRepository.deleteServer(server).getOrThrow()
        assertTrue(ClustersRepository.deleteCluster(ClustersRepository.getCluster(cluster.id).getOrThrow()).isSuccess)
    }

    @Test
    fun `getCluster and getServer return failure instead of throwing NPE for missing id`() {
        assertTrue(ClustersRepository.getCluster(Uuid.random()).isFailure)
        assertTrue(ServersRepository.getServer(Uuid.random()).isFailure)
    }

    @Test
    fun `importServer rejects missing path without inserting row`() {
        val missing = tempDir.resolve("does-not-exist").toString()
        assertTrue(ServersRepository.importServer(missing).isFailure)
        assertTrue(ServersRepository.getServers().getOrThrow().isEmpty())
    }

    @Test
    fun `importServer imports existing directory and detects asa api startup script`() {
        val serverDir = tempDir.resolve("imported-server").createDirectories()
        val scriptPath = serverDir.resolve(Constants.STARTUP_SCRIPT_PATH)
        scriptPath.parent.createDirectories()
        scriptPath.writeText("start \"Test\" \"C:\\Ark\\Overseer.exe\" TheIsland_WP?Port=7777 -log")

        val imported = ServersRepository.importServer(serverDir.toString()).getOrThrow()
        assertEquals("imported-server", imported.profileName)
        assertTrue(imported.asaApi)
        assertEquals(7777, imported.settings.administration.serverPort)
        assertTrue(serverDir.resolve(Constants.GAME_USER_SETTINGS_PATH).toFile().exists())
        assertTrue(serverDir.resolve(Constants.GAME_PATH).toFile().exists())
    }

    @Test
    fun `getServers syncs disk INI changes outside transaction and persists updates`() {
        SettingsRepository
            .saveSettings(
                Settings(dataPath = tempDir.toString(), steamcmdPath = tempDir.resolve("steamcmd").toString()),
            ).getOrThrow()
        val chosen =
            NewServer(
                name = "Chosen",
                map = "Ragnarok_WP",
                installationLocation = Files.createTempDirectory("aasm-new").toString(),
            )
        val named = ServersRepository.createServer(chosen).getOrThrow()
        assertEquals(chosen.name, named.profileName)
        assertEquals(chosen.map, named.settings.administration.map)
        assertEquals(chosen.installationLocation, named.installationLocation)
        ServersRepository.deleteServer(named).getOrThrow()

        val created = ServersRepository.createServer().getOrThrow()

        val gusPath = Path.of(created.installationLocation, Constants.GAME_USER_SETTINGS_PATH)
        val updatedText =
            gusPath.toFile().readText().replace(
                Regex("(?m)^SessionName=.*$"),
                "SessionName=Synced Session Name",
            )
        gusPath.writeText(updatedText)

        val servers = ServersRepository.getServers().getOrThrow()
        assertEquals(1, servers.size)
        assertEquals(
            "Synced Session Name",
            servers
                .single()
                .gameUserSettings.sessionSettings.sessionName,
        )

        val reloaded = ServersRepository.getServer(created.id).getOrThrow()
        assertEquals("Synced Session Name", reloaded.gameUserSettings.sessionSettings.sessionName)
    }

    @Test
    fun `one corrupt INI does not hide the other servers`() {
        SettingsRepository
            .saveSettings(
                Settings(dataPath = tempDir.toString(), steamcmdPath = tempDir.resolve("steamcmd").toString()),
            ).getOrThrow()
        val broken = ServersRepository.createServer().getOrThrow()
        val healthy = ServersRepository.createServer().getOrThrow()
        val gusPath = Path.of(broken.installationLocation, Constants.GAME_USER_SETTINGS_PATH)
        // A directory in place of the INI file makes reading it fail.
        Files.delete(gusPath)
        Files.createDirectory(gusPath)

        val servers = ServersRepository.getServers().getOrThrow()

        assertEquals(setOf(broken.id, healthy.id), servers.map { it.id }.toSet())
        assertTrue(broken.getGusFromInstall().isFailure)
        assertTrue(gusPath.toFile().isDirectory)
    }

    @Test
    fun `importServer ignores Overseer in names and folders when detecting asa api`() {
        val serverDir = tempDir.resolve("Overseer AsaApiLoader").createDirectories()
        val scriptPath = serverDir.resolve(Constants.STARTUP_SCRIPT_PATH)
        scriptPath.parent.createDirectories()
        scriptPath.writeText(
            """start "Overseer (Managed)" "C:\Overseer\ArkAscendedServer.exe" TheIsland_WP?Port=7777""",
        )

        assertFalse(ServersRepository.importServer(serverDir.toString()).getOrThrow().asaApi)
    }

    @Test
    fun `saveServer writes the launch script, and changes nothing when it cannot`() {
        val created = ServersRepository.createServer().getOrThrow()
        val script = File(created.installationLocation, Constants.STARTUP_SCRIPT_PATH)
        val renamed = created.copy(profileName = "Renamed")

        ServersRepository.saveServer(renamed).getOrThrow()
        assertTrue("Renamed" in script.readText())

        script.delete()
        script.mkdirs()
        assertTrue(ServersRepository.saveServer(created.copy(profileName = "Again")).isFailure)
        assertEquals("Renamed", ServersRepository.getServer(created.id).getOrThrow().profileName)
    }

    @Test
    fun `what all servers share is stored, and saving the paths keeps it`() {
        val shared = SharedSettings(setOf("a"), ServersRepository.createServer().getOrThrow())

        SettingsRepository.saveShared(shared).getOrThrow()
        SettingsRepository.saveSettings(Settings(dataPath = "D:\\aasm")).getOrThrow()

        assertEquals(shared.keys, SettingsRepository.getShared().getOrThrow()?.keys)
    }

    @Test
    fun `cloneServer duplicates profile with incremented ports`() {
        SettingsRepository
            .saveSettings(
                Settings(dataPath = tempDir.toString(), steamcmdPath = tempDir.resolve("steamcmd").toString()),
            ).getOrThrow()
        val original = ServersRepository.createServer().getOrThrow()
        val cloned = ServersRepository.cloneServer(original).getOrThrow()

        assertEquals("${original.profileName} - Clone", cloned.profileName)
        assertEquals(original.settings.administration.serverPort + 2, cloned.settings.administration.serverPort)
        assertEquals(original.settings.administration.queryPort + 1, cloned.settings.administration.queryPort)
        assertEquals(original.settings.administration.rconPort + 1, cloned.settings.administration.rconPort)
        assertFalse(cloned.id == original.id)
    }
}
