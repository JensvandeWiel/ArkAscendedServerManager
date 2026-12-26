package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.OptionSchemaApi
import eu.wynq.arkascendedservermanager.appapi.OptionSchemaDto
import kotlinx.serialization.json.Json

private const val OPTION_SCHEMA_RESOURCE = "/schema/asa-options-schema.json"

class ResourceOptionSchemaService(
    private val json: Json = Json { ignoreUnknownKeys = true },
) : OptionSchemaApi {
    private val cached: OptionSchemaDto by lazy {
        val stream =
            ResourceOptionSchemaService::class.java.getResourceAsStream(OPTION_SCHEMA_RESOURCE)
                ?: error("Missing option schema resource: $OPTION_SCHEMA_RESOURCE")
        val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        json.decodeFromString<OptionSchemaDto>(text)
    }

    override fun getOptionSchema(): OptionSchemaDto = cached
}
