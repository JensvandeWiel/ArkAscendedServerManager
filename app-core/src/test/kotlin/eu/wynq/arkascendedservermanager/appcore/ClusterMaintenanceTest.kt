@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.InstallCoordinator
import eu.wynq.arkascendedservermanager.appapi.InstallProgressSnapshot
import eu.wynq.arkascendedservermanager.appapi.PowerCoordinator
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.cluster.ClusterSchedule
import eu.wynq.arkascendedservermanager.appapi.cluster.MaintenanceStep
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.db.repositories.ScheduleStore
import eu.wynq.arkascendedservermanager.core.files.ZipBackup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ClusterMaintenanceTest {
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

    private class Schedules : ScheduleStore {
        var stored = ClusterSchedule(backupsKept = 2)

        override fun get(clusterId: Uuid) = Result.success(stored)

        override fun save(
            clusterId: Uuid,
            schedule: ClusterSchedule,
        ): Result<Unit> {
            stored = schedule
            return Result.success(Unit)
        }
    }

    private fun maintenance(
        scope: CoroutineScope,
        members: List<Server>,
        startsAgain: Boolean = true,
        backups: Path = Path.of("unused"),
    ) = ClusterMaintenanceImpl(
        appScope = scope,
        servers = MaintenanceServers({ members }, Power(startsAgain), Installs(), Rcon()),
        schedules = Schedules(),
        backupRoot = { backups },
        timing =
            MaintenanceTiming(
                stop = 1.seconds,
                start = 100.milliseconds,
                afterSave = 1.milliseconds,
                minute = 1.milliseconds,
            ),
    )

    private suspend fun ClusterMaintenanceImpl.finished() =
        withTimeout(5.seconds) { progress.first { it[clusterId]?.isBusy == false } }.getValue(clusterId)

    @Test
    fun `restarts one server at a time, after warning and saving`() =
        runBlocking {
            val scope = CoroutineScope(Job())
            val maintenance = maintenance(scope, listOf(server("a"), server("b")))

            maintenance.restart(clusterId, update = false, warningMinutes = 2)

            assertEquals(MaintenanceStep.DONE, maintenance.finished().step)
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
            val maintenance = maintenance(scope, listOf(server("a"), server("b")), startsAgain = false)

            maintenance.restart(clusterId, update = false, warningMinutes = 0)

            assertEquals(MaintenanceStep.FAILED, maintenance.finished().step)
            assertEquals(listOf("SaveWorld a", "stop a", "start a"), events)
            scope.cancel()
        }

    @Test
    fun `backs up the worlds and keeps the number asked for`() =
        runBlocking {
            val root = Files.createTempDirectory("aasm-maintenance")
            val saves = root.resolve("a/ShooterGame/Saved/SavedArks")
            saves.createDirectories()
            saves.resolve("TheIsland_WP.ark").writeText("world")
            val scope = CoroutineScope(Job())
            val folder = root.resolve("backups/$clusterId")
            folder.createDirectories()
            listOf("20200101-000000.zip", "20200102-000000.zip").forEach { folder.resolve(it).writeText("old") }
            val members = listOf(server("a", root.resolve("a").toString()))
            val maintenance = maintenance(scope, members, backups = root.resolve("backups"))

            maintenance.backupNow(clusterId)

            assertEquals(MaintenanceStep.DONE, maintenance.finished().step)
            val kept = folder.listDirectoryEntries("*.zip").sorted()
            assertEquals(2, kept.size)
            ZipFile(kept.last().toFile()).use { zip ->
                assertEquals(listOf("a/TheIsland_WP.ark"), zip.entries().toList().map { it.name })
            }
            assertEquals(0, ZipBackup.write(mapOf("none" to root.resolve("none")), root.resolve("x.zip")).files)
            scope.cancel()
            root.toFile().deleteRecursively()
            Unit
        }
}
