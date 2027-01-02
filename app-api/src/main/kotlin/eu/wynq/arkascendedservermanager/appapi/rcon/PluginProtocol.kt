package eu.wynq.arkascendedservermanager.appapi.rcon

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** JSON wire format shared with the optional C++ `AasmRcon` AsaApi plugin. */
private val pluginJson = Json { ignoreUnknownKeys = true }

private val EOS_ID_HEX = Regex("""^[0-9a-fA-F]{32}$""")

/** Returns true when [text] is a valid 32-character hexadecimal EOS Product User ID. */
fun isEosId(text: String): Boolean = EOS_ID_HEX.matches(text)

@Serializable
data class PluginError(
    val code: String,
    val message: String,
)

@Serializable
data class PluginErrorResponse(
    val ok: Boolean = false,
    val error: PluginError,
)

@Serializable
data class PluginPing(
    val ok: Boolean = true,
    val plugin: String,
    val version: String,
    val protocol: Int,
    val commands: List<String> = emptyList(),
)

@Serializable
data class PluginPosition(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val z: Double = 0.0,
)

@Serializable
data class PluginPlayer(
    val eosId: String,
    val characterName: String = "",
    val platformName: String = "",
    val playerId: Long = 0,
    val tribeId: Int = 0,
    val tribeName: String = "",
    val position: PluginPosition = PluginPosition(),
)

@Serializable
data class PluginPlayersResponse(
    val ok: Boolean = true,
    val players: List<PluginPlayer> = emptyList(),
)

@Serializable
data class PluginPlayerResponse(
    val ok: Boolean = true,
    val player: PluginPlayer,
)

@Serializable
data class PluginServerInfo(
    val mapName: String = "",
    val onlinePlayers: Int = 0,
    val maxPlayers: Int = 0,
    val dayNumber: Int = 0,
    val fps: Double = 0.0,
)

@Serializable
data class PluginServerResponse(
    val ok: Boolean = true,
    val server: PluginServerInfo,
)

@Serializable
data class PluginTribe(
    val tribeId: Int,
    val tribeName: String = "",
    val onlineMembers: Int = 0,
)

@Serializable
data class PluginTribesResponse(
    val ok: Boolean = true,
    val tribes: List<PluginTribe> = emptyList(),
)

@Serializable
data class PluginBan(
    val eosId: String,
    val reason: String = "",
    val bannedAt: String = "",
)

@Serializable
data class PluginBansResponse(
    val ok: Boolean = true,
    val bans: List<PluginBan> = emptyList(),
)

@Serializable
data class PluginActionResponse(
    val ok: Boolean = true,
    val action: String,
    val target: String,
    val detail: String = "",
)

class PluginCommandException(
    val code: String,
    override val message: String,
) : RuntimeException("$code: $message")

/** Command builders for the optional `AasmRcon` AsaApi plugin. */
object PluginCommands {
    const val PING = "aasm.ping"
    const val SERVER = "aasm.server"
    const val PLAYERS = "aasm.players"
    const val TRIBES = "aasm.tribes"
    const val BANS = "aasm.bans"

    fun player(eosId: String) = "aasm.player $eosId"

    fun whisper(
        eosId: String,
        message: String,
    ) = "aasm.whisper $eosId $message"

    fun teleport(
        eosId: String,
        x: Double,
        y: Double,
        z: Double,
    ) = "aasm.teleport $eosId $x $y $z"

    fun killPlayer(eosId: String) = "aasm.killplayer $eosId"

    fun kick(
        eosId: String,
        reason: String = "",
    ) = if (reason.isBlank()) "aasm.kick $eosId" else "aasm.kick $eosId $reason"

    fun ban(
        eosId: String,
        reason: String = "",
    ) = if (reason.isBlank()) "aasm.ban $eosId" else "aasm.ban $eosId $reason"

    fun unban(eosId: String) = "aasm.unban $eosId"

    fun destroyTribeDinos(tribeId: Int) = "aasm.destroy_tribe_dinos $tribeId"

