package eu.wynq.arkascendedservermanager.verification

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/** One reflected runtime property from the QA probe `reflection_dump` event. */
data class ReflectedProperty(
    val name: String,
    val type: String,
    val offset: Int,
    val arrayDim: Int,
    val value: JsonElement?,
    val source: String = "uproperty",
) {
    val normalized: String = RuntimeDiscovery.normalizePropertyName(name)
    val optionalNormalized: String = RuntimeDiscovery.normalizeOptionName(name)
}

data class ReflectedClass(
    val label: String,
    val className: String,
    val properties: List<ReflectedProperty>,
)

object ReflectionDumpParser {
    /** Reads the latest `reflection_dump` event from a probe JSONL file. */
    fun latestReflectionEvent(jsonlFile: Path): JsonObject {
        require(Files.isRegularFile(jsonlFile)) { "reflection JSONL not found: $jsonlFile" }
        val lines = Files.readAllLines(jsonlFile)
        for (line in lines.asReversed()) {
            if (!line.contains("\"event\":\"reflection_dump\"")) continue
            return Json.parseToJsonElement(line).jsonObject
        }
        error("no reflection_dump event found in $jsonlFile")
    }

    fun parse(event: JsonObject): Map<String, ReflectedClass> {
        val objects = event["objects"]?.jsonObject ?: error("reflection_dump event has no objects")
        val result = linkedMapOf<String, ReflectedClass>()
        for ((label, element) in objects) {
            val obj = element.jsonObject
            if (obj["available"]?.jsonPrimitive?.booleanOrNull != true) continue
            val className = obj["class"]?.jsonPrimitive?.contentOrNull ?: "Unknown"
            val properties =
                obj["properties"]
                    ?.jsonArray
                    .orEmpty()
                    .map { propElement ->
                        val prop = propElement.jsonObject
                        ReflectedProperty(
                            name = prop["name"]?.jsonPrimitive?.contentOrNull ?: "",
                            type = prop["type"]?.jsonPrimitive?.contentOrNull ?: "Unknown",
                            offset = prop["offset"]?.jsonPrimitive?.intOrNull ?: 0,
                            arrayDim = prop["array_dim"]?.jsonPrimitive?.intOrNull ?: 1,
                            value = prop["value"],
                            source = prop["source"]?.jsonPrimitive?.contentOrNull ?: "uproperty",
                        )
                    }.filter { it.name.isNotEmpty() }
            result[label] = ReflectedClass(label, className, properties)
        }
        return result
    }
}

data class WikiOptionRow(
    val location: String,
    val name: String,
    val inAsa: String,
    val inAse: String,
    val default: String,
    val type: String,
    val info: String,
    val implemented: String,
)

data class RuntimeMatch(
    val property: ReflectedProperty,
    val classLabel: String,
    val runtimeClass: String,
    val matchedOption: String?,
    val matchedLocation: String?,
    val matchedSource: String,
    val category: String?,
)

data class MissingOption(
    val option: String,
    val location: String,
    val modelField: String,
    val category: String,
    val inAsa: String,
    val reason: String,
)

data class DiscoveryReport(
    val reflectedClasses: List<ReflectedClass>,
    val matches: List<RuntimeMatch>,
    val newCandidates: List<RuntimeMatch>,
    val missingModelled: List<MissingOption>,
    val wikiOptionsNotModelled: List<WikiOptionRow>,
    val modelledCount: Int = 0,
) {
    val totalProperties: Int get() = reflectedClasses.sumOf { it.properties.size }
    val matchedCount: Int get() = matches.size
    val matchedModelledCount: Int
        get() =
            matches
                .filter { it.matchedSource == "model" }
                .map { RuntimeDiscovery.normalizeOptionName(it.matchedOption.orEmpty()) }
                .distinct()
                .size
}

object RuntimeDiscovery {
    fun normalizeOptionName(name: String): String = name.trim().lowercase(Locale.ROOT).replace("_", "")

    fun normalizePropertyName(name: String): String {
        val withoutUnderscores = name.replace("_", "")
        val stripped =
            if (withoutUnderscores.length > 1 &&
                withoutUnderscores[0] == 'b' &&
                withoutUnderscores[1].isUpperCase()
            ) {
                withoutUnderscores.substring(1)
            } else {
                withoutUnderscores
            }
        return stripped.lowercase(Locale.ROOT)
    }

    fun propertyKeys(name: String): Set<String> =
        setOf(
            normalizeOptionName(name),
            normalizePropertyName(name),
        )

