package eu.wynq.arkascendedservermanager.ui.features.server.search

import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val OPTION_SEARCH_INDEX_RESOURCE = "/search/option-search-index.json"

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

val optionSearchEntries: List<OptionSearchEntry> by lazy {
    val stream =
        OptionSearchEntry::class.java.getResourceAsStream(OPTION_SEARCH_INDEX_RESOURCE)
            ?: error("Missing option search index resource: $OPTION_SEARCH_INDEX_RESOURCE")
    val jsonText = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    Json
        .decodeFromString<List<OptionSearchEntryDto>>(jsonText)
        .map { dto ->
            OptionSearchEntry(
                tab = ServerDetailsTab.valueOf(dto.tab),
                label = dto.label,
                hint = dto.hint,
            )
        }
}
