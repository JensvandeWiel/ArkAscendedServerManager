package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiSchemaDto
import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiService
import kotlinx.serialization.json.Json

private const val SERVER_CONFIG_UI_RESOURCE = "/schema/server-config-ui.json"

/**
 * Loads the canonical JSON server configuration UI schema (tabs, sections, fields)
 * from classpath resources. Shared by Desktop Compose and future WebUI/daemon endpoints.
 */
object ResourceServerConfigUiService : ServerConfigUiService {
    private val json = Json { ignoreUnknownKeys = true }

    override val schema: ServerConfigUiSchemaDto by lazy {
        val stream =
            ResourceServerConfigUiService::class.java.getResourceAsStream(SERVER_CONFIG_UI_RESOURCE)
                ?: error("Missing server config UI schema resource: $SERVER_CONFIG_UI_RESOURCE")
        val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        json.decodeFromString<ServerConfigUiSchemaDto>(text)
    }

    fun tabById(id: String) = schema.tabs.firstOrNull { it.id == id }
}
