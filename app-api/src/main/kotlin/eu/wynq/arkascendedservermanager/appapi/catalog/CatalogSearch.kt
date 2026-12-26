package eu.wynq.arkascendedservermanager.appapi.catalog

fun searchCatalog(
    entries: List<CatalogEntry>,
    query: String,
    limit: Int = 100,
): List<CatalogEntry> {
    val trimmed = query.trim()
    val filtered = if (trimmed.isEmpty()) entries else entries.filter { it.matches(trimmed) }
    return filtered.take(limit)
}