    fun destroyTribeStructures(tribeId: Int) = "aasm.destroy_tribe_structures $tribeId"
}

/** Decodes a plugin JSON reply, throwing [PluginCommandException] on `{ "ok": false, "error": ... }`. */
internal inline fun <reified T> decodePluginReply(raw: String): T {
    val trimmed = raw.trim()
    if (trimmed.contains("\"ok\":false") || trimmed.contains("\"ok\": false")) {
        val error = runCatching { pluginJson.decodeFromString<PluginErrorResponse>(trimmed) }.getOrNull()
        if (error != null) {
            throw PluginCommandException(error.error.code, error.error.message)
        }
    }
    return pluginJson.decodeFromString(trimmed)
}

/** Typed client over [RconService] for the optional `AasmRcon` AsaApi plugin. */
class PluginRconClient(
    private val rcon: RconService,
) {
    /**
     * Probes [server] with `aasm.ping`. Returns `null` when the server responds like vanilla RCON
     * (without the plugin installed); fails only if the RCON connection itself fails.
     */
    suspend fun probe(server: Server): Result<PluginPing?> =
        rcon.execute(server, PluginCommands.PING).map { raw ->
            val trimmed = raw.trim()
            if (!trimmed.startsWith("{")) {
                null
            } else {
                runCatching { decodePluginReply<PluginPing>(trimmed) }.getOrNull()
            }
        }

    suspend fun serverInfo(server: Server): Result<PluginServerInfo> =
        executeJson<PluginServerResponse>(server, PluginCommands.SERVER).map { it.server }

    suspend fun players(server: Server): Result<List<PluginPlayer>> =
        executeJson<PluginPlayersResponse>(server, PluginCommands.PLAYERS).map { it.players }

    suspend fun player(
        server: Server,
        eosId: String,
    ): Result<PluginPlayer> = executeJson<PluginPlayerResponse>(server, PluginCommands.player(eosId)).map { it.player }

    suspend fun tribes(server: Server): Result<List<PluginTribe>> =
        executeJson<PluginTribesResponse>(server, PluginCommands.TRIBES).map { it.tribes }

    suspend fun bans(server: Server): Result<List<PluginBan>> =
        executeJson<PluginBansResponse>(server, PluginCommands.BANS).map { it.bans }

    internal suspend inline fun <reified T> executeJson(
        server: Server,
        command: String,
    ): Result<T> = rcon.execute(server, command).mapCatching { decodePluginReply(it) }
}

suspend fun PluginRconClient.whisper(
    server: Server,
    eosId: String,
    message: String,
): Result<PluginActionResponse> = executeJson(server, PluginCommands.whisper(eosId, message))

suspend fun PluginRconClient.teleport(
    server: Server,
    eosId: String,
    x: Double,
    y: Double,
    z: Double,
): Result<PluginActionResponse> = executeJson(server, PluginCommands.teleport(eosId, x, y, z))

suspend fun PluginRconClient.killPlayer(
    server: Server,
    eosId: String,
): Result<PluginActionResponse> = executeJson(server, PluginCommands.killPlayer(eosId))

suspend fun PluginRconClient.kick(
    server: Server,
    eosId: String,
    reason: String = "",
): Result<PluginActionResponse> = executeJson(server, PluginCommands.kick(eosId, reason))

suspend fun PluginRconClient.ban(
    server: Server,
    eosId: String,
    reason: String = "",
): Result<PluginActionResponse> = executeJson(server, PluginCommands.ban(eosId, reason))

suspend fun PluginRconClient.unban(
    server: Server,
    eosId: String,
): Result<PluginActionResponse> = executeJson(server, PluginCommands.unban(eosId))

suspend fun PluginRconClient.destroyTribeDinos(
    server: Server,
    tribeId: Int,
): Result<PluginActionResponse> = executeJson(server, PluginCommands.destroyTribeDinos(tribeId))

suspend fun PluginRconClient.destroyTribeStructures(
    server: Server,
    tribeId: Int,
): Result<PluginActionResponse> = executeJson(server, PluginCommands.destroyTribeStructures(tribeId))
