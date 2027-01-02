package eu.wynq.arkascendedservermanager.core.managers

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class InjectableServicesTest {
    @Test
    fun `SteamCmdLatestBuildService caches per instance without global state`() =
        runBlocking {
            var now = 1_000L
            var calls = 0
            val service =
                SteamCmdLatestBuildService(
                    settingsSteamCmdPathProvider = { "C:\\steamcmd" },
                    fetcher = {
                        calls++
                        Result.success("build-$calls")
                    },
                    nowMillis = { now },
                    cacheTtl = 5.minutes,
                )

            assertEquals("build-1", service.getLatestBuild().getOrThrow())
            now += 60_000L
            assertEquals("build-1", service.getLatestBuild().getOrThrow())
            assertEquals("build-2", service.getLatestBuild(forceRefresh = true).getOrThrow())
            now += 400_000L
            assertEquals("build-3", service.getLatestBuild().getOrThrow())
            service.clearCache()
            assertEquals("build-4", service.getLatestBuild().getOrThrow())
            assertEquals(4, calls)
        }

    @Test
    fun `DiscordWebhookService refuses a bad URL without touching HttpClient`() =
        runBlocking {
            var httpClientRequested = false
            val service =
                DiscordWebhookService(
                    httpClientProvider = {
                        httpClientRequested = true
                        error("HttpClient must not be created for a URL that cannot be posted to")
                    },
                )

            assertTrue(service.send("", "title").isFailure)
            assertTrue(service.send("not-a-url", "title").isFailure)
            assertEquals(false, httpClientRequested)
        }
}
