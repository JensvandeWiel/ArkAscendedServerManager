@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.cluster

import eu.wynq.arkascendedservermanager.appapi.ini.blocksTransfers
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.portClashes
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

enum class IssueKind(
    /** False for what only the user can decide on. */
    val fixable: Boolean = true,
) {
    TRANSFERS_BLOCKED,
    PORT_CLASH,
    FOLDER_MISSING,
    SCRIPT_OUTDATED,
    RCON_OFF,
    ADMIN_PASSWORD_EMPTY(fixable = false),
    SETTINGS_OVERRIDDEN,
    MODS_DIFFER(fixable = false),
    VERSIONS_DIFFER(fixable = false),
}

/** Something that keeps a cluster from working, and the members it is about. */
data class ClusterIssue(
    val kind: IssueKind,
    val servers: List<Server> = emptyList(),
    val detail: String = "",
)

/** What has to be read from disk for [clusterHealth]. */
data class ClusterFacts(
    val folderExists: Boolean = true,
    val outdatedScripts: Set<Uuid> = emptySet(),
    val versions: Map<Uuid, String?> = emptyMap(),
    /** The shared settings each member has a value of its own for. */
    val overrides: Map<Uuid, List<String>> = emptyMap(),
)

/** [all] holds every managed server, as a port clash with a server outside the cluster matters too. */
fun clusterHealth(
    members: List<Server>,
    all: Collection<Server>,
    facts: ClusterFacts = ClusterFacts(),
): List<ClusterIssue> {
    if (members.isEmpty()) return emptyList()
    val ids = members.mapTo(mutableSetOf()) { it.id }

    fun about(
        kind: IssueKind,
        matches: (Server) -> Boolean,
    ) = members.filter(matches).takeIf { it.isNotEmpty() }?.let { ClusterIssue(kind, it) }

    val clashes =
        portClashes(all)
            .filter { clash -> clash.servers.any { it.id in ids } }
            .let { clashes ->
                clashes.takeIf { it.isNotEmpty() }?.let {
                    ClusterIssue(
                        IssueKind.PORT_CLASH,
                        clashes.flatMap { it.servers }.distinctBy { it.id },
                        clashes.joinToString { it.port.toString() },
                    )
                }
            }
    val differingMods =
        members
            .map {
                it.gameUserSettings.serverSettings.activeMods
                    .toSet()
            }.distinct()
            .size > 1
    val versions = members.mapNotNull { facts.versions[it.id] }.distinct()

    return listOfNotNull(
        about(IssueKind.TRANSFERS_BLOCKED) { it.gameUserSettings.serverSettings.blocksTransfers },
        clashes,
        ClusterIssue(IssueKind.FOLDER_MISSING).takeUnless { facts.folderExists },
        about(IssueKind.SCRIPT_OUTDATED) { it.id in facts.outdatedScripts },
        about(IssueKind.RCON_OFF) { !it.settings.administration.rconEnabled },
        about(IssueKind.ADMIN_PASSWORD_EMPTY) {
            it.settings.administration.adminPassword
                .isBlank()
        },
        overridden(members, facts),
        ClusterIssue(IssueKind.MODS_DIFFER, members).takeIf { differingMods },
        ClusterIssue(IssueKind.VERSIONS_DIFFER, members, versions.joinToString()).takeIf { versions.size > 1 },
    )
}

private fun overridden(
    members: List<Server>,
    facts: ClusterFacts,
): ClusterIssue? {
    val servers = members.filter { facts.overrides[it.id].orEmpty().isNotEmpty() }
    val names = servers.flatMap { facts.overrides.getValue(it.id) }.distinct()
    return ClusterIssue(IssueKind.SETTINGS_OVERRIDDEN, servers, names.joinToString()).takeIf { servers.isNotEmpty() }
}
