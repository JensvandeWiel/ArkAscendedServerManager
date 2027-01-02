@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.core.db.repositories.ServerStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ServersServiceTest {
    private fun fakeServer(name: String = "Island") =
        Server(
            id = Uuid.random(),
            profileName = name,
            installationLocation = "C:\\Ark\\$name",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    private class FakeServerRepo : ServerStore {
        val items = mutableListOf<Server>()
        var failWith: Throwable? = null

        override fun getServers(): Result<List<Server>> =
            failWith?.let { Result.failure(it) } ?: Result.success(items.toList())

        override fun createServer(new: NewServer): Result<Server> =
            failWith?.let { Result.failure(it) } ?: Result.success(
                Server(Uuid.random(), "Created", "C:\\Ark\\Created", false, Settings(), GameUserSettings(), Game())
                    .also { items.add(it) },
            )

        override fun importServer(path: String): Result<Server> =
            failWith?.let { Result.failure(it) } ?: Result.success(
                Server(Uuid.random(), "Imported", path, false, Settings(), GameUserSettings(), Game())
                    .also { items.add(it) },
            )

        override fun saveServer(server: Server): Result<Unit> =
            failWith?.let { Result.failure(it) } ?: Result.success(Unit).also {
                val idx = items.indexOfFirst { it.id == server.id }
                if (idx >= 0) items[idx] = server else items.add(server)
            }

        override fun deleteServer(server: Server): Result<Unit> =
            failWith?.let { Result.failure(it) } ?: Result.success(Unit).also {
                items.removeAll { it.id == server.id }
            }

        override fun cloneServer(server: Server): Result<Server> =
            failWith?.let { Result.failure(it) } ?: Result.success(
                server
                    .copy(id = Uuid.random(), profileName = "${server.profileName} - Clone")
                    .also { items.add(it) },
            )
    }

    @Test
    fun `delete update and clone surface failures and emit events`() =
        runBlocking {
            val repo = FakeServerRepo()
            val server = fakeServer()
            repo.items.add(server)
            val bus = DomainEventBus()
            val deletedIds = mutableListOf<Uuid>()
            val service = ServersServiceImpl(repo, bus, onServerDeleted = { deletedIds.add(it) })

            val events = mutableListOf<DomainEvent>()
            val collector =
                launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { bus.events.collect { events.add(it) } }

            repo.failWith = IllegalStateException("disk full")

            assertTrue(service.updateServer(server.copy(profileName = "New")).isFailure)
            assertEquals("disk full", service.error.value)
            assertEquals("Island", service.servers.value[server.id]?.profileName)

            assertTrue(service.cloneServer(server).isFailure)
            assertEquals("disk full", service.error.value)

            assertTrue(service.deleteServer(server).isFailure)
            assertEquals("disk full", service.error.value)
            assertTrue(service.servers.value.containsKey(server.id))
            assertTrue(deletedIds.isEmpty())

            repo.failWith = null
            assertTrue(service.deleteServer(server).isSuccess)
            assertNull(service.error.value)
            assertEquals(listOf(server.id), deletedIds)
            assertTrue(service.servers.value.isEmpty())

            kotlinx.coroutines.yield()
            collector.cancel()
            assertEquals(3, events.filterIsInstance<DomainEvent.ServerOperationFailed>().size)
        }

    @Test
    fun `create and import update state flow`() {
        val repo = FakeServerRepo()
        val service = ServersServiceImpl(repo, DomainEventBus())
        val created = service.createServer()
        val imported = service.importServer("C:\\Ark\\Imp").getOrThrow()

        assertEquals(2, service.servers.value.size)
        assertEquals(created?.id, service.getServer(created!!.id).getOrThrow().id)
        assertEquals(imported.id, service.getServer(imported.id).getOrThrow().id)
    }

    @Test
    fun `load failure emits event and records error`() =
        runBlocking {
            val repo = FakeServerRepo().apply { failWith = RuntimeException("db offline") }
            val bus = DomainEventBus()
            val service = ServersServiceImpl(repo, bus, loadOnInit = false)

            var captured: DomainEvent? = null
            val job = launch { captured = bus.events.first() }
            kotlinx.coroutines.yield()

            service.loadServers()
            job.join()

            assertEquals("db offline", service.error.value)
            assertTrue(captured is DomainEvent.ServerOperationFailed)
        }

    @Test
    fun `a save that breaks a setting is refused`() {
        val repo = FakeServerRepo()
        val server = fakeServer()
        repo.items.add(server)
        val service = ServersServiceImpl(repo, DomainEventBus())
        val broken = server.copy(settings = server.settings.copy(administration = Administration(adminPassword = "")))

        assertTrue(service.updateServer(broken).isFailure)
        assertEquals(server, repo.items.single())
    }

    @Test
    fun `a server that was already broken can still be saved, and unusual values never block`() {
        val repo = FakeServerRepo()
        val server = fakeServer().copy(settings = Settings(Administration(adminPassword = "")))
        repo.items.add(server)
        val service = ServersServiceImpl(repo, DomainEventBus())
        val unusual = ServerSettings(maxTributeDinos = 500)

        val renamed =
            server.copy(profileName = "Renamed", gameUserSettings = GameUserSettings(serverSettings = unusual))

        assertTrue(service.updateServer(renamed).isSuccess)
        assertEquals("Renamed", repo.items.single().profileName)
    }
}
