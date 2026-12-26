package eu.wynq.arkascendedservermanager.verification

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/**
 * Triage of P0 (`inASA=Unknown`) options against the latest committed runtime discovery
 * snapshot (`docs/settings-runtime-discovery.csv`). It answers two immediate questions:
 * which unknown options already have a direct runtime property on the tested ASA build
 * (V1-loaded evidence), and which have no direct property and need indirect/removed triage.
 */
object Phase3Triage {
    data class RuntimeEvidence(
        val classLabel: String,
        val property: String,
        val type: String,
        val value: String,
        val fieldSource: String,
    ) {
        fun describe(): String {
            val compactValue = value.replace("\r", " ").replace("\n", " ").ifBlank { "<empty>" }
            return "$classLabel.$property=$compactValue ($type, $fieldSource)"
        }
    }

    data class Row(
        val priority: String,
        val family: String,
        val option: String,
        val category: String,
        val inAsa: String,
        val unsure: Boolean,
        val modelType: String,
        val location: String,
        val wikiHint: String,
        val directRuntimeProperty: Boolean,
        val evidence: List<RuntimeEvidence>,
        val nextAction: String,
    ) {
        fun values(): List<String> =
            listOf(
                priority,
                family,
                option,
                category,
                inAsa,
                if (unsure) "yes" else "",
                modelType,
                location,
                if (directRuntimeProperty) "direct-property-observed" else "no-direct-runtime-property",
                evidence.size.toString(),
                evidence.joinToString("; ") { it.describe() },
                wikiHint,
                nextAction,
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
            "model_type",
            "location",
            "runtime_status",
            "evidence_count",
            "runtime_evidence",
            "wiki_usecase",
            "next_action",
        )

    fun readDiscoveryEvidence(csvPath: Path): Map<String, List<RuntimeEvidence>> {
        if (!Files.isRegularFile(csvPath)) return emptyMap()
        val table = VerificationMatrix.parseCsv(Files.readString(csvPath, StandardCharsets.UTF_8))
        if (table.isEmpty()) return emptyMap()
        val header = table.first().map { it.removePrefix("\uFEFF").trim() }

        fun index(name: String) = header.indexOf(name)
        val statusIndex = index("status")
        val matchedOptionIndex = index("matched_option")
        if (statusIndex < 0 || matchedOptionIndex < 0) return emptyMap()
        val classIndex = index("class_label")
        val propertyIndex = index("property")
        val typeIndex = index("type")
        val valueIndex = index("current_value")
        val sourceIndex = index("field_source")
        val result = linkedMapOf<String, MutableList<RuntimeEvidence>>()
        for (columns in table.drop(1)) {
            if (columns.size <= maxOf(statusIndex, matchedOptionIndex)) continue
            if (columns[statusIndex] != "matched") continue
            val matchedOption = columns[matchedOptionIndex]
            if (matchedOption.isBlank()) continue
            val norm = VerificationMatrix.normalizeOptionName(matchedOption)
            val evidence =
                RuntimeEvidence(
                    classLabel = columns.getOrElse(classIndex) { "" },
                    property = columns.getOrElse(propertyIndex) { "" },
                    type = columns.getOrElse(typeIndex) { "" },
                    value = columns.getOrElse(valueIndex) { "" },
                    fieldSource = columns.getOrElse(sourceIndex) { "" },
                )
            result.getOrPut(norm) { mutableListOf() } += evidence
        }
        return result
    }

    fun build(
        matrixRows: List<VerificationMatrix.Row>,
        discoveryEvidence: Map<String, List<RuntimeEvidence>>,
        wikiHints: Map<String, String> = emptyMap(),
    ): List<Row> {
        val rows =
            matrixRows
                .map { row -> row to Phase3Backlog.priorityFor(row) }
                .filter { (_, priority) -> priority.startsWith("P0-") }
                .map { (row, priority) ->
                    val norm = VerificationMatrix.normalizeOptionName(row.name)
                    val evidence = discoveryEvidence[norm].orEmpty()
                    val direct = evidence.isNotEmpty()
                    Row(
                        priority = priority,
                        family = Phase3Backlog.familyFor(row),
                        option = row.name,
                        category = row.category,
                        inAsa = row.inAsa.ifBlank { "(blank)" },
                        unsure = row.unsure,
                        modelType = row.modelType,
                        location = row.location,
                        wikiHint = wikiHints[norm].orEmpty(),
                        directRuntimeProperty = direct,
                        evidence = evidence,
                        nextAction = nextActionFor(row, direct),
                    )
                }
        return rows.sortedWith(
            compareBy<Row>(
                {
                    Phase3Backlog.priorityOrder.indexOf(it.priority).let { index ->
                        if (index <
                            0
                        ) {
                            Int.MAX_VALUE
                        } else {
                            index
                        }
                    }
                },
                {
                    Phase3Backlog.familyOrder.indexOf(it.family).let { index ->
                        if (index <
                            0
                        ) {
                            Int.MAX_VALUE
                        } else {
                            index
                        }
                    }
                },
                { it.option.lowercase(Locale.ROOT) },
            ),
        )
    }

    private fun nextActionFor(
        row: VerificationMatrix.Row,
        direct: Boolean,
    ): String =
        when {
            direct && row.category == "server-effective" ->
                "V1 loaded property observed; add V2 consumer hook/call-site evidence and V3 controlled behavior probe"
            direct && row.category == "launch-only" ->
                "Launch option present in discovery; verify engine parsing/consumption and behavior beyond V1"
            direct && row.category == "external-service" ->
                "Direct property observed; add local mock-service request/response verification"
            row.category == "server-effective" ->
                "No direct scalar property observed; check indirect field/launch/session mapping, rename or removal before deeper probes"
            row.category == "launch-only" ->
                "Launch-only option; verify engine accepts/uses flag and add behavior evidence"
            row.category == "external-service" ->
                "External endpoint option; verify fetch path with a local mock HTTP service"
            else ->
                "Review category, runtime presence and behavior verification target"
        }

    fun readWikiHints(csvPath: Path): Map<String, String> {
        val rows = RuntimeDiscovery.readWikiOptionRows(csvPath)
        val result = linkedMapOf<String, String>()
        for (row in rows) {
            val norm = VerificationMatrix.normalizeOptionName(row.name)
            if (row.info.isNotBlank() && norm !in result) {
                result[norm] = row.info.replace("\r", "").replace("\n", " ")
            }
        }
        return result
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
            val direct = rows.filter { it.directRuntimeProperty }
            val missing = rows.filterNot { it.directRuntimeProperty }
            appendLfLine("# Phase 3 P0 unknown-option triage")
            appendLfLine()
            appendLfLine("Generated by `./gradlew :core:generatePhase3Triage` from the static verification matrix and")
            appendLfLine(
                "the latest committed live reflection discovery snapshot (`docs/settings-runtime-discovery.csv`).",
            )
            appendLfLine("Source snapshot: ARK 102.5 / AsaApi 2.11 disposable server.")
            appendLfLine()
            appendLfLine("## Summary")
            appendLfLine()
            appendLfLine("- P0 options (`inASA=Unknown`): **${rows.size}**")
            appendLfLine("- Direct runtime property observed (V1-loaded evidence): **${direct.size}**")
            appendLfLine("- No direct runtime property (needs indirect/renamed/removed triage): **${missing.size}**")
            appendLfLine()
            appendLfLine("| Priority | Options | Direct property | No direct property |")
            appendLfLine("|---|---:|---:|---:|")
            Phase3Backlog.priorityOrder.take(3).forEach { priority ->
                val group = rows.filter { it.priority == priority }
                if (group.isEmpty()) return@forEach
                appendLfLine(
                    "| `$priority` | ${group.size} | ${group.count { it.directRuntimeProperty }} | " +
                        "${group.count { !it.directRuntimeProperty }} |",
                )
            }
            appendLfLine()
            appendLfLine("## Direct runtime property observed (${direct.size})")
            appendLfLine()
            appendLfLine(
                "These unknown/contentious options already appear as loaded runtime fields on the tested ASA build; next is consumption/behavior evidence (V2/V3).",
            )
            appendLfLine()
            appendLfLine("| Option | Family | Runtime evidence | Next action | Wiki use-case |")
            appendLfLine("|---|---|---|---|---|")
            direct.forEach { row ->
                appendLfLine(
                    "| `${row.option}` | ${row.family} | ${row.evidence.joinToString(
                        "; ",
                    ) { it.describe() }.take(260).replace("|", "\\|")} | " +
                        "${row.nextAction} | ${row.wikiHint.take(160).replace("|", "\\|")} |",
                )
            }
            appendLfLine()
            appendLfLine("## No direct runtime property (${missing.size})")
            appendLfLine()
            appendLfLine("| Option | Category | Family | Location | Next action | Wiki use-case |")
            appendLfLine("|---|---|---|---|---|---|")
            missing.forEach { row ->
                appendLfLine(
                    "| `${row.option}` | `${row.category}` | ${row.family} | ${row.location.replace("|", "\\|")} | " +
                        "${row.nextAction} | ${row.wikiHint.take(160).replace("|", "\\|")} |",
                )
            }
        }
}

