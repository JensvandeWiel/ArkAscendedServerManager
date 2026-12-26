package eu.wynq.arkascendedservermanager.verification

import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.abs

data class V3Mutation(
    val objectSpec: String,
    val field: String,
    val value: String,
)

data class V3Expectation(
    val kind: String,
    val factor: Double? = null,
    val tolerance: Double = 0.05,
    val expectedValue: Double? = null,
)

data class V3ProbeCase(
    val id: String,
    val family: String,
    val options: List<String>,
    val hookId: String,
    val objectSpec: String,
    val secondObjectSpec: String? = null,
    val invokeArg: String? = null,
    val observeObjectSpec: String? = null,
    val observeField: String? = null,
    val fixtureMutations: List<V3Mutation> = emptyList(),
    val mutations: List<V3Mutation>,
    val expect: V3Expectation,
    val delayBeforeMutatedInvokeMs: Long = 0,
)

data class V3ProbeResult(
    val case: V3ProbeCase,
    val baselineReturn: Double?,
    val mutatedReturn: Double?,
    val ratio: Double?,
    val verdict: String,
    val restored: Boolean,
    val error: String? = null,
    val hookEventsNote: String = "hook before/after events written to probe JSONL by plugin",
)

object V3ProbeManifest {
    fun parse(path: Path): List<V3ProbeCase> {
        val root = Json.parseToJsonElement(Files.readString(path, StandardCharsets.UTF_8)).jsonObject
        val probes = root["probes"]?.jsonArray ?: error("V3 manifest missing 'probes' array: $path")
        return probes.map { element ->
            val obj = element.jsonObject

            fun parseMutations(key: String) =
                obj[key]?.jsonArray.orEmpty().map { mutationEl ->
                    val m = mutationEl.jsonObject
                    V3Mutation(
                        objectSpec = m["object"]?.jsonPrimitive?.contentOrNull ?: error("$key missing object"),
                        field = m["field"]?.jsonPrimitive?.contentOrNull ?: error("$key missing field"),
                        value = m["value"]?.jsonPrimitive?.contentOrNull ?: error("$key missing value"),
                    )
                }
            val mutations = parseMutations("mutations")
            val expectObj = obj["expect"]?.jsonObject ?: error("probe missing expect")
            V3ProbeCase(
                id = obj["id"]?.jsonPrimitive?.contentOrNull ?: error("probe missing id"),
                family = obj["family"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                options = obj["options"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull },
                hookId = obj["hook_id"]?.jsonPrimitive?.contentOrNull ?: error("probe missing hook_id"),
                objectSpec = obj["object_spec"]?.jsonPrimitive?.contentOrNull ?: error("probe missing object_spec"),
                secondObjectSpec = obj["second_object_spec"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                invokeArg = obj["invoke_arg"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                observeObjectSpec = obj["observe_object"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                observeField = obj["observe_field"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                fixtureMutations = parseMutations("fixture_mutations"),
                mutations = mutations,
                expect =
                    V3Expectation(
                        kind = expectObj["kind"]?.jsonPrimitive?.contentOrNull ?: error("expect missing kind"),
                        factor = expectObj["factor"]?.jsonPrimitive?.doubleOrNull,
                        tolerance = expectObj["tolerance"]?.jsonPrimitive?.doubleOrNull ?: 0.05,
                        expectedValue = expectObj["value"]?.jsonPrimitive?.doubleOrNull,
                    ),
                delayBeforeMutatedInvokeMs =
                    obj["delay_before_mutated_invoke_ms"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0,
            )
        }
    }
}

object V3ProbeEvaluator {
    fun evaluate(
        case: V3ProbeCase,
        baseline: Double?,
        mutated: Double?,
        restored: Boolean,
        error: String? = null,
    ): V3ProbeResult {
        val ratio = if (baseline != null && mutated != null && baseline != 0.0) mutated / baseline else null
        if (error != null) {
            return V3ProbeResult(case, baseline, mutated, ratio, "inconclusive", restored, error)
        }
        val passed =
            when (case.expect.kind) {
                "ratio" -> {
                    val factor = case.expect.factor
                    baseline != null &&
                        mutated != null &&
                        factor != null &&
                        abs(baseline) > 1e-9 &&
                        abs((mutated / baseline) / factor - 1.0) <= case.expect.tolerance
                }
                "ratio-at-least" -> {
                    val factor = case.expect.factor
                    baseline != null &&
                        mutated != null &&
                        factor != null &&
                        abs(baseline) > 1e-9 &&
                        (mutated / baseline) >= factor
                }
                "changed" -> baseline != null && mutated != null && abs(mutated - baseline) > case.expect.tolerance
                "equals" ->
                    baseline != null &&
                        mutated != null &&
                        case.expect.expectedValue != null &&
                        abs(mutated - case.expect.expectedValue) <= case.expect.tolerance
                else -> false
            }
        return V3ProbeResult(
            case = case,
            baselineReturn = baseline,
            mutatedReturn = mutated,
            ratio = ratio,
            verdict = if (passed) "pass" else "fail",
            restored = restored,
        )
    }
}

class Phase3V3Runner(
    private val client: SettingsProbeClient,
) {
    suspend fun run(cases: List<V3ProbeCase>): List<V3ProbeResult> {
        val results = mutableListOf<V3ProbeResult>()
        for (case in cases) {
            results += runCase(case)
        }
        return results
    }

    private suspend fun resolvePlaceholders(case: V3ProbeCase): V3ProbeCase {
        val classPattern = Regex("\\{\\{class:([^}]+)\\}\\}")
        val fieldPattern = Regex("\\{\\{field:([^|}]+)\\|([^}]+)\\}\\}")
        val classes = mutableMapOf<String, String>()
        val fields = mutableMapOf<Pair<String, String>, String>()

        suspend fun resolveValue(value: String): String {
            var result = value
            for (match in classPattern.findAll(value)) {
                val spec = match.groupValues[1]
                val className = classes.getOrPut(spec) { client.classOf(spec) }
                result = result.replace(match.value, className)
            }
            for (match in fieldPattern.findAll(result)) {
                val spec = match.groupValues[1]
                val field = match.groupValues[2]
                val fieldValue =
                    fields.getOrPut(spec to field) {
                        val response = client.getField(spec, field)
                        val raw =
                            response["value"]
                                ?: error("get response missing value for $spec.$field: $response")
                        if (raw is JsonPrimitive) raw.content else error("get response value is not scalar: $raw")
                    }
                result = result.replace(match.value, fieldValue)
            }
            return result
        }
        val fixtures = case.fixtureMutations.map { it.copy(value = resolveValue(it.value)) }
        val mutations = case.mutations.map { it.copy(value = resolveValue(it.value)) }
        val invokeArg = case.invokeArg?.let { resolveValue(it) }
        if (fixtures == case.fixtureMutations && mutations == case.mutations && invokeArg == case.invokeArg) {
            return case
        }
        return case.copy(fixtureMutations = fixtures, mutations = mutations, invokeArg = invokeArg)
    }

    private suspend fun runCase(rawCase: V3ProbeCase): V3ProbeResult {
        val case = resolvePlaceholders(rawCase)
        var baseline: Double? = null
        var mutated: Double? = null
        val fixtureOriginals = mutableListOf<Pair<V3Mutation, String>>()
        val originals = mutableListOf<Pair<V3Mutation, String>>()
        var observeOriginal: String? = null
        var restored = true
        var error: String? = null
        val observeObject = case.observeObjectSpec
        val observeField = case.observeField
        try {
            if (observeObject != null && observeField != null) {
                observeOriginal = responseValueRaw(client.getField(observeObject, observeField))
            }
            for (fixture in case.fixtureMutations) {
                val oldResponse = client.getField(fixture.objectSpec, fixture.field)
                val oldValue = responseValueRaw(oldResponse)
                fixtureOriginals += fixture to oldValue
                client.setField(fixture.objectSpec, fixture.field, fixture.value)
            }
            baseline = invokeValue(case)
            for (mutation in case.mutations) {
                val oldResponse = client.getField(mutation.objectSpec, mutation.field)
                val oldValue = responseValueRaw(oldResponse)
                originals += mutation to oldValue
                client.setField(mutation.objectSpec, mutation.field, mutation.value)
            }
            if (case.delayBeforeMutatedInvokeMs > 0) {
                delay(case.delayBeforeMutatedInvokeMs)
            }
            mutated = invokeValue(case)
        } catch (failure: Throwable) {
            error = failure.message ?: failure.javaClass.simpleName
        } finally {
            for ((mutation, oldValue) in originals.asReversed()) {
                runCatching {
                    val restoreResponse = client.setField(mutation.objectSpec, mutation.field, oldValue)
                    if (restoreResponse["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                        restored = false
                    }
                }.onFailure {
                    restored = false
                }
            }
            for ((fixture, oldValue) in fixtureOriginals.asReversed()) {
                runCatching {
                    val restoreResponse = client.setField(fixture.objectSpec, fixture.field, oldValue)
                    if (restoreResponse["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                        restored = false
                    }
                }.onFailure {
                    restored = false
                }
            }
            if (observeObject != null && observeField != null && observeOriginal != null) {
                val originalValue = observeOriginal
                runCatching {
                    val restoreResponse = client.setField(observeObject, observeField, originalValue)
                    if (restoreResponse["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                        restored = false
                    }
                }.onFailure {
                    restored = false
                }
            }
        }
        return V3ProbeEvaluator.evaluate(case, baseline, mutated, restored, error)
    }

    private suspend fun invokeValue(case: V3ProbeCase): Double {
        val argument = case.invokeArg ?: case.secondObjectSpec
        val response = client.invokeHook(case.hookId, case.objectSpec, argument)
        if (response["ok"]?.jsonPrimitive?.booleanOrNull != true) {
            error("invoke failed for ${case.hookId}: ${response["error"]}")
        }
        val observeObject = case.observeObjectSpec
        val observeField = case.observeField
        if (observeObject != null && observeField != null) {
            return readNumericField(observeObject, observeField)
        }
        val returnElement = response["return"]
        return returnElement?.jsonPrimitive?.doubleOrNull
            ?: error("hook ${case.hookId} did not return a float")
    }

    private suspend fun readNumericField(
        objectSpec: String,
        field: String,
    ): Double {
        val value =
            client.getField(objectSpec, field)["value"]?.jsonPrimitive?.doubleOrNull
                ?: error("field $objectSpec.$field is not numeric")
        return value
    }

    private fun responseValueRaw(response: JsonObject): String {
        val value: JsonElement = response["value"] ?: error("get response missing value: $response")
        return when (value) {
            is JsonNull -> error("get response returned null value")
            is JsonPrimitive -> value.content
            else -> error("get response value is not scalar: $value")
        }
    }
}

object V3ProbeReport {
    fun render(
        results: List<V3ProbeResult>,
        arkVersion: String = "102.5",
        asaApiVersion: String = "2.11",
        collectedAt: String = "2026-12-17",
        manifestPath: String = "tools/verification/v3/probes.json",
    ): String {
        val root =
            buildJsonObject {
                put("schema_version", 1)
                put("ark_version", arkVersion)
                put("asa_api_version", asaApiVersion)
                put("collected_at", collectedAt)
                put("probe_manifest", manifestPath)
                put(
                    "summary",
                    buildJsonObject {
                        put("total", results.size)
                        put("pass", results.count { it.verdict == "pass" })
                        put("fail", results.count { it.verdict == "fail" })
                        put("inconclusive", results.count { it.verdict == "inconclusive" })
                    },
                )
                put(
                    "cases",
                    buildJsonArray {
                        results.forEach { result ->
                            add(
                                buildJsonObject {
                                    put("id", result.case.id)
                                    put("family", result.case.family)
                                    put("options", JsonArray(result.case.options.map { JsonPrimitive(it) }))
                                    put("hook_id", result.case.hookId)
                                    put("object_spec", result.case.objectSpec)
                                    result.case.secondObjectSpec?.let { put("second_object_spec", it) }
                                    result.case.invokeArg?.let { put("invoke_arg", it) }
                                    result.case.observeObjectSpec?.let { put("observe_object", it) }
                                    result.case.observeField?.let { put("observe_field", it) }
                                    if (result.case.fixtureMutations.isNotEmpty()) {
                                        put(
                                            "fixture_mutations",
                                            buildJsonArray {
                                                result.case.fixtureMutations.forEach { fixture ->
                                                    add(
                                                        buildJsonObject {
                                                            put("object", fixture.objectSpec)
                                                            put("field", fixture.field)
                                                            put("value", fixture.value)
                                                        },
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    put(
                                        "mutations",
                                        buildJsonArray {
                                            result.case.mutations.forEach { mutation ->
                                                add(
                                                    buildJsonObject {
                                                        put("object", mutation.objectSpec)
                                                        put("field", mutation.field)
                                                        put("value", mutation.value)
                                                    },
                                                )
                                            }
                                        },
                                    )
                                    put(
                                        "expected",
                                        buildJsonObject {
                                            put("kind", result.case.expect.kind)
                                            result.case.expect.factor
                                                ?.let { put("factor", it) }
                                            result.case.expect.expectedValue
                                                ?.let { put("value", it) }
                                            put("tolerance", result.case.expect.tolerance)
                                        },
                                    )
                                    put("baseline_return", result.baselineReturn)
                                    put("mutated_return", result.mutatedReturn)
                                    put("ratio", result.ratio)
                                    put("verdict", result.verdict)
                                    put("restored", result.restored)
                                    result.error?.let { put("error", it) }
                                    put("hook_events_note", result.hookEventsNote)
                                },
                            )
                        }
                    },
                )
            }
        return prettyJson.encodeToString(JsonObject.serializer(), root) + "\n"
    }

    private val prettyJson = Json { prettyPrint = true }
}
