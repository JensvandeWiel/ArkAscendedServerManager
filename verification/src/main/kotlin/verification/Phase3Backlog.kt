package eu.wynq.arkascendedservermanager.verification

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/**
 * Derives the Phase 3 ("used"/behavior) backlog from the static verification matrix.
 *
 * Priority is metadata-driven: `inASA=Unknown` and `@Unsure` options come first, then known
 * server-effective, launch-only, external-service and client-only options. Families are a
 * deterministic keyword heuristic used only for reporting/grouping, not runtime decisions.
 */
object Phase3Backlog {
    data class Row(
        val priority: String,
        val family: String,
        val option: String,
        val category: String,
        val inAsa: String,
        val unsure: Boolean,
        val implemented: String,
        val modelFile: String,
        val modelType: String,
        val location: String,
        val modelField: String,
        val focus: String,
    ) {
        fun values(): List<String> =
            listOf(
                priority,
                family,
                option,
                category,
                inAsa,
                if (unsure) "yes" else "",
                implemented,
                modelFile,
                modelType,
                location,
                modelField,
                focus,
            )
    }

    val csvHeader =
        listOf(
            "priority",
            "system_family",
            "option",
            "category",
            "inASA",
            "unsure",
            "implemented",
            "model_file",
            "model_type",
            "location",
            "model_field",
            "phase3_focus",
        )

    val priorityOrder =
        listOf(
            "P0-unknown-server",
            "P0-unknown-launch",
            "P0-unknown-external",
            "P1-unsure-known",
            "P1-server-effective",
            "P1-launch",
            "P2-external-service",
            "P2-client-only",
            "P3-app-only",
        )

    val familyOrder =
        listOf(
            "Breeding, Eggs & Imprinting",
            "Taming, Food & Torpor",
            "Dino Stats, Combat & Spawns",
            "Player Stats & Combat",
            "Structures, Building & Decay",
            "Items, Crops, Loot & Spoiling",
            "World, Time, Weather & Saving",
            "Tribes, PvP & Tribute",
            "Characters, XP & Progression",
            "Server, Network, Admin & Logging",
            "External Services & URLs",
            "Launch & Process Flags",
            "Other / General",
        )

    private val priorityFocus =
        mapOf(
            "P0-unknown-server" to
                "ASA support unknown: confirm loaded, consumed, ignored, renamed or removed; add V1/V2/V3 evidence",
            "P0-unknown-launch" to
                "ASA support unknown: confirm engine accepts/uses the flag; verify parser + behavior",
            "P0-unknown-external" to "ASA support unknown: confirm fetch path with a local mock HTTP service",
            "P1-unsure-known" to "Model marked @Unsure: confirm assumption/default against ASA runtime",
            "P1-server-effective" to "V2 consumer hook + V3 controlled behavior probe in this system family",
            "P1-launch" to "Verify engine parsing/consumption and representative behavior beyond V1 launch-line check",
            "P2-external-service" to "V1 URL/config loaded + local mock-service request/response test",
            "P2-client-only" to "Server-loaded V1 + manual client checklist for V3 (do not claim server-side V3)",
            "P3-app-only" to "AASM-only plumbing/helper; confirm no server option is expected",
        )

