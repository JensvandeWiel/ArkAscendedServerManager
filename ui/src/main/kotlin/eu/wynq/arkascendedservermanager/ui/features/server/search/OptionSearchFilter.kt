package eu.wynq.arkascendedservermanager.ui.features.server.search

import eu.wynq.arkascendedservermanager.ui.features.server.ServerDetailsTab

/**
 * Filters the generated option-search index using every whitespace-separated token.
 * Tokens match the option label, its hint, its stat group, or the localized tab label.
 */
internal fun filterOptionSearchEntries(
    query: String,
    entries: List<OptionSearchEntry>,
    tabLabels: Map<ServerDetailsTab, String>,
    limit: Int = 100,
): List<OptionSearchEntry> {
    val tokens =
        query
            .trim()
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
    return entries
        .filter { entry ->
            tokens.all { token ->
                entry.label.contains(token, ignoreCase = true) ||
                    entry.hint?.contains(token, ignoreCase = true) == true ||
                    entry.context?.contains(token, ignoreCase = true) == true ||
                    tabLabels[entry.tab]?.contains(token, ignoreCase = true) == true
            }
        }.take(limit)
}