    fun readWikiOptionRows(csvPath: Path): List<WikiOptionRow> {
        val table = VerificationMatrix.parseCsv(Files.readString(csvPath))
        if (table.isEmpty()) return emptyList()
        val header = table.first().map { it.removePrefix("\uFEFF").trim() }

        fun index(name: String) = header.indexOf(name)
        val locationIndex = index("Location")
        val nameIndex = index("name")
        if (locationIndex < 0 || nameIndex < 0) return emptyList()
        return table.drop(1).mapNotNull { columns ->
            if (columns.size <= maxOf(locationIndex, nameIndex)) return@mapNotNull null

            fun col(name: String): String = index(name).takeIf { it in columns.indices }?.let { columns[it] } ?: ""
            WikiOptionRow(
                location = columns[locationIndex],
                name = columns[nameIndex],
                inAsa = col("inASA"),
                inAse = col("inASE"),
                default = col("default"),
                type = col("type"),
                info = col("info"),
                implemented = col("implemented"),
            )
        }
    }

    fun analyze(
        reflection: Map<String, ReflectedClass>,
        modelledRows: List<VerificationMatrix.Row>,
        wikiRows: List<WikiOptionRow>,
    ): DiscoveryReport {
        val modelledByNorm = modelledRows.associateBy { normalizeOptionName(it.name) }
        val modelledNorms = modelledByNorm.keys
        val wikiByNorm = mutableMapOf<String, WikiOptionRow>()
        for (row in wikiRows) {
            wikiByNorm.putIfAbsent(normalizeOptionName(row.name), row)
        }

        val matchedModelNorms = mutableSetOf<String>()
        val matches = mutableListOf<RuntimeMatch>()
        val newCandidates = mutableListOf<RuntimeMatch>()

        for (reflectedClass in reflection.values) {
            for (prop in reflectedClass.properties) {
                val keys = propertyKeys(prop.name)
                val modelledNorm = keys.firstOrNull { modelledByNorm.containsKey(it) }
                val modelled = modelledNorm?.let { modelledByNorm[it] }
                val wiki =
                    if (modelled == null) {
                        keys.firstNotNullOfOrNull { key ->
                            wikiByNorm[key]?.takeIf { it.inAsa != "No" }
                        }
                    } else {
                        null
                    }
                if (modelled != null) {
                    matchedModelNorms += normalizeOptionName(modelled.name)
                    matches +=
                        RuntimeMatch(
                            property = prop,
                            classLabel = reflectedClass.label,
                            runtimeClass = reflectedClass.className,
                            matchedOption = modelled.name,
                            matchedLocation = modelled.location,
                            matchedSource = "model",
                            category = modelled.category,
                        )
                } else if (wiki != null) {
                    matches +=
                        RuntimeMatch(
                            property = prop,
                            classLabel = reflectedClass.label,
                            runtimeClass = reflectedClass.className,
                            matchedOption = wiki.name,
                            matchedLocation = wiki.location,
                            matchedSource = "wiki",
                            category = null,
                        )
                } else if (prop.type in SIMPLE_TYPES) {
                    newCandidates +=
                        RuntimeMatch(
                            property = prop,
                            classLabel = reflectedClass.label,
                            runtimeClass = reflectedClass.className,
                            matchedOption = null,
                            matchedLocation = null,
                            matchedSource = "runtime-only",
                            category = null,
                        )
                }
            }
        }

        val missingModelled =
            modelledRows.mapNotNull { row ->
                if (row.category in NON_RUNTIME_CATEGORIES) return@mapNotNull null
                if (normalizeOptionName(row.name) in matchedModelNorms) return@mapNotNull null
                MissingOption(
                    option = row.name,
                    location = row.location,
                    modelField = row.modelField,
                    category = row.category,
                    inAsa = row.inAsa,
                    reason =
                        "no direct property with this name on reflected runtime config classes " +
                            "(may be parsed indirectly, CLI/session-only, or removed in this ASA build)",
                )
            }

        val wikiNotModelled =
            wikiRows.filter { row ->
                row.inAsa != "No" &&
                    row.location != "DynamicConfig" &&
                    normalizeOptionName(row.name) !in modelledNorms
            }

        return DiscoveryReport(
            reflectedClasses = reflection.values.toList(),
            matches = matches.sortedWith(compareBy({ it.classLabel }, { it.matchedOption })),
            newCandidates = newCandidates.sortedWith(compareBy({ it.classLabel }, { it.property.name })),
            missingModelled = missingModelled.sortedWith(compareBy({ it.category }, { it.option })),
            wikiOptionsNotModelled = wikiNotModelled,
            modelledCount = modelledRows.size,
        )
    }

