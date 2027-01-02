package eu.wynq.arkascendedservermanager.core.db.repositories

import eu.wynq.arkascendedservermanager.appapi.rcon.KnownPlayer
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.upsert

private const val EOS_ID_LENGTH = 64
private const val NAME_LENGTH = 255

private object PlayersTable : Table("players") {
    val eosId = varchar("eos_id", EOS_ID_LENGTH)
    val name = varchar("name", NAME_LENGTH)
    val playerId = long("player_id").nullable()
    val banned = bool("banned")
    val lastSeen = long("last_seen")

    override val primaryKey = PrimaryKey(eosId)
}

private object ImplantsTable : Table("player_implants") {
    val eosId = varchar("eos_id", EOS_ID_LENGTH)
    val serverId = varchar("server_id", EOS_ID_LENGTH)
    val playerId = long("player_id")

    override val primaryKey = PrimaryKey(eosId, serverId)
}

object PlayersRepository : PlayerStore {
    override fun getPlayers(): Result<List<KnownPlayer>> =
        runCatching {
            transaction {
                val implants =
                    ImplantsTable
                        .selectAll()
                        .groupBy { it[ImplantsTable.eosId] }
                        .mapValues { (_, rows) ->
                            rows.associate { it[ImplantsTable.serverId] to it[ImplantsTable.playerId] }
                        }
                PlayersTable.selectAll().map { row ->
                    row.toPlayer().let { it.copy(implants = implants[it.eosId].orEmpty()) }
                }
            }
        }

    override fun save(players: List<KnownPlayer>): Result<Unit> =
        runCatching {
            transaction {
                players.forEach { player ->
                    PlayersTable.upsert {
                        it[eosId] = player.eosId
                        it[name] = player.name.take(NAME_LENGTH)
                        it[playerId] = player.playerId
                        it[banned] = player.banned
                        it[lastSeen] = player.lastSeenMillis
                    }
                    player.implants.forEach { (server, number) ->
                        ImplantsTable.upsert {
                            it[eosId] = player.eosId
                            it[serverId] = server
                            it[playerId] = number
                        }
                    }
                }
            }
        }

    private fun ResultRow.toPlayer() =
        KnownPlayer(
            eosId = this[PlayersTable.eosId],
            name = this[PlayersTable.name],
            playerId = this[PlayersTable.playerId],
            banned = this[PlayersTable.banned],
            lastSeenMillis = this[PlayersTable.lastSeen],
        )
}
