package eu.wynq.arkascendedservermanager.appapi.access

import kotlinx.coroutines.flow.StateFlow

/** What being on a list does for a player. */
enum class AccessKind {
    ADMIN,
    JOIN_WHEN_FULL,
    WHITELIST,
    BAN,
}

/**
 * One line of a list. [clusterId] null is the global list, which every server gets. A cluster adds entries of its
 * own, or with [excluded] leaves a global one out.
 */
data class AccessEntry(
    val kind: AccessKind,
    val eosId: String,
    val name: String,
    val clusterId: String? = null,
    val excluded: Boolean = false,
    val updatedAtMillis: Long = 0,
)

/** Who is on the [kind] list of a server in [clusterId], or of a server outside any cluster. */
fun effectiveIds(
    entries: List<AccessEntry>,
    kind: AccessKind,
    clusterId: String?,
): Set<String> {
    val (global, own) =
        entries
            .filter { it.kind == kind && (it.clusterId == null || it.clusterId == clusterId) }
            .partition { it.clusterId == null }
    val (excluded, added) = own.partition { it.excluded }
    return global.map { it.eosId }.toSet() - excluded.map { it.eosId }.toSet() + added.map { it.eosId }
}

/** The lists the manager keeps and brings to the servers. */
interface AccessLists {
    val entries: StateFlow<List<AccessEntry>>

    /** Adds [entry], or replaces the one for the same list, player and cluster. */
    fun put(entry: AccessEntry)

    fun remove(
        kind: AccessKind,
        eosId: String,
        clusterId: String?,
    )

    fun shutdown()
}

/**
 * Puts a player on a list or takes them off, as seen from [clusterId]: a cluster adds to the global list or leaves
 * an entry of it out, and never changes the global list itself.
 */
fun AccessLists.set(
    kind: AccessKind,
    eosId: String,
    name: String,
    clusterId: String?,
    listed: Boolean,
) {
    val isGlobal = entries.value.any { it.kind == kind && it.eosId == eosId && it.clusterId == null }
    val entry = AccessEntry(kind, eosId, name, clusterId)
    when {
        clusterId == null && listed -> put(entry)
        listed && !isGlobal -> put(entry)
        !listed && clusterId != null && isGlobal -> put(entry.copy(excluded = true))
        // Takes an own entry or an exclusion away again.
        else -> remove(kind, eosId, clusterId)
    }
}
