@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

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
    fun `DiscordWebhookService skips network when disabled without touching HttpClient`() =
        runBlocking {
            var httpClientRequested = false
            val service =
                DiscordWebhookService(
                    httpClientProvider = {
                        httpClientRequested = true
                        error("HttpClient must not be created when webhook is disabled")
                    },
                )
            val server =
                Server(
                    id = Uuid.parse("33333333-3333-3333-3333-333333333333"),
                    profileName = "NoWebhook",
                    installationLocation = "C:\\Ark",
                    asaApi = false,
                    settings = Settings(administration = Administration(sendServerUpdatesToDiscord = false)),
                    gameUserSettings = GameUserSettings(),
                    game = Game(),
                )

            val result = service.sendPowerStateChange(server, PowerState.Stopped, PowerState.Running)
            assertTrue(result.isSuccess)
            assertEquals(false, httpClientRequested)
        }
}
