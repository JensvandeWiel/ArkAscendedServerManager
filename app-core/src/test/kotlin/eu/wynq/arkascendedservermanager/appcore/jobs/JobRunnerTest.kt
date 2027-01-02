@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.JobPhase
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.files.ZipBackup
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class JobRunnerTest {
    private val cluster = Cluster(Uuid.random(), "c", gameId = "mine")
    private val clusterId = cluster.id.toString()
    private val events = mutableListOf<String>()

    private fun server(
        name: String,
        installation: String = "C:\\Ark\\$name",
    ) = Server(
        id = Uuid.random(),
        profileName = name,
        installationLocation = installation,
        settings = Settings(),
        gameUserSettings = GameUserSettings(),
        game = Game(),
        cluster = cluster,
    )

    private inner class Power(
        private val startsAgain: Boolean,
    ) : PowerCoordinator {
        val states = mutableMapOf<Uuid, MutableStateFlow<PowerState>>()

        override fun getPowerState(server: Server) = states.getOrPut(server.id) { MutableStateFlow(PowerState.Running) }

        override fun startServer(server: Server) {
            events += "start ${server.profileName}"
            if (startsAgain) getPowerState(server).value = PowerState.Running
        }

        override fun stopServer(server: Server) {
            events += "stop ${server.profileName}"
            getPowerState(server).value = PowerState.Stopped
        }

        override fun killServer(server: Server) = Unit

        override fun removeServer(serverId: Uuid) = Unit

        override fun shutdown() = Unit
    }

    private inner class Rcon : RconService {
        override suspend fun execute(
            server: Server,
            command: String,
        ): Result<String> {
            events += "$command ${server.profileName}"
            return Result.success("")
        }

        override fun disconnect(serverId: Uuid) = Unit

        override fun shutdown() = Unit
    }

    private class Installs : InstallCoordinator {
        override fun getProgress(serverId: Uuid) = MutableStateFlow(InstallProgressSnapshot.Done)

        override fun startInstall(server: Server) = Unit
    }

    private val scopeOfCluster = Scope.Cluster(clusterId)

    private fun runner(
        scope: CoroutineScope,
        members: List<Server>,
        startsAgain: Boolean = true,
        backups: Path = Path.of("unused"),
    ) = JobRunner(
        appScope = scope,
        servers = JobServers({ members }, Power(startsAgain), Installs(), Rcon()),
        backupRoot = { backups },
        timing =
            JobTiming(
                stop = 1.seconds,
                start = 100.milliseconds,
                afterSave = 1.milliseconds,
                minute = 1.milliseconds,
            ),
    )

    private suspend fun JobRunner.finished() =
        withTimeout(5.seconds) { progress.first { it[scopeOfCluster]?.isBusy == false } }.getValue(scopeOfCluster)

    @Test
    fun `restarts one server at a time, after warning and saving`() =
        runBlocking {
            val scope = CoroutineScope(Job())
            val runner = runner(scope, listOf(server("a"), server("b")))

            runner.run(scopeOfCluster, listOf(Step.Restart(warningMinutes = 2)))

            assertEquals(JobPhase.DONE, runner.finished().phase)
            assertEquals(
                listOf(
                    "Broadcast Server restart in 2 min a",
                    "Broadcast Server restart in 2 min b",
                    "Broadcast Server restart in 1 min a",
                    "Broadcast Server restart in 1 min b",
                    "SaveWorld a",
                    "stop a",
                    "start a",
                    "SaveWorld b",
                    "stop b",
                    "start b",
                ),
                events,
            )
            scope.cancel()
        }

    @Test
    fun `leaves the other servers alone when one does not come back`() =
        runBlocking {
            val scope = CoroutineScope(Job())
            val runner = runner(scope, listOf(server("a"), server("b")), startsAgain = false)

            runner.run(scopeOfCluster, listOf(Step.Restart()))

            assertEquals(JobPhase.FAILED, runner.finished().phase)
            assertEquals(listOf("SaveWorld a", "stop a", "start a"), events)
            scope.cancel()
        }

    @Test
    fun `stops at the first step that fails, and reports it`() =
        runBlocking {
            val scope = CoroutineScope(Job())
            val runner = runner(scope, listOf(server("a")), startsAgain = false)
            var worked: Boolean? = null

            runner.run(scopeOfCluster, listOf(Step.Restart(), Step.Broadcast("done"))) { worked = it }

            assertEquals(JobPhase.FAILED, runner.finished().phase)
            assertEquals(listOf("SaveWorld a", "stop a", "start a"), events)
            withTimeout(5.seconds) { while (worked == null) delay(1.milliseconds) }
            assertEquals(false, worked)
            scope.cancel()
        }

    @Test
    fun `backs up each world and keeps the number asked for, besides those marked`() =
        runBlocking {
            val root = Files.createTempDirectory("aasm-maintenance")
            val member = world(root, "world")
            val folder = root.resolve("backups/servers/${member.id}")
            folder.createDirectories()
            val old = listOf("20200101-000000.zip", "20200102-000000.zip", "20190101-000000.keep.zip")
            old.forEach { folder.resolve(it).writeText("old") }
            val scope = CoroutineScope(Job())
            val runner = runner(scope, listOf(member), backups = root.resolve("backups"))

            runner.run(scopeOfCluster, listOf(Step.Backup(kept = 2)))

            assertEquals(JobPhase.DONE, runner.finished().phase)
            val kept = folder.listDirectoryEntries("*.zip").map { it.name }.sorted()
            assertEquals(3, kept.size)
            assertEquals(listOf("20190101-000000.keep.zip", "20200102-000000.zip"), kept.take(2))
            ZipFile(folder.resolve(kept.last()).toFile()).use { zip ->
                assertEquals(listOf("world/TheIsland_WP.ark"), zip.entries().toList().map { it.name })
            }
            assertEquals(0, ZipBackup.write(mapOf("none" to root.resolve("none")), root.resolve("x.zip")).files)
            scope.cancel()
            root.toFile().deleteRecursively()
            Unit
        }

    @Test
    fun `restores a world to a stopped server, and backs up the one it replaces`() =
        runBlocking {
            val root = Files.createTempDirectory("aasm-restore")
            val member = world(root, "before")
            val save = Path.of(member.installationLocation, "ShooterGame", "Saved", "SavedArks", "TheIsland_WP.ark")
            val scope = CoroutineScope(Job())
            val runner = runner(scope, listOf(member), backups = root.resolve("backups"))
            val backups = BackupFiles { root.resolve("backups") }
            val own = Scope.Server(member.id.toString())

            suspend fun run(vararg steps: Step): JobPhase {
                val done = CompletableDeferred<Boolean>()
                runner.run(own, steps.toList()) { done.complete(it) }
                return if (done.await()) JobPhase.DONE else JobPhase.FAILED
            }

            assertEquals(JobPhase.DONE, run(Step.Backup()))
            val first = backups.list(member).single()
            save.writeText("after")

            // The server is running.
            assertEquals(JobPhase.FAILED, run(Step.Restore(first.id)))
            assertEquals("after", save.readText())

            assertEquals(JobPhase.DONE, run(Step.Stop(), Step.Restore(first.id)))
            assertEquals("before", save.readText())
            val way = backups.list(member).single { it.beforeRestore }
            assertEquals(JobPhase.DONE, run(Step.Restore(way.id)))
            assertEquals("after", save.readText())

            scope.cancel()
            root.toFile().deleteRecursively()
            Unit
        }

    private fun world(
        root: Path,
        content: String,
    ): Server {
        val saves = root.resolve("a/ShooterGame/Saved/SavedArks")
        saves.createDirectories()
        saves.resolve("TheIsland_WP.ark").writeText(content)
        return server("a", root.resolve("a").toString())
    }
}
