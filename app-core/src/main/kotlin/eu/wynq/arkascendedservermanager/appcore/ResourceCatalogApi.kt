package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.CatalogApi
import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import eu.wynq.arkascendedservermanager.core.catalog.ArkCatalogs

class ResourceCatalogApi : CatalogApi {
    override val creatures: List<CatalogEntry> get() = ArkCatalogs.creatures
    override val engrams: List<CatalogEntry> get() = ArkCatalogs.engrams
    override val items: List<CatalogEntry> get() = ArkCatalogs.items
    override val resources: List<CatalogEntry> get() = ArkCatalogs.resources
    override val generatedAt: String get() = ArkCatalogs.generatedAt
}
