package eu.wynq.arkascendedservermanager.appapi.catalog

import kotlinx.serialization.Serializable

/**
 * One searchable class name from the shipped ASA catalog.
 *
 * [asa] is `yes` for entries found on an ASA-specific wiki page, `unknown` for
 * entries that only exist in the legacy ASE game data (they may still work,
 * but the UI should not present them as verified).
 */
@Serializable
data class CatalogEntry(
    val name: String,
    val className: String,
    val category: String? = null,
    val nameTag: String? = null,
    val mod: String? = null,
    val asa: String = "unknown",
    val aliases: List<String> = emptyList(),
    /** The /Game/... path the wiki lists, for the commands that take one. */
    val blueprint: String? = null,
) {
    val isAsaVerified: Boolean get() = asa == "yes"

    fun matches(query: String): Boolean {
        val tokens = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.all { token ->
            name.contains(token, ignoreCase = true) ||
                className.contains(token, ignoreCase = true) ||
                category?.contains(token, ignoreCase = true) == true ||
                nameTag?.contains(token, ignoreCase = true) == true ||
                aliases.any { it.contains(token, ignoreCase = true) }
        }
    }
}