    private val familyRules: List<Pair<String, List<String>>> =
        listOf(
            "External Services & URLs" to
                listOf(
                    "url",
                    "webhook",
                    "banlist",
                    "adminlist",
                    "badword",
                    "whitelist",
                    "notificationurl",
                    "dynamicconfig",
                    "livetuning",
                ),
            "Breeding, Eggs & Imprinting" to
                listOf(
                    "baby",
                    "mating",
                    "egg",
                    "hatch",
                    "cuddle",
                    "imprint",
                    "gestation",
                    "layegg",
                    "mutagen",
                ),
            "Taming, Food & Torpor" to
                listOf(
                    "taming",
                    "torpor",
                    "passive",
                    "food",
                    "drain",
                    "cryo",
                    "cryopod",
                    "consume",
                    "starve",
                ),
            "Characters, XP & Progression" to
                listOf(
                    "engram",
                    "xp",
                    "experience",
                    "craft",
                    "respec",
                    "mutagen",
                    "levelup",
                ),
            "Structures, Building & Decay" to
                listOf(
                    "structure",
                    "building",
                    "platform",
                    "saddle",
                    "pickup",
                    "decay",
                    "cave",
                    "mesh",
                    "generator",
                    "turret",
                    "maxstructures",
                    "foundation",
                    "wall",
                    "ceiling",
                    "door",
                    "clampresource",
                    "c4",
                    "outpost",
                    "range",
                ),
            "Items, Crops, Loot & Spoiling" to
                listOf(
                    "item",
                    "crop",
                    "spoil",
                    "stack",
                    "loot",
                    "crate",
                    "fishing",
                    "supply",
                    "recipe",
                    "fuel",
                    "battery",
                    "resource",
                    "harvest",
                    "durability",
                    "cosmetic",
                    "quantity",
                    "itemstat",
                    "ammo",
                    "poop",
                    "giant",
                    "gacha",
                ),
            "World, Time, Weather & Saving" to
                listOf(
                    "day",
                    "night",
                    "time",
                    "weather",
                    "temperature",
                    "fog",
                    "save",
                    "backup",
                    "restart",
                    "stasis",
                    "hibernation",
                    "event",
                    "world",
                    "corpse",
                    "decomposition",
                    "replenish",
                    "difficulty",
                    "overrideofficialdifficulty",
                    "singleplayer",
                ),
            "Tribes, PvP & Tribute" to
                listOf(
                    "tribe",
                    "alliance",
                    "pvp",
                    "pve",
                    "war",
                    "offline",
                    "tribute",
                    "cluster",
                    "multihome",
                    "session",
                    "download",
                    "upload",
                    "crossark",
                    "transfer",
                    "arktribute",
                    "survivor",
                    "exclusive",
                ),
            "Dino Stats, Combat & Spawns" to
                listOf(
                    "dino",
                    "creature",
                    "wild",
                    "npc",
                    "spawn",
                    "perlevelstats",
                    "classdamage",
                    "classresistance",
                    "classspeed",
                    "classstamina",
                    "harvestingdamage",
                    "turretdamage",
                ),
            "Player Stats & Combat" to
                listOf(
                    "player",
                    "resistance",
                    "damage",
                    "health",
                    "oxygen",
                    "swim",
                    "fallspeed",
                    "friendlyfire",
                    "disease",
                    "implant",
                    "suicide",
                    "hair",
                    "temperature",
                    "tamed",
                    "wild",
                ),
            "Server, Network, Admin & Logging" to
                listOf(
                    "server",
                    "rcon",
                    "admin",
                    "log",
                    "chat",
                    "voice",
                    "prox",
                    "culture",
                    "map",
                    "port",
                    "query",
                    "password",
                    "mod",
                    "console",
                    "cheat",
                    "notification",
                    "kick",
                    "idle",
                ),
        )

    fun build(rows: List<VerificationMatrix.Row>): List<Row> {
        val priorities = priorityOrder.withIndex().associate { it.value to it.index }
        val families = familyOrder.withIndex().associate { it.value to it.index }
        return rows
            .map { row ->
                val priority = priorityFor(row)
                Row(
                    priority = priority,
                    family = familyFor(row),
                    option = row.name,
                    category = row.category,
                    inAsa = row.inAsa.ifBlank { "(blank)" },
                    unsure = row.unsure,
                    implemented = row.implemented,
                    modelFile = row.modelFile,
                    modelType = row.modelType,
                    location = row.location,
                    modelField = row.modelField,
                    focus = priorityFocus.getValue(priority),
                )
            }.sortedWith(
                compareBy<Row>(
                    { priorities[it.priority] ?: Int.MAX_VALUE },
                    { families[it.family] ?: Int.MAX_VALUE },
                    { it.option.lowercase(Locale.ROOT) },
                    { it.location },
                ),
            )
    }

    fun priorityFor(row: VerificationMatrix.Row): String =
        when {
            row.category == "server-effective" && row.inAsa == "Unknown" -> "P0-unknown-server"
            row.category == "launch-only" && row.inAsa == "Unknown" -> "P0-unknown-launch"
            row.category == "external-service" && row.inAsa == "Unknown" -> "P0-unknown-external"
            row.unsure && row.inAsa != "Unknown" -> "P1-unsure-known"
            row.category == "server-effective" && row.inAsa == "Yes" -> "P1-server-effective"
            row.category == "launch-only" && row.inAsa == "Yes" -> "P1-launch"
            row.category == "external-service" -> "P2-external-service"
            row.category == "client-only" -> "P2-client-only"
            else -> "P3-app-only"
        }

    fun familyFor(row: VerificationMatrix.Row): String {
        val haystack = "${row.name} ${row.location} ${row.notes}".lowercase(Locale.ROOT)
        for ((family, keywords) in familyRules) {
            if (keywords.any { haystack.contains(it) }) return family
        }
        if (row.modelFile == "Settings.kt") return "Launch & Process Flags"
        return "Other / General"
    }

    fun renderCsv(rows: List<Row>): String =
        buildString {
            append(csvHeader.joinToString(",") { VerificationMatrix.csvEscape(it) }).append('\n')
            rows.forEach { row ->
                append(row.values().joinToString(",") { VerificationMatrix.csvEscape(it) }).append('\n')
            }
        }

