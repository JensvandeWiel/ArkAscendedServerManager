package eu.wynq.arkascendedservermanager.appapi.server

import eu.wynq.arkascendedservermanager.appapi.model.Server

/** The ports a server listens on. The game port takes the one after it too. */
val Administration.usedPorts: List<Int>
    get() = listOfNotNull(serverPort, peerPort, queryPort, rconPort.takeIf { rconEnabled })

/** These settings with every port that one of [others] already uses moved to the next free one. */
fun Administration.withFreePorts(others: Collection<Administration>): Administration {
    val taken = others.flatMapTo(mutableSetOf()) { it.usedPorts }
    // A game port needs its neighbour, so it moves two at a time.
    val game = generateSequence(serverPort) { it + 2 }.first { it !in taken && it + 1 !in taken }
    taken += listOf(game, game + 1)
    val query = generateSequence(queryPort) { it + 1 }.first { it !in taken }
    taken += query
    val rcon = generateSequence(rconPort) { it + 1 }.first { it !in taken }
    return copy(serverPort = game, queryPort = query, rconPort = rcon)
}

/** A port that more than one server wants, so they cannot run at the same time. */
data class PortClash(
    val port: Int,
    val servers: List<Server>,
)

fun portClashes(servers: Collection<Server>): List<PortClash> =
    servers
        .flatMap { server ->
            server.settings.administration.usedPorts
                .distinct()
                .map { it to server }
        }.groupBy({ it.first }, { it.second })
        .filterValues { it.size > 1 }
        .map { (port, sharing) -> PortClash(port, sharing) }
        .sortedBy { it.port }
