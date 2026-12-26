package eu.wynq.arkascendedservermanager.verification

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Reduces a live probe JSONL artifact to a small, deterministic, sanitized Phase 3 hook
 * evidence JSON file. No raw command line or arbitrary reflected object values are kept;
 * only resolved hook options/captured fields from `hook` events are summarized.
 */
fun main(args: Array<String>) {
    var probeLog: String? = null
    var manifestPath = "tools/verification/hooks/phase3.json"
    var outPath = "tools/verification/evidence/ark-102.5-phase3-hooks.json"
    var arkVersion = "102.5"
    var asaApiVersion = "2.11"
    var collectedAt = "2026-12-17"
    var index = 0
    while (index < args.size) {
        when (val arg = args[index]) {
            "--probe-log" -> probeLog = args.getOrNull(++index) ?: error("--probe-log needs a value")
            "--manifest" -> manifestPath = args.getOrNull(++index) ?: error("--manifest needs a value")
            "--out" -> outPath = args.getOrNull(++index) ?: error("--out needs a value")
            "--ark-version" -> arkVersion = args.getOrNull(++index) ?: error("--ark-version needs a value")
            "--asa-api-version" -> asaApiVersion = args.getOrNull(++index) ?: error("--asa-api-version needs a value")
            "--collected-at" -> collectedAt = args.getOrNull(++index) ?: error("--collected-at needs a value")
            else -> error("unknown argument: $arg")
        }
        index++
    }
    val logFile = Path.of(probeLog ?: error("--probe-log <probe.jsonl> is required"))
    val manifestFile = Path.of(manifestPath)
    val json = Json { prettyPrint = true }
    val manifest = Json.parseToJsonElement(Files.readString(manifestFile, StandardCharsets.UTF_8)).jsonArray
    val events =
        Files
            .readAllLines(logFile, StandardCharsets.UTF_8)
            .asSequence()
            .mapNotNull { line ->
                runCatching {
                    val event = Json.parseToJsonElement(line).jsonObject
                    if (event["event"]?.jsonPrimitive?.contentOrNull == "hook") event else null
                }.getOrNull()
            }.toList()
    val byId = events.groupBy { it["id"]?.jsonPrimitive?.contentOrNull.orEmpty() }

    val hooks =
        buildJsonArray {
            for (descriptorElement in manifest) {
                val descriptor = descriptorElement.jsonObject
                val id = descriptor["id"]?.jsonPrimitive?.contentOrNull ?: continue
                val idEvents = byId[id].orEmpty()
                val beforeEvents = idEvents.filter { it["phase"]?.jsonPrimitive?.contentOrNull == "before" }
                val sample = beforeEvents.firstOrNull() ?: idEvents.firstOrNull()
                val observed = sample != null
                val classes =
                    idEvents
                        .mapNotNull { it["class"]?.jsonPrimitive?.contentOrNull }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .sorted()
                val args = sample?.get("args")?.jsonObject ?: JsonObject(emptyMap())
                val options =
                    sample
                        ?.get("options")
                        ?.jsonObject
                        ?.let { filterNonNull(it) }
                        ?: JsonObject(emptyMap())
                val fields =
                    sample
                        ?.get("fields")
                        ?.jsonObject
                        ?.let { filterNonNull(it) }
                        ?: JsonObject(emptyMap())
                add(
                    buildJsonObject {
                        put("id", id)
                        put("symbol", descriptor["symbol"]?.jsonPrimitive?.contentOrNull.orEmpty())
                        put("signature", descriptor["signature"]?.jsonPrimitive?.contentOrNull.orEmpty())
                        put("family", descriptor["family"]?.jsonPrimitive?.contentOrNull.orEmpty())
                        put("observed", observed)
                        put("events", idEvents.size)
                        put("classes", JsonArray(classes.map { JsonPrimitive(it) }))
                        put("args", args)
                        put("options", options)
                        put("fields", fields)
                    },
                )
            }
        }
    val output =
        buildJsonObject {
            put("schema_version", 1)
            put("ark_version", arkVersion)
            put("asa_api_version", asaApiVersion)
            put("collected_at", collectedAt)
            put("probe_manifest", manifestFile.toString().replace('\\', '/'))
            put("hooks", hooks)
        }
    val outFile = Path.of(outPath)
    outFile.parent?.let { Files.createDirectories(it) }
    Files.writeString(outFile, json.encodeToString(JsonObject.serializer(), output) + "\n", StandardCharsets.UTF_8)
    val observedIds =
        hooks.jsonArray
            .filter { it.jsonObject["observed"]?.jsonPrimitive?.contentOrNull == "true" }
            .mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.contentOrNull }
    println("wrote ${outFile.fileName}: ${hooks.jsonArray.size} hooks configured, ${observedIds.size} observed")
}

private fun filterNonNull(obj: JsonObject): JsonObject =
    JsonObject(
        obj.entries
            .filter { (_, value) -> value !is JsonPrimitive || value.contentOrNull?.isNotEmpty() == true }
            .filter { (_, value) -> value.toString() != "null" }
            .associate { it.key to it.value },
    )
