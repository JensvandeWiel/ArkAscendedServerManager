package eu.wynq.arkascendedservermanager.appapi.changes

import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server

/** How a setting is named in [SharedSettings.keys]. */
val ServerChange.settingId: String get() = "${file.orEmpty()}|$key"

/** What belongs to one server, such as its ports and passwords, is never shared. */
private val ServerChange.isShareable: Boolean get() = isCopyable() && !isIdentity()

/** Every setting that could be shared between [servers], once each. */
fun shareableSettings(servers: List<Server>): List<ServerChange> =
    servers
        .flatMap(::settingValues)
        .filter { it.isShareable }
        .distinctBy { it.settingId }

// The template's values on the member, which keeps everything else of its own.
private fun valuesOf(
    member: Server,
    shared: SharedSettings,
): Server =
    member.copy(
        settings = shared.template.settings,
        gameUserSettings = shared.template.gameUserSettings,
        game = shared.template.game,
    )

/** The shared settings [member] has another value for, which are its overrides. */
fun overriddenSettings(
    member: Server,
    shared: SharedSettings,
): List<ServerChange> = serverChanges(member, valuesOf(member, shared)).filter { it.settingId in shared.keys }

/** [member] with the cluster's value for [ids], or for everything shared. */
fun applyShared(
    member: Server,
    shared: SharedSettings,
    ids: Set<String> = shared.keys,
): Server {
    val template = valuesOf(member, shared)
    return overriddenSettings(member, shared)
        .filter { it.settingId in ids }
        .fold(member) { server, change -> revertChange(template, server, change) }
}

/**
 * [member] after the cluster's settings went from [old] to [new]: it follows what is newly shared and what it did not
 * override, and keeps its overrides.
 */
fun followShared(
    member: Server,
    old: SharedSettings?,
    new: SharedSettings,
): Server {
    val overrides = old?.let { shared -> overriddenSettings(member, shared).map { it.settingId } }.orEmpty().toSet()
    return applyShared(member, new, new.keys - overrides)
}

/**
 * The shared settings with [keys] added or updated to the values [source] has for them.
 */
fun shareFrom(
    shared: SharedSettings?,
    source: Server,
    keys: Set<String>,
): SharedSettings {
    val bare = source.copy(cluster = null)
    val template =
        shared?.let {
            val changes = serverChanges(it.template, bare).filter { change -> change.settingId in keys }
            changes.fold(it.template) { server, change -> revertChange(bare, server, change) }
        } ?: bare
    return SharedSettings(shared?.keys.orEmpty() + keys, template)
}

/** The shared settings [edited] overrides and [saved] did not. */
fun newOverrides(
    saved: Server,
    edited: Server,
    shared: SharedSettings,
): List<ServerChange> {
    // Joining or leaving a cluster is not an edit of its settings.
    if (saved.cluster?.id != edited.cluster?.id) return emptyList()
    val before = overriddenSettings(saved, shared).map { it.settingId }.toSet()
    return overriddenSettings(edited, shared).filterNot { it.settingId in before }
}

/** The two layers as one: what [cluster] shares goes over what [manager] shares. */
fun layered(
    manager: SharedSettings?,
    cluster: SharedSettings?,
): SharedSettings? =
    if (manager == null || cluster == null) {
        cluster ?: manager
    } else {
        shareFrom(manager, cluster.template, cluster.keys)
    }
