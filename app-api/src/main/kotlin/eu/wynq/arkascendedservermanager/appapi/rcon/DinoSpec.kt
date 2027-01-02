package eu.wynq.arkascendedservermanager.appapi.rcon

import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands.wrapBlueprint

/** The order of the stat levels in `SpawnExactDino`. */
enum class DinoStat { HEALTH, STAMINA, OXYGEN, FOOD, WEIGHT, MELEE, SPEED, CRAFTING }

const val COLOR_REGIONS = 6
private const val PERCENT = 100.0
private const val SPAWN_DISTANCE = 500
private const val TAMING_BONUS = 1.5
private const val DEFAULT_LEVEL = 150

/**
 * A tamed creature to spawn. The commands act on the character of the admin who types them, so they are for the
 * in-game console and cannot be sent over RCON.
 */
data class DinoSpec(
    val blueprint: String = "",
    val saddle: String = "",
    val saddleQuality: Int = 0,
    /** Off leaves the wild stat points to the game and spawns at [wildLevel]. */
    val setsWildStats: Boolean = false,
    val wildLevel: Int = DEFAULT_LEVEL,
    val wild: Map<DinoStat, Int> = emptyMap(),
    /** Off gives the creature no tamed stat points. */
    val setsTamedStats: Boolean = false,
    val tamed: Map<DinoStat, Int> = emptyMap(),
    val name: String = "",
    val neutered: Boolean = false,
    val imprinter: String = "",
    val imprinterId: Long = 0,
    val imprintPercent: Int = 0,
    /** Off gives the creature colors of its own. */
    val setsColors: Boolean = false,
    /** A color number for each region. */
    val colors: List<Int> = List(COLOR_REGIONS) { 0 },
) {
    /** With wild stats set, the game expects one level more than their points. */
    val baseLevel: Int get() = if (setsWildStats) 1 + wild.values.sum() else wildLevel

    private val extraLevels: Int get() = if (setsTamedStats) tamed.values.sum() else 0

    val level: Int get() = baseLevel + extraLevels

    /** False when only the creature and its level are chosen, which the short command covers. */
    val isCustom: Boolean
        get() =
            setsWildStats ||
                setsTamedStats ||
                setsColors ||
                neutered ||
                imprintPercent > 0 ||
                listOf(saddle, name, imprinter).any { it.isNotBlank() }

    val isComplete: Boolean
        get() = blueprint.isNotBlank() && listOf(blueprint, saddle, name, imprinter).all { '"' !in it }

    fun spawnExactCommand(): String =
        listOf(
            "cheat SpawnExactDino",
            quoted(wrapBlueprint(blueprint)),
            quoted(if (saddle.isBlank()) "" else wrapBlueprint(saddle)),
            saddleQuality,
            baseLevel,
            extraLevels,
            if (setsWildStats) stats(wild) else quoted(""),
            if (setsTamedStats) stats(tamed) else quoted(""),
            quoted(name),
            // Cloned.
            0,
            if (neutered) 1 else 0,
            // Tamed on and uploaded from.
            quoted(""),
            quoted(""),
            quoted(imprinter),
            imprinterId,
            imprintPercent / PERCENT,
            quoted(if (setsColors) colors.joinToString(",") else ""),
            // The game picks the creature's id.
            0,
            // Experience.
            0,
            SPAWN_DISTANCE,
            0,
            0,
        ).joinToString(" ")

    /** `GMSummon` takes the level before the taming bonus and only the class name. */
    fun quickSummonCommand(className: String): String =
        "cheat GMSummon ${quoted(className)} ${(level / TAMING_BONUS).toInt().coerceAtLeast(1)}"

    private fun stats(levels: Map<DinoStat, Int>) = quoted(DinoStat.entries.joinToString(",") { "${levels[it] ?: 0}" })

    private fun quoted(text: String) = "\"$text\""
}