    private val NON_RUNTIME_CATEGORIES =
        setOf(
            "launch-only",
            "client-only",
            "external-service",
        )

    private val SIMPLE_TYPES =
        setOf(
            "BoolProperty",
            "FloatProperty",
            "DoubleProperty",
            "IntProperty",
            "Int8Property",
            "Int16Property",
            "Int64Property",
            "UInt16Property",
            "UInt32Property",
            "UInt64Property",
            "ByteProperty",
            "StrProperty",
            "NameProperty",
            "EnumProperty",
        )

    fun usecaseHint(propertyName: String): String =
        propertyName
            .replace(Regex("([A-Z]+)([A-Z][a-z])"), "$1 $2")
            .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
            .replace('_', ' ')
            .lowercase(Locale.ROOT)

    fun jsonValueToString(value: JsonElement?): String =
        when (value) {
            null -> ""
            is JsonArray -> value.toString()
            is JsonObject -> value.toString()
            else -> value.jsonPrimitive.contentOrNull ?: value.toString()
        }

    fun csvEscape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    fun renderDiscoveryCsv(report: DiscoveryReport): String {
        val lines = mutableListOf<String>()
        lines +=
            listOf(
                "class_label",
                "runtime_class",
                "property",
                "type",
                "offset",
                "array_dim",
                "current_value",
                "field_source",
                "status",
                "matched_option",
                "matched_location",
                "matched_source",
                "category",
                "usecase_hint",
            ).joinToString(",") { csvEscape(it) }
        for (match in (report.matches + report.newCandidates).sortedWith(
            compareBy({ it.classLabel }, { it.property.name }),
        )) {
            val status = if (match.matchedOption != null) "matched" else "new_candidate"
            lines +=
                listOf(
                    match.classLabel,
                    match.runtimeClass,
                    match.property.name,
                    match.property.type,
                    match.property.offset.toString(),
                    match.property.arrayDim.toString(),
                    jsonValueToString(match.property.value),
                    match.property.source,
                    status,
                    match.matchedOption.orEmpty(),
                    match.matchedLocation.orEmpty(),
                    match.matchedSource,
                    match.category.orEmpty(),
                    if (match.matchedOption == null) usecaseHint(match.property.name) else "",
                ).joinToString(",") { csvEscape(it) }
        }
        return lines.joinToString("\n") + "\n"
    }

    fun renderUseCasesCsv(
        modelledRows: List<VerificationMatrix.Row>,
        wikiRows: List<WikiOptionRow>,
        report: DiscoveryReport,
    ): String {
        val lines = mutableListOf<String>()
        lines +=
            listOf(
                "option",
                "location",
                "modeled",
                "category",
                "in_as_a",
                "runtime_fields",
                "wiki_info",
            ).joinToString(",") { csvEscape(it) }
        val runtimeByOption = report.matches.groupBy { normalizeOptionName(it.matchedOption ?: "") }
        val wikiByNorm = wikiRows.associateBy { normalizeOptionName(it.name) }
        val emitted = mutableSetOf<String>()
        for (row in modelledRows) {
            val norm = normalizeOptionName(row.name)
            emitted += norm
            val wiki = wikiByNorm[norm]
            val runtime =
                runtimeByOption[norm].orEmpty().joinToString("; ") {
                    "${it.classLabel}.${it.property.name}"
                }
            lines +=
                listOf(
                    row.name,
                    row.location,
                    "yes",
                    row.category,
                    wiki?.inAsa ?: row.inAsa,
                    runtime,
                    wiki?.info?.replace("\r", "")?.replace("\n", " ") ?: "",
                ).joinToString(",") { csvEscape(it) }
        }
        for (wiki in wikiRows) {
            val norm = normalizeOptionName(wiki.name)
            if (wiki.inAsa == "No" || wiki.location == "DynamicConfig" || norm in emitted) continue
            emitted += norm
            val runtime =
                runtimeByOption[norm].orEmpty().joinToString("; ") {
                    "${it.classLabel}.${it.property.name}"
                }
            lines +=
                listOf(
                    wiki.name,
                    wiki.location,
                    "no",
                    "",
                    wiki.inAsa,
                    runtime,
                    wiki.info.replace("\r", "").replace("\n", " "),
                ).joinToString(",") { csvEscape(it) }
        }
        return lines.joinToString("\n") + "\n"
    }

