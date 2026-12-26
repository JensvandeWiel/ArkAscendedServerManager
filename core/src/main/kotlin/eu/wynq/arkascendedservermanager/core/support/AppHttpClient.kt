package eu.wynq.arkascendedservermanager.core.support

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.headers
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.io.Closeable

/**
 * Shared, lifecycle-managed HTTP client used by core managers.
 * Call [close] during application shutdown to release CIO worker threads and pools.
 */
object AppHttpClient : Closeable {
    private const val USER_AGENT = "JensvandeWiel/ArkAscendedServerManager"

    val json: Json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            isLenient = true
        }

    @Volatile
    private var instance: HttpClient? = null

    val client: HttpClient
        get() =
            instance ?: synchronized(this) {
                instance ?: createClient().also { instance = it }
            }

    private fun createClient(): HttpClient =
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(json)
            }
            headers {
                append("User-Agent", USER_AGENT)
            }
        }

    override fun close() {
        synchronized(this) {
            instance?.close()
            instance = null
        }
    }
}
