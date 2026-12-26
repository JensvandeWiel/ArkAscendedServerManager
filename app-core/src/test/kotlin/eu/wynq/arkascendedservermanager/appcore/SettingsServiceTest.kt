package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.DomainEvent
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsServiceTest {
    private class FakeSettingsRepo(
        var stored: Settings,
    ) : SettingsRepositoryPort {
        var failSave: Throwable? = null
        var failLoad: Throwable? = null

        override fun getSettings(): Result<Settings> = failLoad?.let { Result.failure(it) } ?: Result.success(stored)

        override fun saveSettings(settings: Settings): Result<Unit> =
            failSave?.let { Result.failure(it) } ?: Result.success(Unit).also { stored = settings }
    }

    @Test
    fun `updateSettings rolls back in-memory state and emits event on save failure`() =
        runBlocking {
            val initial = Settings(dataPath = "C:\\data", steamcmdPath = "C:\\steamcmd")
            val repo = FakeSettingsRepo(initial)
            val bus = DomainEventBus()
            val service = SettingsServiceImpl(repo, bus)

            var emitted: DomainEvent? = null
            val job = launch { emitted = bus.events.first() }
            kotlinx.coroutines.yield()

            repo.failSave = IllegalStateException("read-only db")
            val result = service.updateSettings(Settings(dataPath = "D:\\new", steamcmdPath = "D:\\steam"))
            job.join()

            assertTrue(result.isFailure)
            assertEquals(initial, service.settings.value)
            assertEquals("read-only db", service.error.value)
            assertEquals(DomainEvent.SettingsSaveFailed("read-only db"), emitted)
        }

    @Test
    fun `updateSettings persists and clears error on success`() {
        val initial = Settings(dataPath = "C:\\data", steamcmdPath = "C:\\steamcmd")
        val repo = FakeSettingsRepo(initial)
        val service = SettingsServiceImpl(repo, DomainEventBus())

        val updated = Settings(dataPath = "D:\\data", steamcmdPath = "D:\\steamcmd")
        assertTrue(service.updateSettings(updated).isSuccess)
        assertEquals(updated, service.settings.value)
        assertEquals(updated, repo.stored)
        assertNull(service.error.value)
    }
}