    fun renderDiscoveryMarkdown(report: DiscoveryReport): String =
        buildString {
            appendLfLine("# Runtime option discovery report")
            appendLfLine()
            appendLfLine(
                "Generated by `tools/verification` / `:core:discoveryReport` from a live `reflection_dump` event.",
            )
            appendLfLine(
                "This is a review aid for finding new, removed and unmodeled options; it does not claim gameplay verification.",
            )
            appendLfLine()
            appendLfLine("## Summary")
            appendLfLine()
            appendLfLine("- Reflected classes: **${report.reflectedClasses.size}**")
            for (cls in report.reflectedClasses) {
                appendLfLine("  - `${cls.label}` (${cls.className}): **${cls.properties.size}** properties")
            }
            appendLfLine("- Reflected properties total: **${report.totalProperties}**")
            appendLfLine("- Matched runtime properties (model + wiki): **${report.matchedCount}**")
            appendLfLine(
                "- Modelled options matched to a runtime property: **${report.matchedModelledCount} / ${report.modelledCount}**",
            )
            appendLfLine("- Runtime-only simple candidates (new / unmodeled): **${report.newCandidates.size}**")
            appendLfLine(
                "- Modelled server-effective options without a direct runtime property: **${report.missingModelled.size}**",
            )
            appendLfLine("- Wiki options not modelled (ASA/Unknown): **${report.wikiOptionsNotModelled.size}**")
            appendLfLine()
            appendLfLine("## Files")
            appendLfLine()
            appendLfLine(
                "- `docs/settings-runtime-discovery.csv` - every reflected property with status, matched option and usecase hint.",
            )
            appendLfLine(
                "- `docs/settings-usecases.csv` - modelled + wiki options with runtime fields and wiki use-case text.",
            )
            appendLfLine()
            appendLfLine("## Modelled options without a direct runtime property")
            appendLfLine()
            appendLfLine(
                "These options are modelled and server-effective (or unknown), but no scalar property with " +
                    "a matching name exists on the reflected `AShooterGameMode` / `AShooterGameState` / " +
                    "`UShooterGameUserSettings` instances. They may be parsed into another object " +
                    "(e.g. `UPrimalGameSettingsData`), map to a differently named field, be CLI/session-only, or have been removed/renamed in this ASA build.",
            )
            appendLfLine()
            appendLfLine("| Option | Category | inASA | Location | Reason |")
            appendLfLine("|---|---|---|---|---|")
            for (missing in report.missingModelled.take(120)) {
                appendLfLine(
                    "| `${missing.option}` | `${missing.category}` | ${missing.inAsa} | ${missing.location} | ${missing.reason} |",
                )
            }
            if (report.missingModelled.size > 120) {
                appendLfLine("| ... | | | | ${report.missingModelled.size - 120} more in CSV |")
            }
            appendLfLine()
            appendLfLine("## Runtime-only candidates (new / unmodeled)")
            appendLfLine()
            appendLfLine(
                "All reflected scalar UPROPERTY / native fields that do not match a modelled " +
                    "option or ASA wiki option. " +
                    "This includes engine/internal state, so treat it as a review list for new configurable-looking names rather than a list of settings.",
            )
            appendLfLine()
            appendLfLine("| Class | Property | Type | Source | Current value | Use-case hint |")
            appendLfLine("|---|---|---|---|---|---|")
            for (candidate in report.newCandidates.take(120)) {
                appendLfLine(
                    "| `${candidate.classLabel}` (${candidate.runtimeClass}) | `${candidate.property.name}` | " +
                        "`${candidate.property.type}` | `${candidate.property.source}` | ${jsonValueToString(
                            candidate.property.value,
                        ).take(80)} | " +
                        "${usecaseHint(candidate.property.name)} |",
                )
            }
            if (report.newCandidates.size > 120) {
                appendLfLine("| ... | | | | ${report.newCandidates.size - 120} more in CSV |")
            }
            appendLfLine()
            appendLfLine("## Wiki options not modelled")
            appendLfLine()
            appendLfLine("| Option | Location | inASA | Info |")
            appendLfLine("|---|---|---|---|")
            for (row in report.wikiOptionsNotModelled.take(80)) {
                appendLfLine(
                    "| `${row.name}` | ${row.location} | ${row.inAsa} | ${row.info.replace("\n", " ").take(120)} |",
                )
            }
            if (report.wikiOptionsNotModelled.size > 80) {
                appendLfLine("| ... | | | ${report.wikiOptionsNotModelled.size - 80} more in CSV |")
            }
        }
}
