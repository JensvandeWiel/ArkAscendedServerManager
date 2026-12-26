package eu.wynq.arkascendedservermanager.ui.features.server.search

import eu.wynq.arkascendedservermanager.appapi.TabRendererDto
import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val CUSTOM_SEARCH_INDEX_RESOURCE = "/search/option-search-index.json"

@Serializable
private data class OptionSearchEntryDto(
    val tab: String,
    val label: String,
    val hint: String? = null,
)

data class OptionSearchEntry(
    val tab: ServerDetailsTab,
    val label: String,
    val hint: String? = null,
)

/**
 * Combined search index: schema-driven tabs come directly from `server-config-ui.json`,
 * while custom tabs (General, Tables, etc.) contribute their entries from `option-search-index.json`.
 */
val optionSearchEntries: List<OptionSearchEntry> by lazy {
    val schema = ResourceServerConfigUiService.schema
    val schemaTabIds =
        schema.tabs
            .filter { it.renderer == TabRendererDto.SCHEMA }
            .map { it.id }
            .toSet()
    val byKey = linkedMapOf<Pair<ServerDetailsTab, String>, OptionSearchEntry>()

    schema.tabs
        .filter { it.renderer == TabRendererDto.SCHEMA }
        .forEach { tabSchema ->
            val tab = ServerDetailsTab.entries.firstOrNull { it.name == tabSchema.id } ?: return@forEach
            tabSchema.sections.forEach { section ->
                section.fields.forEach { field ->
                    val entry = OptionSearchEntry(tab = tab, label = field.label, hint = field.hint)
                    byKey.putIfAbsent(tab to field.label, entry)
                    field.stats.forEach { stat ->
                        val statEntry = OptionSearchEntry(tab = tab, label = stat.label, hint = stat.hint)
                        byKey.putIfAbsent(tab to stat.label, statEntry)
                    }
                }
            }
        }

    val stream = OptionSearchEntry::class.java.getResourceAsStream(CUSTOM_SEARCH_INDEX_RESOURCE)
    if (stream != null) {
        val jsonText = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        Json
            .decodeFromString<List<OptionSearchEntryDto>>(jsonText)
            .filter { it.tab !in schemaTabIds }
            .forEach { dto ->
                val tab = ServerDetailsTab.entries.firstOrNull { it.name == dto.tab } ?: return@forEach
                byKey.putIfAbsent(tab to dto.label, OptionSearchEntry(tab, dto.label, dto.hint))
            }
    }

    byKey.values.sortedWith(compareBy({ it.tab.name }, { it.label.lowercase() }))
}