    fun renderMarkdown(rows: List<Row>): String =
        buildString {
            val byPriority = rows.groupingBy { it.priority }.eachCount()
            val byFamily = rows.groupingBy { it.family }.eachCount()
            val unknown = rows.count { it.inAsa == "Unknown" }
            val unsure = rows.count { it.unsure }
            appendLfLine("# Phase 3 verification backlog")
            appendLfLine()
            appendLfLine("Generated by `./gradlew :core:generatePhase3Backlog` from the static verification matrix.")
            appendLfLine(
                "See `docs/settings-verification-plan.md` section 5, Phase 3, for the full verification approach.",
            )
            appendLfLine()
            appendLfLine("Priority is metadata-driven: **`inASA=Unknown` and `@Unsure` first**, then known")
            appendLfLine("server-effective, launch-only, external-service and client-only options. System")
            appendLfLine("families are a deterministic keyword heuristic for grouping, not runtime behavior.")
            appendLfLine()
            appendLfLine("## Summary")
            appendLfLine()
            appendLfLine("- Total options: **${rows.size}**")
            appendLfLine("- `inASA=Unknown`: **$unknown**")
            appendLfLine("- `@Unsure`: **$unsure**")
            appendLfLine()
            appendLfLine("| Priority | Options | Focus |")
            appendLfLine("|---|---:|---|")
            priorityOrder.forEach { priority ->
                appendLfLine("| `$priority` | ${byPriority[priority] ?: 0} | ${priorityFocus.getValue(priority)} |")
            }
            appendLfLine()
            appendLfLine("## System families")
            appendLfLine()
            appendLfLine("| Family | Total | inASA=Unknown | P0 |")
            appendLfLine("|---|---:|---:|---:|")
            familyOrder.forEach { family ->
                val familyRows = rows.filter { it.family == family }
                if (familyRows.isEmpty()) return@forEach
                appendLfLine(
                    "| $family | ${familyRows.size} | ${familyRows.count { it.inAsa == "Unknown" }} | " +
                        "${familyRows.count { it.priority.startsWith("P0") }} |",
                )
            }
            appendLfLine()
            appendLfLine("## Options by priority")
            appendLfLine()
            priorityOrder.forEach { priority ->
                val group = rows.filter { it.priority == priority }
                if (group.isEmpty()) return@forEach
                appendLfLine("### `$priority` (${group.size})")
                appendLfLine()
                appendLfLine("${priorityFocus.getValue(priority)}.")
                appendLfLine()
                appendLfLine("| Option | Family | Category | inASA | Unsure | Model | Location |")
                appendLfLine("|---|---|---|---|---|---|---|")
                group.forEach { row ->
                    appendLfLine(
                        "| `${row.option}` | ${row.family} | `${row.category}` | ${row.inAsa} | " +
                            "${if (row.unsure) "yes" else ""} | `${row.modelFile}` `${row.modelType}` | " +
                            "${row.location.replace("|", "\\|")} |",
                    )
                }
                appendLfLine()
            }
        }
}

fun main(args: Array<String>) {
    val check = args.contains("--check")
    val repoRoot = findRepoRoot()
    val rows = Phase3Backlog.build(VerificationMatrix.build(repoRoot))
    val csv = Phase3Backlog.renderCsv(rows)
    val markdown = Phase3Backlog.renderMarkdown(rows)
    val csvPath = repoRoot.resolve("docs/settings-verification-phase3-backlog.csv")
    val markdownPath = repoRoot.resolve("docs/settings-verification-phase3-backlog.md")

    if (check) {
        val stale =
            buildList {
                if (!Files.exists(csvPath) || readUtf8Normalized(csvPath) != csv) {
                    add(repoRoot.relativize(csvPath).toString())
                }
                if (!Files.exists(markdownPath) || readUtf8Normalized(markdownPath) != markdown) {
                    add(repoRoot.relativize(markdownPath).toString())
                }
            }
        if (stale.isNotEmpty()) {
            System.err.println("stale Phase 3 backlog files: ${stale.joinToString(", ")}")
            System.err.println("run: ./gradlew :core:generatePhase3Backlog")
            kotlin.system.exitProcess(1)
        }
        println("Phase 3 backlog is up to date (${rows.size} options)")
        return
    }

    Files.createDirectories(csvPath.parent)
    Files.write(csvPath, csv.toByteArray(StandardCharsets.UTF_8))
    Files.write(markdownPath, markdown.toByteArray(StandardCharsets.UTF_8))
    val summary =
        Phase3Backlog.priorityOrder.joinToString(", ") { priority ->
            "$priority=${rows.count { it.priority == priority }}"
        }
    println("wrote ${csvPath.fileName} and ${markdownPath.fileName} (${rows.size} options: $summary)")
}

private fun findRepoRoot(): Path {
    var current = Path.of("").toAbsolutePath()
    while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
        current = current.parent ?: error("ArkServerOptions.csv not found from current directory")
    }
    return current
}
