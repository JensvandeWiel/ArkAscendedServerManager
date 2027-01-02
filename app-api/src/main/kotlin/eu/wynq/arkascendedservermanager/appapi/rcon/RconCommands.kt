package eu.wynq.arkascendedservermanager.appapi.rcon

data class OnlinePlayer(
    val name: String,
    val eosId: String,
)

private val PLAYER_LINE = Regex("""^\s*\d+\.\s+(.*),\s*([0-9A-Za-z]+)\s*$""")
private val PLAYER_ID = Regex("""[0-9A-Za-z]{8,64}""")
private const val NOTHING = "Server received, But no response!!"
private val PRINTABLE_ASCII = ' '..'~'

/** What `ListPlayers` answered: a numbered line for each player, or a sentence that there are none. */
fun parsePlayers(output: String): List<OnlinePlayer> =
    output.lines().mapNotNull { line ->
        PLAYER_LINE.find(line)?.let { OnlinePlayer(it.groupValues[1].trim(), it.groupValues[2]) }
    }

/** The lines of an answer, without what a server says when it has nothing to say. */
fun replyLines(output: String): List<String> =
    output.lines().map { it.trim() }.filter { it.isNotEmpty() && it != NOTHING }

fun isPlayerId(text: String): Boolean = PLAYER_ID.matches(text)

/** RCON only takes printable ASCII. */
fun isSendable(text: String): Boolean = text.all { it in PRINTABLE_ASCII }

/** A name goes between quotes, so it cannot hold one. */
fun isSendableName(text: String): Boolean = text.isNotBlank() && '"' !in text && isSendable(text)

/** The command lines about the server and its world. Callers check free text with [isSendable] first. */
object RconCommands {
    const val LIST_PLAYERS = "ListPlayers"
    const val GET_CHAT = "GetChat"
    const val SAVE_WORLD = "SaveWorld"
    const val DESTROY_WILD_DINOS = "DestroyWildDinos"

    fun serverChat(message: String) = "ServerChat $message"

    fun broadcast(message: String) = "Broadcast $message"

    fun renameTribe(
        oldName: String,
        newName: String,
    ) = "RenameTribe \"$oldName\" $newName"

    fun setTimeOfDay(
        hour: Int,
        minute: Int,
    ) = "SetTimeOfDay %02d:%02d:00".format(hour, minute)

    fun slomo(speed: Double) = "Slomo $speed"

    /** Takes a bare `/Game/...` path as well as one already wrapped in `Blueprint'...'`. */
    fun wrapBlueprint(path: String): String {
        val bare =
            path
                .trim()
                .trim('"')
                .removePrefix("Blueprint'")
                .removeSuffix("'")
                .removeSuffix("_C")
        return "Blueprint'$bare'"
    }
}

/** The command lines about one player, by EOS ID or by the number on their implant. */
object PlayerCommands {
    fun kick(eosId: String) = "KickPlayer $eosId"

    fun ban(eosId: String) = "BanPlayer $eosId"

    fun unban(eosId: String) = "UnbanPlayer $eosId"

    fun allowToJoin(eosId: String) = "AllowPlayerToJoinNoCheck $eosId"

    fun disallowToJoin(eosId: String) = "DisallowPlayerToJoinNoCheck $eosId"

    fun privateMessage(
        eosId: String,
        message: String,
    ) = "ServerChatTo \"$eosId\" $message"

    fun kill(playerId: Long) = "KillPlayer $playerId"

    fun giveExperience(
        playerId: Long,
        amount: Long,
    ) = "GiveExpToPlayer $playerId $amount 0 0"

    fun giveItem(
        playerId: Long,
        blueprint: String,
        quantity: Int,
        quality: Int,
        asBlueprint: Boolean,
    ): String {
        val wrapped = RconCommands.wrapBlueprint(blueprint)
        return "GiveItemToPlayer $playerId \"$wrapped\" $quantity $quality ${if (asBlueprint) 1 else 0}"
    }

    fun renamePlayer(
        playerId: Long,
        newName: String,
    ) = "RenamePlayerId $playerId $newName"

    fun joinTribe(
        playerId: Long,
        tribeName: String,
    ) = "ForcePlayerToJoinTribe $playerId \"$tribeName\""
}
