package eu.wynq.arkascendedservermanager.appapi

import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry

interface CatalogApi {
    val creatures: List<CatalogEntry>
    val engrams: List<CatalogEntry>
    val items: List<CatalogEntry>
    val resources: List<CatalogEntry>

    /** Generation date of the shipped catalogs. */
    val generatedAt: String
}
