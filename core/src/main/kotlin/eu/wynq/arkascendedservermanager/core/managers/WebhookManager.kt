package eu.wynq.arkascendedservermanager.core.managers

import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.support.AppHttpClient
import eu.wynq.arkascendedservermanager.core.support.DiscordEmbed
import eu.wynq.arkascendedservermanager.core.support.WebhookPayload
import eu.wynq.arkascendedservermanager.core.support.isValidUrl
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import java.time.Instant

object WebhookManager {
    private fun embedColorFor(powerState: PowerState): Int =
        when (powerState) {
            PowerState.Running -> 0x4CAF50
            PowerState.Starting -> 0xFFEB3B
            PowerState.Stopping -> 0xFFC107
            PowerState.Stopped -> 0x607D8B
            PowerState.Crashed -> 0xF44336
            PowerState.Unknown -> 0x888888
        }

    private suspend fun sendWebhook(
        url: String,
        content: WebhookPayload,
    ): Result<Unit> {
        if (url.isBlank()) return Result.failure(IllegalArgumentException("Webhook URL cannot be blank"))
        if (!url.isValidUrl()) return Result.failure(IllegalArgumentException("Invalid webhook URL"))

        return runCatching {
            val response =
                AppHttpClient.client.post(url) {
                    contentType(ContentType.Application.Json)
                    setBody(content)
                }

            if (response.status != HttpStatusCode.NoContent && response.status != HttpStatusCode.OK) {
                throw IllegalStateException("Failed to send webhook: ${response.status}: ${response.bodyAsText()}")
            }
        }.onFailure {
            if (it is CancellationException) throw it
        }
    }

    suspend fun sendPowerStateChange(
        server: Server,
        oldState: PowerState,
        newState: PowerState,
    ): Result<Unit> {
        if (oldState == newState || oldState == PowerState.Unknown) return Result.success(Unit)
        if (!server.settings.administration.sendServerUpdatesToDiscord) return Result.success(Unit)
        if (!server.settings.administration.sendServerUpdatesEvents
                .contains(newState)
        ) {
            return Result.success(Unit)
        }
        val webhookUrl = server.settings.administration.sendServerUpdatesWebhookUrl
        if (webhookUrl.isNullOrBlank()) return Result.success(Unit)

        return sendWebhook(
            webhookUrl,
            WebhookPayload(
                content = null,
                username = "Server Updates",
                avatarUrl =
                    "https://repository-images.githubusercontent.com/706114586/b4dcc535-e66f-4a56-b634-6c68223ebe9e",
                attachments = emptyList(),
                embeds =
                    listOf(
                        DiscordEmbed(
                            title = "Server ${server.profileName} changed to $newState",
                            color = embedColorFor(newState),
                            timestamp = Instant.now().toString(),
                        ),
                    ),
            ),
        )
    }
}
