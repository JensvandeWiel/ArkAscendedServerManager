package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.support.isValidUrl
import eu.wynq.arkascendedservermanager.core.support.AppHttpClient
import eu.wynq.arkascendedservermanager.core.support.DiscordEmbed
import eu.wynq.arkascendedservermanager.core.support.WebhookPayload
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import java.time.Instant

interface WebhookService {
    /** Posts [title] to the Discord webhook, coloured after [state] when it is about one. */
    suspend fun send(
        url: String,
        title: String,
        state: PowerState? = null,
    ): Result<Unit>
}

class DiscordWebhookService(
    private val httpClientProvider: () -> HttpClient = { AppHttpClient.client },
) : WebhookService {
    private fun embedColorFor(powerState: PowerState?): Int =
        when (powerState) {
            null -> COLOR_UNKNOWN
            PowerState.Running -> COLOR_RUNNING
            PowerState.Starting -> COLOR_STARTING
            PowerState.Stopping -> COLOR_STOPPING
            PowerState.Stopped -> COLOR_STOPPED
            PowerState.Crashed -> COLOR_CRASHED
            PowerState.Unknown -> COLOR_UNKNOWN
        }

    private suspend fun post(
        url: String,
        content: WebhookPayload,
    ): Result<Unit> =
        when {
            url.isBlank() -> Result.failure(IllegalArgumentException("Webhook URL cannot be blank"))
            !url.isValidUrl() -> Result.failure(IllegalArgumentException("Invalid webhook URL"))
            else ->
                runCatching {
                    val response =
                        httpClientProvider().post(url) {
                            contentType(ContentType.Application.Json)
                            setBody(content)
                        }

                    if (response.status != HttpStatusCode.NoContent && response.status != HttpStatusCode.OK) {
                        throw IllegalStateException(
                            "Failed to send webhook: ${response.status}: ${response.bodyAsText()}",
                        )
                    }
                }.onFailure {
                    if (it is CancellationException) throw it
                }
        }

    override suspend fun send(
        url: String,
        title: String,
        state: PowerState?,
    ): Result<Unit> =
        post(
            url,
            WebhookPayload(
                content = null,
                username = "Server Updates",
                avatarUrl = AVATAR_URL,
                attachments = emptyList(),
                embeds =
                    listOf(
                        DiscordEmbed(
                            title = title,
                            color = embedColorFor(state),
                            timestamp = Instant.now().toString(),
                        ),
                    ),
            ),
        )

    private companion object {
        const val COLOR_RUNNING = 0x4CAF50
        const val COLOR_STARTING = 0xFFEB3B
        const val COLOR_STOPPING = 0xFFC107
        const val COLOR_STOPPED = 0x607D8B
        const val COLOR_CRASHED = 0xF44336
        const val COLOR_UNKNOWN = 0x888888
        const val AVATAR_URL =
            "https://repository-images.githubusercontent.com/706114586/b4dcc535-e66f-4a56-b634-6c68223ebe9e"
    }
}

object WebhookManager : WebhookService by DiscordWebhookService()
