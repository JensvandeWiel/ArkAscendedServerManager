@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.access.set
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.RconService
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.db.repositories.AccessStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class AccessSyncTest {
    private class Repository : AccessStore {
        override fun getEntries() = Result.success(emptyList<AccessEntry>())

        override fun put(entry: AccessEntry) = Result.success(Unit)

        override fun remove(
            kind: AccessKind,
            eosId: String,
            clusterId: String?,
        ) = Result.success(Unit)
    }

    private class Rcon : RconService {
        val sent = mutableListOf<String>()

        override suspend fun execute(
            server: Server,
            command: String,
        ): Result<String> {
            sent += command
            return Result.success("")
        }

        override fun disconnect(serverId: Uuid) = Unit

        override fun shutdown() = Unit
    }

    @Test
    fun `a ban made while a server is stopped reaches it when it runs, and is lifted the same way`() =
        runBlocking {
            val install = Files.createTempDirectory("aasm-sync")
            val server =
                Server(
                    id = Uuid.random(),
                    profileName = "a",
                    installationLocation = install.toString(),
                    settings = Settings(),
                    gameUserSettings = GameUserSettings(),
                    game = Game(),
                )
            val rcon = Rcon()
            var running = false
            val scope = CoroutineScope(Job().apply { cancel() })
            val lists = AccessListsImpl(scope, Repository(), rcon, { listOf(server) }, { running })

            lists.put(AccessEntry(AccessKind.BAN, "0002abcd", "x"))
            lists.sync(server)
            assertEquals(emptyList(), rcon.sent)

            running = true
            lists.sync(server)
            lists.sync(server)
            assertEquals(listOf("BanPlayer 0002abcd"), rcon.sent)

            lists.set(AccessKind.BAN, "0002abcd", "x", clusterId = null, listed = false)
            lists.sync(server)
            assertEquals(listOf("BanPlayer 0002abcd", "UnbanPlayer 0002abcd"), rcon.sent)
            install.toFile().deleteRecursively()
            Unit
        }
}
