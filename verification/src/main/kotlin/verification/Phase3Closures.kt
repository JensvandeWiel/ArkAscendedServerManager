package eu.wynq.arkascendedservermanager.verification

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/**
 * Generates structured Phase 3 closure records for options that are intentionally not
 * server-side V3 verifiable: client-only (manual client), external-service (mock HTTP),
 * and app-only helpers (not server options). It also writes the manual/mock checklist
 * documents referenced by the closures. Unresolved other options never receive a closure.
 */
object Phase3Closures {
    data class Closure(
        val id: String,
        val option: String,
        val category: String,
        val family: String,
        val reason: String,
        val summary: String,
        val proofType: String,
        val proofPath: String,
    )

    val closureReasons =
        listOf(
            "client-only",
            "external-service-mock-required",
            "app-only-not-server-option",
        )

    fun build(matrixRows: List<VerificationMatrix.Row>): List<Closure> {
        val closures = mutableListOf<Closure>()
        for (row in matrixRows) {
            val family = Phase3Backlog.familyFor(row)
            val optionKey =
                row.name
                    .lowercase(Locale.ROOT)
                    .replace(Regex("[^a-z0-9]+"), "-")
                    .trim('-')
            when {
                row.category == "client-only" ->
                    closures +=
                        Closure(
                            id = "client-only-$optionKey",
                            option = row.name,
                            category = row.category,
                            family = family,
                            reason = "client-only",
                            summary =
                                "Client HUD/visual/audio setting; server-side V3 is not defined. " +
                                    "Track with manual real-client checklist; never claim server-side " +
                                    "effective evidence.",
                            proofType = "manual-client-checklist",
                            proofPath = "docs/verification/client-checklist.md#$optionKey",
                        )
                row.category == "external-service" ->
                    closures +=
                        Closure(
                            id = "external-service-$optionKey",
                            option = row.name,
                            category = row.category,
                            family = family,
                            reason = "external-service-mock-required",
                            summary =
                                "Remote HTTP endpoint/list/webhook setting; server-side V3 requires a " +
                                    "local mock HTTP service request/response check rather than gameplay behavior.",
                            proofType = "mock-http-checklist",
                            proofPath = "docs/verification/external-service-checklist.md#$optionKey",
                        )
                row.implemented == "app-only" ->
                    closures +=
                        Closure(
                            id = "app-only-$optionKey",
                            option = row.name,
                            category = row.category,
                            family = family,
                            reason = "app-only-not-server-option",
                            summary =
                                "AASM-only helper/plumbing option (implemented=app-only); confirm it emits " +
                                    "no ASA server INI key/launch flag and has no server-side V3 behavior.",
                            proofType = "matrix-app-only",
                            proofPath = "docs/settings-verification-matrix.csv",
                        )
            }
        }
        return closures.sortedWith(compareBy({ it.reason }, { it.family }, { it.option.lowercase(Locale.ROOT) }))
    }

    fun renderJson(closures: List<Closure>): String {
        val root =
            buildJsonObject {
                put("schema_version", 1)
                put("ark_version", "102.5")
                put("asa_api_version", "2.11")
                put("collected_at", "2026-12-17")
                put(
                    "closures",
                    buildJsonArray {
                        closures.forEach { closure ->
                            add(
                                buildJsonObject {
                                    put("id", closure.id)
                                    put("options", JsonArray(listOf(JsonPrimitive(closure.option))))
                                    put("category", closure.category)
                                    put("family", closure.family)
                                    put("reason", closure.reason)
                                    put("summary", closure.summary)
                                    put(
                                        "proof_ref",
                                        buildJsonObject {
                                            put("type", closure.proofType)
                                            put("path", closure.proofPath)
                                            put("documented", true)
                                        },
                                    )
                                },
                            )
                        }
                    },
                )
            }
        return normalizeLf(prettyJson.encodeToString(JsonObject.serializer(), root) + "\n")
    }

