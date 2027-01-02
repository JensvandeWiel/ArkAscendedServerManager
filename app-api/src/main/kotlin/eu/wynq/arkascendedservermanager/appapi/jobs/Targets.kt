package eu.wynq.arkascendedservermanager.appapi.jobs

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
fun Scope.includes(server: Server): Boolean =
    when (this) {
        Scope.Manager -> true
        is Scope.Cluster -> server.cluster?.id?.toString() == id
        is Scope.Server -> server.id.toString() == id
        is Scope.Group -> server.id.toString() in servers
    }

/** The ids of the servers the scope reaches now. */
@OptIn(ExperimentalUuidApi::class)
fun Scope.targets(all: Collection<Server>): Set<String> = all.filter { includes(it) }.map { it.id.toString() }.toSet()

/**
 * The scope for the servers picked for an automation of [origin]. Everything, or the whole of [origin]'s cluster,
 * stays that, so that servers added later are included.
 */
fun scopeFor(
    picked: Set<String>,
    origin: Scope,
    all: Collection<Server>,
): Scope {
    val everything = picked == Scope.Manager.targets(all)
    return when {
        origin == Scope.Manager && everything -> Scope.Manager
        origin is Scope.Cluster && picked == origin.targets(all) -> origin
        picked.size == 1 -> Scope.Server(picked.single())
        everything -> Scope.Manager
        else -> Scope.Group(picked)
    }
}

/** Whether the automation is listed, to be changed, on the page of [page]. */
fun Automation.belongsOn(
    page: Scope,
    all: Collection<Server>,
): Boolean =
    when (page) {
        Scope.Manager -> true
        is Scope.Server -> scope == page || (scope as? Scope.Group)?.servers?.contains(page.id) == true
        is Scope.Cluster, is Scope.Group -> {
            val own = scope.targets(all)
            scope == page || own.isNotEmpty() && scope != Scope.Manager && page.targets(all).containsAll(own)
        }
    }

/** Whether the automation runs on servers of [page] without being listed there. */
fun Automation.alsoRunsOn(
    page: Scope,
    all: Collection<Server>,
): Boolean = !belongsOn(page, all) && scope.targets(all).any { it in page.targets(all) }