fun main(args: Array<String>) {
    val check = args.contains("--check")
    val repoRoot = findTriageRepoRoot()
    val matrix = VerificationMatrix.build(repoRoot)
    val evidence = Phase3Triage.readDiscoveryEvidence(repoRoot.resolve("docs/settings-runtime-discovery.csv"))
    val hints = Phase3Triage.readWikiHints(repoRoot.resolve("ArkServerOptions.csv"))
    val rows = Phase3Triage.build(matrix, evidence, hints)
    val csv = Phase3Triage.renderCsv(rows)
    val markdown = Phase3Triage.renderMarkdown(rows)
    val csvPath = repoRoot.resolve("docs/settings-verification-p0-triage.csv")
    val markdownPath = repoRoot.resolve("docs/settings-verification-p0-triage.md")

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
            System.err.println("stale P0 triage files: ${stale.joinToString(", ")}")
            System.err.println("run: ./gradlew :core:generatePhase3Triage")
            kotlin.system.exitProcess(1)
        }
        println("Phase 3 P0 triage is up to date (${rows.size} options)")
        return
    }

    Files.createDirectories(csvPath.parent)
    Files.write(csvPath, csv.toByteArray(StandardCharsets.UTF_8))
    Files.write(markdownPath, markdown.toByteArray(StandardCharsets.UTF_8))
    println(
        "wrote ${csvPath.fileName} and ${markdownPath.fileName}: ${rows.size} P0 options, " +
            "${rows.count { it.directRuntimeProperty }} with direct runtime property, " +
            "${rows.count { !it.directRuntimeProperty }} without",
    )
}

private fun findTriageRepoRoot(): Path {
    var current = Path.of("").toAbsolutePath()
    while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
        current = current.parent ?: error("ArkServerOptions.csv not found from current directory")
    }
    return current
}
