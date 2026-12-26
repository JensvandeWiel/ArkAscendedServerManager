package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsRepository
import eu.wynq.arkascendedservermanager.core.support.Constants
import eu.wynq.steamcmd.SteamCMD
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.file.Path
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Injectable service that fetches and caches the latest Steam build ID for an app.
 */
interface LatestBuildService {
    suspend fun getLatestBuild(
        steamCmdPath: String? = null,
        forceRefresh: Boolean = false,
    ): Result<String>

    fun clearCache()
}

class SteamCmdLatestBuildService(
    private val settingsSteamCmdPathProvider: () -> String? = {
        SettingsRepository.getSettings().getOrNull()?.steamcmdPath
    },
    private val fetcher: suspend (String) -> Result<String> = { path ->
        SteamCMD(Path.of(path)).getLatestBuildId(Constants.ARK_APP_ID)
    },
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val cacheTtl: Duration = 5.minutes,
) : LatestBuildService {
    private val mutex = Mutex()

    @Volatile
    private var cachedBuild: CachedBuild? = null

    private data class CachedBuild(
        val buildId: String,
        val fetchedAtMillis: Long,
    )

    override suspend fun getLatestBuild(
        steamCmdPath: String?,
        forceRefresh: Boolean,
    ): Result<String> =
        mutex.withLock {
            val now = nowMillis()
            val existing = cachedBuild
            if (!forceRefresh && existing != null && now - existing.fetchedAtMillis < cacheTtl.inWholeMilliseconds) {
                return@withLock Result.success(existing.buildId)
            }

            val resolvedPath =
                steamCmdPath?.takeIf { it.isNotBlank() }
                    ?: settingsSteamCmdPathProvider()?.takeIf { it.isNotBlank() }
                    ?: return@withLock Result.failure(
                        IllegalStateException("SteamCMD path is not configured"),
                    )

            fetcher(resolvedPath).onSuccess { buildId ->
                cachedBuild = CachedBuild(buildId = buildId, fetchedAtMillis = now)
            }
        }

    override fun clearCache() {
        cachedBuild = null
    }
}
