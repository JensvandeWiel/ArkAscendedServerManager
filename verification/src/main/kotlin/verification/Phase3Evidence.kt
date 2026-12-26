package eu.wynq.arkascendedservermanager.verification

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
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

    data class V3CaseResult(
        val id: String,
        val family: String,
        val options: List<String>,
        val verdict: String,
        val baselineReturn: Double?,
        val mutatedReturn: Double?,
        val ratio: Double?,
        val restored: Boolean,
        val error: String?,
    ) {
        fun describe(): String =
            buildString {
                append(id)
                append(": ")
                append(verdict)
                append(" (baseline=")
                append(baselineReturn)
                append(", mutated=")
                append(mutatedReturn)
                if (ratio != null) append(", ratio=$ratio")
                append(", restored=")
                append(restored)
                if (!error.isNullOrBlank()) append(", error=$error")
                append(")")
            }
    }

    data class ClosureInfo(
        val id: String,
        val option: String,
        val category: String,
        val reason: String,
        val summary: String,
        val proofPath: String,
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
        val gateStatus: String,
        val nextStep: String,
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
                v1Status,
                v1Evidence,
                v2Status,
                v2Hooks,
                v2Evidence,
                v3Status,
                v3Evidence,
                gateStatus,
                nextStep,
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
            "v1_status",
            "v1_evidence",
            "v2_status",
            "v2_hooks",
            "v2_evidence",
            "v3_status",
            "v3_evidence",
            "phase3_gate",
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
            val classes =
                hook["classes"]
                    ?.jsonArray
                    .orEmpty()
                    .mapNotNull { it.jsonPrimitive.contentOrNull }
                    .joinToString(", ")
            val optionNames = options.keys.sorted()
            optionNames.forEach { configured += VerificationMatrix.normalizeOptionName(it) }
            hooks +=
                ObservedHook(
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
                    v2Map.getOrPut(norm) { mutableListOf() } +=
                        HookObservation(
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
            result[VerificationMatrix.normalizeOptionName(option)] =
                Finding(
                    option = option,
                    status = obj["status"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    evidence = obj["evidence"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                )
        }
        return result
    }

    fun readV3Probes(path: Path): Map<String, List<V3CaseResult>> {
        if (!Files.isRegularFile(path)) return emptyMap()
        val root = Json.parseToJsonElement(Files.readString(path, StandardCharsets.UTF_8)).jsonObject
        val result = linkedMapOf<String, MutableList<V3CaseResult>>()
        root["cases"]?.jsonArray.orEmpty().forEach { element ->
            val obj = element.jsonObject
            val case =
                V3CaseResult(
                    id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    family = obj["family"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    options = obj["options"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull },
                    verdict = obj["verdict"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    baselineReturn = parseOptionalDouble(obj["baseline_return"]),
                    mutatedReturn = parseOptionalDouble(obj["mutated_return"]),
                    ratio = parseOptionalDouble(obj["ratio"]),
                    restored = obj["restored"]?.jsonPrimitive?.booleanOrNull == true,
                    error = obj["error"]?.jsonPrimitive?.contentOrNull,
                )
            for (option in case.options) {
                result.getOrPut(VerificationMatrix.normalizeOptionName(option)) { mutableListOf() } += case
            }
        }
        return result
    }

    private fun parseOptionalDouble(element: JsonElement?): Double? {
        if (element == null) return null
        return runCatching { element.jsonPrimitive.doubleOrNull }.getOrNull()
    }

    fun readClosures(path: Path): Map<String, ClosureInfo> {
        if (!Files.isRegularFile(path)) return emptyMap()
        val root = Json.parseToJsonElement(Files.readString(path, StandardCharsets.UTF_8)).jsonObject
        val result = linkedMapOf<String, ClosureInfo>()
        root["closures"]?.jsonArray.orEmpty().forEach { element ->
            val obj = element.jsonObject
            val options = obj["options"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull }
            val category = obj["category"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val proofPath =
                obj["proof_ref"]
                    ?.jsonObject
                    ?.get("path")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    .orEmpty()
            val closure =
                ClosureInfo(
                    id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    option = options.firstOrNull().orEmpty(),
                    category = category,
                    reason = obj["reason"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    summary = obj["summary"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    proofPath = proofPath,
                )
            for (option in options) {
                result["$category|${VerificationMatrix.normalizeOptionName(option)}"] = closure
            }
        }
        return result
    }

    fun build(
        matrixRows: List<VerificationMatrix.Row>,
        directEvidence: Map<String, List<Phase3Triage.RuntimeEvidence>>,
        hooks: HookEvidence,
        findings: Map<String, Finding>,
        v3Probes: Map<String, List<V3CaseResult>> = emptyMap(),
        closures: Map<String, ClosureInfo> = emptyMap(),
    ): List<Row> {
        val rows =
            matrixRows.map { row ->
                val norm = VerificationMatrix.normalizeOptionName(row.name)
                val runtimeEvidence = directEvidence[norm].orEmpty()
                val v1Status: String
                val v1Evidence: String
                when {
                    row.category == "launch-only" -> {
                        v1Status = "launch-line-verified"
                        v1Evidence =
                            "verified by LaunchArgumentVerifier against startup.bat + live command line (189/189 live run)"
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
                val v2Evidence =
                    if (hookObs.isEmpty()) {
                        if (configured) {
                            "listed in phase3 hook manifest but not resolved by an observed event"
                        } else {
                            "no hook evidence yet"
                        }
                    } else {
                        hookObs.joinToString("; ") { it.describe() }
                    }

                val finding = findings[norm]
                val caseResults = v3Probes[norm].orEmpty()
                val passingCase = caseResults.firstOrNull { it.verdict == "pass" && it.restored }
                val failedCase = caseResults.firstOrNull { it.verdict == "fail" }
                val closure = closures["${row.category}|$norm"]
                val v3Status: String
                val v3Evidence: String
                when {
                    finding != null -> {
                        v3Status = finding.status
                        v3Evidence = finding.evidence
                    }
                    passingCase != null -> {
                        v3Status = "verified-effective"
                        v3Evidence = "${passingCase.describe()} [controlled mutation -> engine getter/behavior probe]"
                    }
                    failedCase != null -> {
                        v3Status = "probe-fail-finding"
                        v3Evidence = failedCase.describe()
                    }
                    closure != null -> {
                        v3Status =
                            when (closure.reason) {
                                "client-only" -> "closed-client-only"
                                "external-service-mock-required" -> "closed-external-service"
                                "app-only-not-server-option" -> "closed-app-only"
                                else -> "closed-documented"
                            }
                        v3Evidence = "${closure.id}: ${closure.summary} [proof: ${closure.proofPath}]"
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

                val priority = Phase3Backlog.priorityFor(row)
                val gateClosed =
                    v3Status in
                        setOf(
                            "verified-effective",
                            "closed-client-only",
                            "closed-external-service",
                            "closed-app-only",
                            "not-server-option",
                        )
                val gateStatus =
                    when {
                        priority.startsWith(
                            "P0",
                        ) ||
                            priority.startsWith("P1") -> if (gateClosed) "closed" else "blocked"
                        else -> "not-in-p0-p1-gate"
                    }
                val nextStep = nextStepFor(row, v1Status, v2Status, v3Status, hookObs)
                Row(
                    priority = priority,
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
                    gateStatus = gateStatus,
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
    ): String =
        when {
            v3 == "verified-effective" -> "Keep regression probe in Phase 4/5; no open V3 work for this option"
            v3.contains(
                "finding",
            ) ||
                v3 == "probe-fail-finding" -> "Resolve documented finding with native/behavior analysis"
            v3 == "closed-client-only" -> "Run manual real-client checklist (server-side V3 not applicable)"
            v3 == "closed-external-service" -> "Run local mock HTTP service checklist (gameplay V3 not applicable)"
            v3 == "closed-app-only" -> "Confirm app-only helper emits no ASA server option"
            v2 == "hook-observed" ->
                "Add controlled V3 behavior probe for hook ${hookObs.first().hookId} " +
                    "option family ${hookObs.first().family}"
            row.category == "client-only" -> "Manual client checklist after server V1"
            row.category == "external-service" -> "Add local mock HTTP service probe"
            row.category == "launch-only" -> "Add engine parser/behavior probe after launch-line V1"
            row.implemented == "app-only" -> "Confirm no server option expected"
            v1 == "not-observed-direct" -> "Confirm indirect mapping/rename/removal first"
            else -> "Add V2 hook and V3 behavior probe for ${Phase3Backlog.familyFor(row)}"
        }

    fun renderCsv(rows: List<Row>): String =
        buildString {
            append(csvHeader.joinToString(",") { VerificationMatrix.csvEscape(it) }).append('\n')
            rows.forEach { row ->
                append(row.values().joinToString(",") { VerificationMatrix.csvEscape(it) }).append('\n')
            }
        }

    fun renderMarkdown(
        rows: List<Row>,
        hooks: HookEvidence,
    ): String =
        buildString {
            val v1Counts = rows.groupingBy { it.v1Status }.eachCount()
            val v2Counts = rows.groupingBy { it.v2Status }.eachCount()
            val v3Counts = rows.groupingBy { it.v3Status }.eachCount()
            val gateCounts = rows.groupingBy { it.gateStatus }.eachCount()
            val blockers = rows.filter { it.gateStatus == "blocked" }
            val hookCoveredFamilies =
                rows
                    .filter { it.v2Status == "hook-observed" }
                    .map { it.family }
                    .distinct()
                    .sortedBy { Phase3Backlog.familyOrder.indexOf(it) }
            val allFamilies = Phase3Backlog.familyOrder.filter { family -> rows.any { it.family == family } }
            val missingFamilies = allFamilies.filterNot { it in hookCoveredFamilies }
            val v3VerifiedFamilies =
                rows
                    .filter { it.v3Status == "verified-effective" }
                    .map { it.family }
                    .distinct()
                    .sortedBy { Phase3Backlog.familyOrder.indexOf(it) }
            val gateVerdict = if (blockers.isEmpty()) "PASS" else "BLOCKED"
            appendLfLine("# Phase 3 verification evidence ledger")
            appendLfLine()
            appendLfLine(
                "Generated by `./gradlew :core:generatePhase3Evidence` from the matrix, live discovery snapshot,",
            )
            appendLfLine("sanitized live hook evidence (`tools/verification/evidence/ark-102.5-phase3-hooks.json`),")
            appendLfLine(
                "V3 probe results (`ark-102.5-v3-probes.json`), closures (`phase3-closures.json`) and documented findings.",
            )
            appendLfLine()
            if (hooks.arkVersion.isNotBlank()) {
                appendLfLine(
                    "Evidence source: ARK `${hooks.arkVersion}`, AsaApi `${hooks.asaApiVersion}`, collected `${hooks.collectedAt}`.",
                )
                appendLfLine()
            }
            appendLfLine(
                "V3 is never inferred from a hook event alone: only executed controlled mutation/probe cases marked `pass` with restored fields count as `verified-effective`.",
            )
            appendLfLine()
            appendLfLine("## Phase 3 gate: **$gateVerdict**")
            appendLfLine()
            appendLfLine("- P0/P1 blockers: **${blockers.size}**")
            for (priority in Phase3Backlog.priorityOrder.filter { it.startsWith("P0") || it.startsWith("P1") }) {
                val group = rows.filter { it.priority == priority }
                if (group.isEmpty()) continue
                appendLfLine(
                    "- `$priority`: **${group.count { it.gateStatus == "blocked" }}** blocked / ${group.size} total",
                )
            }
            val verifiedFamiliesLabel = v3VerifiedFamilies.joinToString(", ").ifBlank { "none" }
            appendLfLine(
                "- V3 verified-effective families: " +
                    "**${v3VerifiedFamilies.size}/${allFamilies.size}** ($verifiedFamiliesLabel)",
            )
            appendLfLine()
            appendLfLine("## Summary")
            appendLfLine()
            appendLfLine("- Total options: **${rows.size}**")
            appendLfLine("- V1: " + v1Counts.entries.joinToString(", ") { "`${it.key}`=${it.value}" })
            appendLfLine("- V2: " + v2Counts.entries.joinToString(", ") { "`${it.key}`=${it.value}" })
            appendLfLine("- V3: " + v3Counts.entries.joinToString(", ") { "`${it.key}`=${it.value}" })
            appendLfLine("- Gate: " + gateCounts.entries.joinToString(", ") { "`${it.key}`=${it.value}" })
            appendLfLine("- Hook manifest: **${hooks.hooks.count { it.observed }}/${hooks.hooks.size}** hooks observed")
            appendLfLine(
                "- Families with observed V2 hook options: **${hookCoveredFamilies.size}/${allFamilies.size}**",
            )
            appendLfLine()
            appendLfLine("### Observed hooks")
            appendLfLine()
            appendLfLine("| Hook | Family | Symbol | Observed | Classes | Options resolved |")
            appendLfLine("|---|---|---|---|---|---|")
            hooks.hooks.forEach { hook ->
                appendLfLine(
                    "| `${hook.id}` | ${hook.family} | `${hook.symbol}` | ${if (hook.observed) "yes" else "no"} | " +
                        "${hook.classes.joinToString(", ").ifBlank { "-" }} | " +
                        "${hook.optionNames.joinToString(", ").ifBlank { "-" }} |",
                )
            }
            appendLfLine()
            appendLfLine("### Families without observed V2 hook coverage")
            appendLfLine()
            appendLfLine(missingFamilies.joinToString(", ").ifBlank { "none" })
            appendLfLine()
            appendLfLine("## V3 verified-effective options")
            appendLfLine()
            appendLfLine("| Option | Family | V3 evidence |")
            appendLfLine("|---|---|---|")
            rows.filter { it.v3Status == "verified-effective" }.forEach { row ->
                appendLfLine("| `${row.option}` | ${row.family} | ${row.v3Evidence.replace("|", "\\|")} |")
            }
            appendLfLine()
            appendLfLine("## V3 closures (documented non-server rows)")
            appendLfLine()
            appendLfLine("| Option | Category | V3 status | Proof / reason |")
            appendLfLine("|---|---|---|---|")
            rows.filter { it.v3Status.startsWith("closed-") }.forEach { row ->
                appendLfLine(
                    "| `${row.option}` | `${row.category}` | `${row.v3Status}` | " +
                        "${row.v3Evidence.take(220).replace("|", "\\|")} |",
                )
            }
            appendLfLine()
            appendLfLine("## V3 findings")
            appendLfLine()
            appendLfLine("| Option | Status | Evidence |")
            appendLfLine("|---|---|---|")
            rows.filter { it.v3Status.contains("finding") }.forEach { row ->
                appendLfLine("| `${row.option}` | `${row.v3Status}` | ${row.v3Evidence.replace("|", "\\|")} |")
            }
            appendLfLine()
            appendLfLine("## Options with observed V2 hook evidence")
            appendLfLine()
            appendLfLine("| Option | Priority | Family | V1 | V2 hooks | V2 evidence | V3 status |")
            appendLfLine("|---|---|---|---|---|---|---|")
            rows.filter { it.v2Status == "hook-observed" }.forEach { row ->
                appendLfLine(
                    "| `${row.option}` | `${row.priority}` | ${row.family} | ${row.v1Status} | " +
                        "${row.v2Hooks} | ${row.v2Evidence.take(180).replace("|", "\\|")} | ${row.v3Status} |",
                )
            }
            appendLfLine()
            appendLfLine("## P0 unknown options without observed V2 hook evidence")
            appendLfLine()
            appendLfLine("| Option | Category | Family | V1 | V2 status | Next step |")
            appendLfLine("|---|---|---|---|---|---|")
            rows
                .filter {
                    it.priority.startsWith("P0-") &&
                        it.v2Status != "hook-observed" &&
                        it.category == "server-effective"
                }.forEach { row ->
                    appendLfLine(
                        "| `${row.option}` | `${row.category}` | ${row.family} | `${row.v1Status}` | " +
                            "`${row.v2Status}` | ${row.nextStep} |",
                    )
                }
            appendLfLine()
            appendLfLine("## P0/P1 gate blockers")
            appendLfLine()
            appendLfLine("| Priority | Option | Category | Family | V1 | V2 | V3 | Gate | Next step |")
            appendLfLine("|---|---|---|---|---|---|---|---|---|")
            rows.filter { it.gateStatus == "blocked" }.take(220).forEach { row ->
                appendLfLine(
                    "| `${row.priority}` | `${row.option}` | `${row.category}` | ${row.family} | " +
                        "`${row.v1Status}` | `${row.v2Status}` | `${row.v3Status}` | `blocked` | ${row.nextStep} |",
                )
            }
        }
}

private fun jsonDisplay(value: JsonElement): String =
    when (value) {
        is JsonPrimitive -> value.contentOrNull ?: value.toString()
        is JsonArray -> value.joinToString(prefix = "[", postfix = "]") { jsonDisplay(it) }
        is JsonObject -> value.toString()
    }

fun main(args: Array<String>) {
    val check = args.contains("--check")
    val repoRoot = findEvidenceRepoRoot()
    val matrix = VerificationMatrix.build(repoRoot)
    val discovery = Phase3Triage.readDiscoveryEvidence(repoRoot.resolve("docs/settings-runtime-discovery.csv"))
    val hooks =
        Phase3Evidence.readHookEvidence(
            repoRoot.resolve("tools/verification/evidence/ark-102.5-phase3-hooks.json"),
        )
    val findings =
        Phase3Evidence.readFindings(
            repoRoot.resolve("tools/verification/evidence/ark-102.5-known-findings.json"),
        )
    val v3Probes = Phase3Evidence.readV3Probes(repoRoot.resolve("tools/verification/evidence/ark-102.5-v3-probes.json"))
    val closures = Phase3Evidence.readClosures(repoRoot.resolve("tools/verification/evidence/phase3-closures.json"))
    val rows = Phase3Evidence.build(matrix, discovery, hooks, findings, v3Probes, closures)
    val csv = Phase3Evidence.renderCsv(rows)
    val markdown = Phase3Evidence.renderMarkdown(rows, hooks)
    val csvPath = repoRoot.resolve("docs/settings-verification-phase3-evidence.csv")
    val markdownPath = repoRoot.resolve("docs/settings-verification-phase3-evidence.md")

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
    println("wrote ${csvPath.fileName} and ${markdownPath.fileName}: ${rows.size} options, V2 $counts")
}

private fun findEvidenceRepoRoot(): Path {
    var current = Path.of("").toAbsolutePath()
    while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
        current = current.parent ?: error("ArkServerOptions.csv not found from current directory")
    }
    return current
}
