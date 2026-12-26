package eu.wynq.arkascendedservermanager.core.catalog

import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.appapi.catalog.searchCatalog
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Catalog(
    val source: String = "",
    val generatedAt: String = "",
    val count: Int = 0,
    val entries: List<CatalogEntry> = emptyList(),
)

object ArkCatalogs {
    private val json = Json { ignoreUnknownKeys = true }
    private val catalogs = mutableMapOf<String, Catalog>()

    val creatures: List<CatalogEntry> by lazy { catalog("creatures").entries }
    val engrams: List<CatalogEntry> by lazy { catalog("engrams").entries }
    val items: List<CatalogEntry> by lazy { catalog("items").entries }
    val resources: List<CatalogEntry> by lazy { catalog("resources").entries }

    /** Generation date of the shipped catalogs, for display in the table editors. */
    val generatedAt: String by lazy { catalog("creatures").generatedAt }

    @Synchronized
    private fun catalog(kind: String): Catalog {
        return catalogs.getOrPut(kind) {
            val stream =
                ArkCatalogs::class.java.getResourceAsStream("/catalogs/asa/$kind.json")
                    ?: return@getOrPut Catalog()
            stream.use { input ->
                json.decodeFromString<Catalog>(input.reader(Charsets.UTF_8).readText())
            }
        }
    }

    fun load(kind: String): List<CatalogEntry> = catalog(kind).entries

    fun search(
        entries: List<CatalogEntry>,
        query: String,
        limit: Int = 100,
    ): List<CatalogEntry> = searchCatalog(entries, query, limit)
}