    private val prettyJson = Json { prettyPrint = true }

    fun renderClientChecklist(rows: List<VerificationMatrix.Row>): String =
        buildString {
            val clientOptions = rows.filter { it.category == "client-only" }
            appendLfLine("# Client-only manual verification checklist")
            appendLfLine()
            appendLfLine(
                "Generated from verification matrix; these options are loaded server-side but their V3 effect is client-side (HUD, visual, audio, MOTD, camera). They are **not server-verifiable**; check them with a real ASA client before claiming client-side behavior.",
            )
            appendLfLine()
            appendLfLine("| Option | Location | Checklist |")
            appendLfLine("|---|---|---|")
            clientOptions.forEach { row ->
                val key =
                    row.name
                        .lowercase(Locale.ROOT)
                        .replace(Regex("[^a-z0-9]+"), "-")
                        .trim('-')
                appendLfLine(
                    "| `${row.name}` (`#$key`) | ${row.location} | [ ] Connect real client; toggle option; confirm expected client-side effect |",
                )
            }
        }

    fun renderExternalChecklist(rows: List<VerificationMatrix.Row>): String =
        buildString {
            val externalOptions = rows.filter { it.category == "external-service" }
            appendLfLine("# External-service mock verification checklist")
            appendLfLine()
            appendLfLine(
                "Generated from verification matrix; these options are URLs/endpoints/webhooks. Verify request/fetch behavior against a local mock HTTP service (no external network needed) and never claim gameplay V3.",
            )
            appendLfLine()
            appendLfLine("| Option | Location | Checklist |")
            appendLfLine("|---|---|---|")
            externalOptions.forEach { row ->
                val key =
                    row.name
                        .lowercase(Locale.ROOT)
                        .replace(Regex("[^a-z0-9]+"), "-")
                        .trim('-')
                appendLfLine(
                    "| `${row.name}` (`#$key`) | ${row.location} | [ ] Point option at local mock HTTP endpoint; start server; confirm request path/headers/response handling/log outcome |",
                )
            }
        }
}

fun main(args: Array<String>) {
    val check = args.contains("--check")
    val repoRoot = findClosuresRepoRoot()
    val matrix = VerificationMatrix.build(repoRoot)
    val closures = Phase3Closures.build(matrix)
    val json = Phase3Closures.renderJson(closures)
    val clientChecklist = Phase3Closures.renderClientChecklist(matrix)
    val externalChecklist = Phase3Closures.renderExternalChecklist(matrix)
    val jsonPath = repoRoot.resolve("tools/verification/evidence/phase3-closures.json")
    val clientPath = repoRoot.resolve("docs/verification/client-checklist.md")
    val externalPath = repoRoot.resolve("docs/verification/external-service-checklist.md")
    val outputs = linkedMapOf(jsonPath to json, clientPath to clientChecklist, externalPath to externalChecklist)
    if (check) {
        val stale =
            outputs
                .filter { (path, expected) ->
                    !Files.exists(path) || readUtf8Normalized(path) != expected
                }.keys
                .map { repoRoot.relativize(it).toString() }
        if (stale.isNotEmpty()) {
            System.err.println("stale Phase 3 closure artifacts: ${stale.joinToString(", ")}")
            System.err.println("run: ./gradlew :core:generatePhase3Closures")
            kotlin.system.exitProcess(1)
        }
        println("Phase 3 closure artifacts are up to date (${closures.size} closures)")
        return
    }
    outputs.forEach { (path, content) ->
        Files.createDirectories(path.parent)
        Files.writeString(path, content, StandardCharsets.UTF_8)
    }
    val counts = closures.groupingBy { it.reason }.eachCount()
    println("wrote ${closures.size} closures: $counts; checklists for client-only/external-service")
}

private fun findClosuresRepoRoot(): Path {
    var current = Path.of("").toAbsolutePath()
    while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
        current = current.parent ?: error("ArkServerOptions.csv not found from current directory")
    }
    return current
}
