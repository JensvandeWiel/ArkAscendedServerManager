package eu.wynq.arkascendedservermanager.core.verification

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/**
 * Builds the Phase 3 per-option evidence ledger from:
 * - the static verification matrix,
 * - the committed live reflection discovery (V1 loaded evidence),
 * - sanitized live hook evidence (`ark-102.5-phase3-hooks.json`) for V2 hook observation,
 * - documented V3 findings.
 *
 * It never fabricates V3 behavior proof: options without a controlled behavior probe are
 * marked `behavior-probe-required` or `planned`.
 */
object Phase3Evidence {
    data class HookObservation(
        val hookId: String,
        val family: String,
        val value: String,
        val classes: String,
    ) {
        fun describe(): String = "$hookId (${if (classes.isBlank()) "?" else classes})=$value"
    }

    data class Finding(
        val option: String,
        val status: String,
        val evidence: String,
    )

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
        val v1Status: String,
        val v1Evidence: String,
        val v2Status: String,
        val v2Hooks: String,
        val v2Evidence: String,
        val v3Status: String,
        val v3Evidence: String,
        val nextStep: String,
    ) {
        fun values(): List<String> = listOf(
            priority,
            family,
            option,
            category,
            inAsa,
            if (unsure) "yes" else "",
            implemented,
            modelFile,
            modelType,
            v1Status,
            v1Evidence,
            v2Status,
            v2Hooks,
            v2Evidence,
            v3Status,
            v3Evidence,
            nextStep,
        )
    }

    val csvHeader = listOf(
        "priority",
        "system_family",
        "option",
        "category",
        "inASA",
        "unsure",
        "implemented",
        "model_file",
        "model_type",
        "v1_status",
        "v1_evidence",
        "v2_status",
        "v2_hooks",
        "v2_evidence",
        "v3_status",
        "v3_evidence",
        "next_step",
    )

    data class HookEvidence(
        val arkVersion: String,
        val asaApiVersion: String,
        val collectedAt: String,
        val hooks: List<ObservedHook>,
        val v2ByOption: Map<String, List<HookObservation>>,
        val configuredOptions: Set<String>,
    )

    data class ObservedHook(
        val id: String,
        val symbol: String,
        val signature: String,
        val family: String,
        val observed: Boolean,
        val classes: List<String>,
        val optionNames: List<String>,
    )

    fun readHookEvidence(path: Path): HookEvidence {
        if (!Files.isRegularFile(path)) {
            return HookEvidence("", "", "", emptyList(), emptyMap(), emptySet())
        }
        val root = Json.parseToJsonElement(Files.readString(path, StandardCharsets.UTF_8)).jsonObject
        val hooks = mutableListOf<ObservedHook>()
        val v2Map = linkedMapOf<String, MutableList<HookObservation>>()
        val configured = linkedSetOf<String>()
        root["hooks"]?.jsonArray.orEmpty().forEach { element ->
            val hook = element.jsonObject
            val id = hook["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val options = hook["options"]?.jsonObject.orEmpty()
            val observed = hook["observed"]?.jsonPrimitive?.booleanOrNull == true
            val classes = hook["classes"]?.jsonArray.orEmpty()
                .mapNotNull { it.jsonPrimitive.contentOrNull }.joinToString(", ")
            val optionNames = options.keys.sorted()
            optionNames.forEach { configured += VerificationMatrix.normalizeOptionName(it) }
            hooks += ObservedHook(
                id = id,
                symbol = hook["symbol"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                signature = hook["signature"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                family = hook["family"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                observed = observed,
                classes = classes.split(", ").filter { it.isNotBlank() },
                optionNames = optionNames,
            )
            if (observed) {
                for ((option, value) in options) {
                    val norm = VerificationMatrix.normalizeOptionName(option)
                    v2Map.getOrPut(norm) { mutableListOf() } += HookObservation(
                        hookId = id,
                        family = hook["family"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        value = jsonDisplay(value),
                        classes = classes,
                    )
                }
            }
        }
        return HookEvidence(
            arkVersion = root["ark_version"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            asaApiVersion = root["asa_api_version"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            collectedAt = root["collected_at"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            hooks = hooks,
            v2ByOption = v2Map,
            configuredOptions = configured,
        )
    }

    fun readFindings(path: Path): Map<String, Finding> {
        if (!Files.isRegularFile(path)) return emptyMap()
        val array = Json.parseToJsonElement(Files.readString(path, StandardCharsets.UTF_8)).jsonArray
        val result = linkedMapOf<String, Finding>()
        for (element in array) {
            val obj = element.jsonObject
            val option = obj["option"]?.jsonPrimitive?.contentOrNull ?: continue
            result[VerificationMatrix.normalizeOptionName(option)] = Finding(
                option = option,
                status = obj["status"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                evidence = obj["evidence"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
        }
        return result
    }

    fun build(
        matrixRows: List<VerificationMatrix.Row>,
        directEvidence: Map<String, List<Phase3Triage.RuntimeEvidence>>,
        hooks: HookEvidence,
        findings: Map<String, Finding>,
    ): List<Row> {
        val rows = matrixRows.map { row ->
            val norm = VerificationMatrix.normalizeOptionName(row.name)
            val runtimeEvidence = directEvidence[norm].orEmpty()
            val v1Status: String
            val v1Evidence: String
            when {
                row.category == "launch-only" -> {
                    v1Status = "launch-line-verified"
                    v1Evidence = "verified by LaunchArgumentVerifier against startup.bat + live command line (189/189 live run)"
                }
                row.category == "client-only" && runtimeEvidence.isNotEmpty() -> {
                    v1Status = "runtime-property-observed"
                    v1Evidence = summarizeEvidence(runtimeEvidence)
                }
                row.category == "client-only" -> {
                    v1Status = "manual-client-required"
                    v1Evidence = "client-only option; not a server scalar property"
                }
                runtimeEvidence.isNotEmpty() -> {
                    v1Status = "loaded-observed"
                    v1Evidence = summarizeEvidence(runtimeEvidence)
                }
                else -> {
                    v1Status = "not-observed-direct"
                    v1Evidence = "no direct runtime property in live discovery snapshot"
                }
            }

            val hookObs = hooks.v2ByOption[norm].orEmpty()
            val configured = norm in hooks.configuredOptions
            val v2Status: String
            when {
                hookObs.isNotEmpty() -> v2Status = "hook-observed"
                configured -> v2Status = "hook-configured-unobserved"
                row.category == "external-service" -> v2Status = "mock-service-required"
                row.category == "client-only" -> v2Status = "manual-client-required"
                row.category == "launch-only" -> v2Status = "planned-engine-parser-probe"
                row.implemented == "app-only" -> v2Status = "app-only-no-server-behavior"
                else -> v2Status = "planned-family-probe"
            }
            val v2Hooks = hookObs.map { it.hookId }.distinct().joinToString(", ")
            val v2Evidence = if (hookObs.isEmpty()) {
                if (configured) "listed in phase3 hook manifest but not resolved by an observed event"
                else "no hook evidence yet"
            } else {
                hookObs.joinToString("; ") { it.describe() }
            }

            val finding = findings[norm]
            val v3Status: String
            val v3Evidence: String
            when {
                finding != null -> {
                    v3Status = finding.status
                    v3Evidence = finding.evidence
                }
                row.category == "client-only" -> {
                    v3Status = "manual-client-required"
                    v3Evidence = "requires a real client check; do not claim server-side V3"
                }
                row.category == "external-service" -> {
                    v3Status = "mock-service-required"
                    v3Evidence = "verify against local mock HTTP endpoint"
                }
                row.category == "launch-only" -> {
                    v3Status = "planned-engine-behavior-probe"
                    v3Evidence = "launch-line V1 verified; engine consumption/behavior probe pending"
                }
                row.implemented == "app-only" -> {
                    v3Status = "not-server-option"
                    v3Evidence = "AASM-only/helper option"
                }
                hookObs.isNotEmpty() -> {
                    v3Status = "behavior-probe-required"
                    v3Evidence = "V2 hook event observed; controlled V3 behavior assertion pending"
                }
                else -> {
                    v3Status = "planned"
                    v3Evidence = "no V2/V3 evidence yet"
                }
            }

            val nextStep = nextStepFor(row, v1Status, v2Status, v3Status, hookObs)
            Row(
                priority = Phase3Backlog.priorityFor(row),
                family = Phase3Backlog.familyFor(row),
                option = row.name,
                category = row.category,
                inAsa = row.inAsa.ifBlank { "(blank)" },
                unsure = row.unsure,
                implemented = row.implemented,
                modelFile = row.modelFile,
                modelType = row.modelType,
                v1Status = v1Status,
                v1Evidence = v1Evidence,
                v2Status = v2Status,
                v2Hooks = v2Hooks,
                v2Evidence = v2Evidence,
                v3Status = v3Status,
                v3Evidence = v3Evidence,
                nextStep = nextStep,
            )
        }
        return rows.sortedWith(
            compareBy<Row>(
                { Phase3Backlog.priorityOrder.indexOf(it.priority).let { i -> if (i < 0) Int.MAX_VALUE else i } },
                { Phase3Backlog.familyOrder.indexOf(it.family).let { i -> if (i < 0) Int.MAX_VALUE else i } },
                { it.option.lowercase(Locale.ROOT) },
            ),
        )
    }

    private fun summarizeEvidence(evidence: List<Phase3Triage.RuntimeEvidence>): String =
        evidence.joinToString("; ") { it.describe() }.take(400)

    private fun nextStepFor(
        row: VerificationMatrix.Row,
        v1: String,
        v2: String,
        v3: String,
        hookObs: List<HookObservation>,
    ): String = when {
        v3.contains("finding") -> "Resolve documented finding with native/behavior analysis"
        v2 == "hook-observed" -> "Add controlled V3 behavior probe for hook ${hookObs.first().hookId} option family ${hookObs.first().family}"
        row.category == "client-only" -> "Manual client checklist after server V1"
        row.category == "external-service" -> "Add local mock HTTP service probe"
        row.category == "launch-only" -> "Add engine parser/behavior probe after launch-line V1"
        row.implemented == "app-only" -> "Confirm no server option expected"
        v1 == "not-observed-direct" -> "Confirm indirect mapping/rename/removal first"
        else -> "Add V2 hook and V3 behavior probe for ${Phase3Backlog.familyFor(row)}"
    }

    fun renderCsv(rows: List<Row>): String = buildString {
        append(csvHeader.joinToString(",") { VerificationMatrix.csvEscape(it) }).append("\r\n")
        rows.forEach { row ->
            append(row.values().joinToString(",") { VerificationMatrix.csvEscape(it) }).append("\r\n")
        }
    }

    fun renderMarkdown(rows: List<Row>, hooks: HookEvidence): String = buildString {
        val v1Counts = rows.groupingBy { it.v1Status }.eachCount()
        val v2Counts = rows.groupingBy { it.v2Status }.eachCount()
        val v3Counts = rows.groupingBy { it.v3Status }.eachCount()
        val hookCoveredFamilies = rows.filter { it.v2Status == "hook-observed" }
            .map { it.family }.distinct().sortedBy { Phase3Backlog.familyOrder.indexOf(it) }
        val allFamilies = Phase3Backlog.familyOrder.filter { family -> rows.any { it.family == family } }
        val missingFamilies = allFamilies.filterNot { it in hookCoveredFamilies }
        appendLine("# Phase 3 verification evidence ledger")
        appendLine()
        appendLine("Generated by `./gradlew :core:generatePhase3Evidence` from the matrix, live discovery snapshot,")
        appendLine("sanitized live hook evidence (`tools/verification/evidence/ark-102.5-phase3-hooks.json`) and documented findings.")
        appendLine()
        if (hooks.arkVersion.isNotBlank()) {
            appendLine("Evidence source: ARK `${hooks.arkVersion}`, AsaApi `${hooks.asaApiVersion}`, collected `${hooks.collectedAt}`.")
            appendLine()
        }
        appendLine("V3 is never inferred from a hook event alone: options without a controlled behavior probe remain `planned` / `behavior-probe-required`.")
        appendLine()
        appendLine("## Summary")
        appendLine()
        appendLine("- Total options: **${rows.size}**")
        appendLine("- V1: " + v1Counts.entries.joinToString(", ") { "`${it.key}`=${it.value}" })
        appendLine("- V2: " + v2Counts.entries.joinToString(", ") { "`${it.key}`=${it.value}" })
        appendLine("- V3: " + v3Counts.entries.joinToString(", ") { "`${it.key}`=${it.value}" })
        appendLine("- Hook manifest: **${hooks.hooks.count { it.observed }}/${hooks.hooks.size}** hooks observed")
        appendLine("- Families with observed V2 hook options: **${hookCoveredFamilies.size}/${allFamilies.size}**")
        appendLine()
        appendLine("### Observed hooks")
        appendLine()
        appendLine("| Hook | Family | Symbol | Observed | Classes | Options resolved |")
        appendLine("|---|---|---|---|---|---|")
        hooks.hooks.forEach { hook ->
            appendLine(
                "| `${hook.id}` | ${hook.family} | `${hook.symbol}` | ${if (hook.observed) "yes" else "no"} | " +
                    "${hook.classes.joinToString(", ").ifBlank { "-" }} | " +
                    "${hook.optionNames.joinToString(", ").ifBlank { "-" }} |",
            )
        }
        appendLine()
        appendLine("### Families without observed V2 hook coverage")
        appendLine()
        appendLine(missingFamilies.joinToString(", ").ifBlank { "none" })
        appendLine()
        appendLine("## V3 findings")
        appendLine()
        appendLine("| Option | Status | Evidence |")
        appendLine("|---|---|---|")
        rows.filter { it.v3Status.contains("finding") }.forEach { row ->
            appendLine("| `${row.option}` | `${row.v3Status}` | ${row.v3Evidence.replace("|", "\\|")} |")
        }
        appendLine()
        appendLine("## Options with observed V2 hook evidence")
        appendLine()
        appendLine("| Option | Priority | Family | V1 | V2 hooks | V2 evidence | V3 status |")
        appendLine("|---|---|---|---|---|---|---|")
        rows.filter { it.v2Status == "hook-observed" }.forEach { row ->
            appendLine(
                "| `${row.option}` | `${row.priority}` | ${row.family} | ${row.v1Status} | " +
                    "${row.v2Hooks} | ${row.v2Evidence.take(180).replace("|", "\\|")} | ${row.v3Status} |",
            )
        }
        appendLine()
        appendLine("## P0 unknown options without observed V2 hook evidence")
        appendLine()
        appendLine("| Option | Category | Family | V1 | V2 status | Next step |")
        appendLine("|---|---|---|---|---|---|")
        rows.filter { it.priority.startsWith("P0-") && it.v2Status != "hook-observed" && it.category == "server-effective" }.forEach { row ->
            appendLine(
                "| `${row.option}` | `${row.category}` | ${row.family} | `${row.v1Status}` | " +
                    "`${row.v2Status}` | ${row.nextStep} |",
            )
        }
    }
}

private fun jsonDisplay(value: JsonElement): String = when (value) {
    is JsonPrimitive -> value.contentOrNull ?: value.toString()
    is JsonArray -> value.joinToString(prefix = "[", postfix = "]") { jsonDisplay(it) }
    is JsonObject -> value.toString()
}

fun main(args: Array<String>) {
    val check = args.contains("--check")
    val repoRoot = findEvidenceRepoRoot()
    val matrix = VerificationMatrix.build(repoRoot)
    val discovery = Phase3Triage.readDiscoveryEvidence(repoRoot.resolve("docs/settings-runtime-discovery.csv"))
    val hooks = Phase3Evidence.readHookEvidence(repoRoot.resolve("tools/verification/evidence/ark-102.5-phase3-hooks.json"))
    val findings = Phase3Evidence.readFindings(repoRoot.resolve("tools/verification/evidence/ark-102.5-known-findings.json"))
    val rows = Phase3Evidence.build(matrix, discovery, hooks, findings)
    val csv = Phase3Evidence.renderCsv(rows)
    val markdown = Phase3Evidence.renderMarkdown(rows, hooks)
    val csvPath = repoRoot.resolve("docs/settings-verification-phase3-evidence.csv")
    val markdownPath = repoRoot.resolve("docs/settings-verification-phase3-evidence.md")

    if (check) {
        val stale = buildList {
            if (!Files.exists(csvPath) || String(Files.readAllBytes(csvPath), StandardCharsets.UTF_8) != csv) {
                add(repoRoot.relativize(csvPath).toString())
            }
            if (!Files.exists(markdownPath) || String(Files.readAllBytes(markdownPath), StandardCharsets.UTF_8) != markdown) {
                add(repoRoot.relativize(markdownPath).toString())
            }
        }
        if (stale.isNotEmpty()) {
            System.err.println("stale Phase 3 evidence files: ${stale.joinToString(", ")}")
            System.err.println("run: ./gradlew :core:generatePhase3Evidence")
            kotlin.system.exitProcess(1)
        }
        println("Phase 3 evidence ledger is up to date (${rows.size} options)")
        return
    }

    Files.createDirectories(csvPath.parent)
    Files.write(csvPath, csv.toByteArray(StandardCharsets.UTF_8))
    Files.write(markdownPath, markdown.toByteArray(StandardCharsets.UTF_8))
    val counts = rows.groupingBy { it.v2Status }.eachCount()
    println("wrote ${csvPath.fileName} and ${markdownPath.fileName}: ${rows.size} options, V2 ${counts}")
}

private fun findEvidenceRepoRoot(): Path {
    var current = Path.of("").toAbsolutePath()
    while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
        current = current.parent ?: error("ArkServerOptions.csv not found from current directory")
    }
    return current
}
