package eu.wynq.arkascendedservermanager.verification

import annotations.IniProperty
import eu.wynq.arkascendedservermanager.appapi.ini.MessageOfTheDay
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.SessionSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.ArgOption
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.appapi.support.Unsure
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor

/**
 * Phase 0 of the settings verification plan: classify every modelled option and emit the
 * verification matrix consumed by the tests/runner.
 *
 * This is intentionally reflection-based and lives in Kotlin so the matrix cannot drift from
 * the real `@IniProperty` / `@ArgOption` / `@Unsure` annotations and model defaults.
 */
object VerificationMatrix {
    val categories =
        listOf(
            "server-effective",
            "launch-only",
            "client-only",
            "external-service",
            "loaded-only",
        )

    private val targetLevels =
        mapOf(
            "server-effective" to "V1,V2,V3",
            "launch-only" to "V1,V2,V3",
            "client-only" to "V1,manual-client",
            "external-service" to "V1,V3",
            "loaded-only" to "V1",
        )

    private val probeKinds =
        mapOf(
            "server-effective" to "runtime-config+hook+behavior",
            "launch-only" to "cmdline+engine-options+behavior",
            "client-only" to "runtime-config+manual-client",
            "external-service" to "runtime-config+mock-service",
            "loaded-only" to "runtime-config",
        )

    private val categoryOverrides =
        mapOf(
            "banlisturl" to ("external-service" to "HTTP ban list fetched by server"),
            "adminlisturl" to ("external-service" to "HTTP admin list fetched by server"),
            "badwordlisturl" to ("external-service" to "HTTP bad-word list fetched by server"),
            "badwordwhitelisturl" to ("external-service" to "HTTP bad-word whitelist fetched by server"),
            "customdynamicconfigurl" to ("external-service" to "HTTP dynamic config endpoint"),
            "customlivetuningurl" to ("external-service" to "HTTP live tuning endpoint"),
            "cosmeticwhitelistoverride" to ("external-service" to "whitelist override source; verify fetch path"),
            "customnotificationurl" to ("external-service" to "launch URL consumed by the server"),
            "sessionname" to ("client-only" to "shown in server browser"),
            "message" to ("client-only" to "message of the day shown to clients"),
            "duration" to ("client-only" to "MOTD duration shown to clients"),
            "servercrosshair" to ("client-only" to "client HUD"),
            "showmapplayerlocation" to ("client-only" to "client map HUD"),
            "allowthirdpersonplayer" to ("client-only" to "enables third-person camera on clients"),
            "allowhitmarkers" to ("client-only" to "client HUD hit markers"),
            "showfloatingdamagetext" to ("client-only" to "client floating combat text"),
            "serverforcenohud" to ("client-only" to "client HUD"),
            "disablepvegamma" to ("client-only" to "client gamma"),
            "enablepvpgamma" to ("client-only" to "client gamma"),
            "preventspawnanimations" to ("client-only" to "spawn animation shown to clients"),
            "dontalwaysnotifyplayerjoined" to ("client-only" to "join notification shown to clients"),
            "bdisablephotomode" to ("client-only" to "client photo mode"),
            "photomoderangelimit" to ("client-only" to "client photo mode range"),
            "globalvoicechat" to ("client-only" to "voice chat audio path"),
            "proximitychat" to ("client-only" to "proximity chat audio path"),
        )

    private val externalNamePattern =
        Regex("(url|webhook|notificationurl|trackingurl|metricsurl)$", RegexOption.IGNORE_CASE)

    val csvHeader =
        listOf(
            "Location",
            "name",
            "model_file",
            "model_field",
            "model_type",
            "inASA",
            "unsure",
            "implemented",
            "category",
            "target_levels",
            "probe_kind",
            "status",
            "notes",
        )

    data class Row(
        val location: String,
        val name: String,
        val modelFile: String,
        val modelField: String,
        val modelType: String,
        val inAsa: String,
        val unsure: Boolean,
        val implemented: String,
        val category: String,
        val targetLevels: String,
        val probeKind: String,
        val status: String,
        val notes: String,
    ) {
        fun values(): List<String> =
            listOf(
                location,
                name,
                modelFile,
                modelField,
                modelType,
                inAsa,
                if (unsure) "yes" else "",
                implemented,
                category,
                targetLevels,
                probeKind,
                status,
                notes,
            )
    }

    internal data class ModelEntry(
        val location: String,
        val name: String,
        val modelFile: String,
        val modelField: String,
        val modelType: String,
        val unsure: Boolean,
        val isLaunchArg: Boolean,
    )

    internal data class WikiRow(
        val location: String,
        val name: String,
        val inAsa: String,
        val implemented: String,
    )

    fun normalizeOptionName(name: String): String {
        var value = name.trim().trimStart('?', '-')
        value = value.substringBefore("=")
        value = value.replace("'''", "")
        value = value.replace(Regex("<[^>]+>"), "")
        value = value.substringBefore("[")
        return value.trim().lowercase(Locale.ROOT)
    }

    fun build(repoRoot: Path = defaultRepoRoot()): List<Row> =
        buildFromRows(readWikiRows(repoRoot.resolve("ArkServerOptions.csv")))

    internal fun buildFromRows(
        wikiRows: List<WikiRow>,
        entries: List<ModelEntry> = collectModelEntries(),
    ): List<Row> {
        val wikiByKey = wikiRows.associateBy { it.location to it.name }
        val wikiByNorm = wikiRows.groupBy { normalizeOptionName(it.name) }

        val rows =
            entries.map { entry ->
                val norm = normalizeOptionName(entry.name)
                val exact = wikiByKey[entry.location to entry.name]
                val matches = wikiByNorm[norm].orEmpty()
                val wiki = exact ?: matches.singleOrNull()
                val (category, reason) = classify(entry, norm)
                Row(
                    location = entry.location,
                    name = entry.name,
                    modelFile = entry.modelFile,
                    modelField = entry.modelField,
                    modelType = entry.modelType,
                    inAsa = wiki?.inAsa ?: "app-only",
                    unsure = entry.unsure,
                    implemented = wiki?.implemented ?: "app-only",
                    category = category,
                    targetLevels = targetLevels.getValue(category),
                    probeKind = probeKinds.getValue(category),
                    status = "planned",
                    notes = reason,
                )
            }
        return rows.sortedWith(
            compareBy<Row>({ it.category }, { it.location }, { it.name.lowercase(Locale.ROOT) }),
        )
    }

    private fun classify(
        entry: ModelEntry,
        normName: String,
    ): Pair<String, String> {
        categoryOverrides[normName]?.let { return it }
        if (entry.isLaunchArg || entry.modelFile == "Settings.kt") {
            return "launch-only" to "emitted on the server launch line"
        }
        if (externalNamePattern.containsMatchIn(entry.name)) {
            return "external-service" to "name indicates an external endpoint"
        }
        if (entry.modelType == "List<Int>" || entry.modelType == "List<String>") {
            return "server-effective" to "list/policy option; verify loaded plus engine behavior"
        }
        return "server-effective" to "gameplay/server state"
    }

    private fun collectModelEntries(): List<ModelEntry> {
        val iniClasses =
            listOf(
                IniModel(
                    SessionSettings::class,
                    "GameUserSettings.kt",
                    "Configuration Files > GameUserSettings.ini > [SessionSettings]",
                ),
                IniModel(
                    MessageOfTheDay::class,
                    "GameUserSettings.kt",
                    "Configuration Files > GameUserSettings.ini > [MessageOfTheDay]",
                ),
                IniModel(
                    ServerSettings::class,
                    "GameUserSettings.kt",
                    "Configuration Files > GameUserSettings.ini > [ServerSettings]",
                ),
                IniModel(ShooterGameMode::class, "Game.kt", "Configuration Files > Game.ini"),
            )
        val result = mutableListOf<ModelEntry>()
        iniClasses.forEach { model ->
            val defaultInstance = instantiate(model.type)
            val constructorParameters =
                model.type.primaryConstructor
                    ?.parameters
                    .orEmpty()
                    .associateBy { it.name }
            for (property in model.type.memberProperties) {
                val iniProperty = property.findAnnotation<IniProperty>() ?: continue
                val field =
                    runCatching {
                        model.type.java.getDeclaredField(property.name)
                    }.getOrNull()
                val unsure =
                    property.findAnnotation<Unsure>() != null ||
                        constructorParameters[property.name]?.findAnnotation<Unsure>() != null ||
                        field?.isAnnotationPresent(Unsure::class.java) == true
                val value = runCatching { property.getter.call(defaultInstance) }.getOrNull()
                result +=
                    ModelEntry(
                        location = model.location,
                        name = iniProperty.name,
                        modelFile = model.file,
                        modelField = property.name,
                        modelType = formatType(property.returnType) ?: defaultInstanceType(value),
                        unsure = unsure,
                        isLaunchArg = false,
                    )
            }
        }

        val cliClasses = listOf(Administration::class, Options::class)
        for (type in cliClasses) {
            val defaultInstance = instantiate(type)
            val propertiesByName = type.memberProperties.associateBy { it.name }
            val constructorParameters =
                type.primaryConstructor
                    ?.parameters
                    .orEmpty()
                    .associateBy { it.name }
            for (field in type.java.declaredFields) {
                val option = field.getAnnotation(ArgOption::class.java) ?: continue
                val property = propertiesByName[field.name] ?: continue
                val unsure =
                    property.findAnnotation<Unsure>() != null ||
                        constructorParameters[field.name]?.findAnnotation<Unsure>() != null ||
                        field.isAnnotationPresent(Unsure::class.java)
                val value = runCatching { property.getter.call(defaultInstance) }.getOrNull()
                result +=
                    ModelEntry(
                        location = "Command line options",
                        name = option.name,
                        modelFile = "Settings.kt",
                        modelField = property.name,
                        modelType = formatType(property.returnType) ?: defaultInstanceType(value),
                        unsure = unsure,
                        isLaunchArg = true,
                    )
            }
        }
        return result
    }

    private data class IniModel(
        val type: KClass<*>,
        val file: String,
        val location: String,
    )

    private fun instantiate(type: KClass<*>): Any =
        type.primaryConstructor?.callBy(emptyMap())
            ?: type.java.getDeclaredConstructor().newInstance()

    private fun formatType(type: KType): String? {
        val classifier = type.classifier
        val name =
            when (classifier) {
                Boolean::class -> "Boolean"
                Float::class -> "Float"
                Int::class -> "Int"
                String::class -> "String"
                List::class -> "List"
                Map::class -> "Map"
                else -> (classifier as? KClass<*>)?.simpleName ?: return null
            }
        val arguments =
            if (type.arguments.isEmpty()) {
                ""
            } else {
                type.arguments.joinToString(prefix = "<", postfix = ">") { argument ->
                    argument.type?.let(::formatType) ?: "*"
                }
            }
        return name + arguments + if (type.isMarkedNullable) "?" else ""
    }

    private fun defaultInstanceType(value: Any?): String =
        when (value) {
            is Boolean -> "Boolean"
            is Float -> "Float"
            is Int -> "Int"
            is String -> "String"
            else -> value?.javaClass?.simpleName ?: "Unknown"
        }

    internal fun readWikiRows(csvPath: Path): List<WikiRow> {
        val table = parseCsv(Files.readString(csvPath, StandardCharsets.UTF_8))
        if (table.isEmpty()) return emptyList()
        val header = table.first().map { it.removePrefix("\uFEFF").trim() }
        val locationIndex = header.indexOf("Location")
        val nameIndex = header.indexOf("name")
        val inAsaIndex = header.indexOf("inASA")
        val implementedIndex = header.indexOf("implemented")
        if (locationIndex < 0 || nameIndex < 0) return emptyList()
        return table.drop(1).mapNotNull { columns ->
            if (columns.size <= maxOf(locationIndex, nameIndex)) return@mapNotNull null
            WikiRow(
                location = columns[locationIndex],
                name = columns[nameIndex],
                inAsa = columns.getOrElse(inAsaIndex) { "" },
                implemented = columns.getOrElse(implementedIndex) { "" },
            )
        }
    }

    fun renderCsv(rows: List<Row>): String {
        val builder = StringBuilder()
        builder.append(csvHeader.joinToString(",") { csvEscape(it) }).append('\n')
        rows.forEach { row ->
            builder.append(row.values().joinToString(",") { csvEscape(it) }).append('\n')
        }
        return builder.toString()
    }

    fun renderMarkdown(rows: List<Row>): String {
        val byCategory = rows.groupingBy { it.category }.eachCount()
        val byInAsa = rows.groupingBy { it.inAsa.ifBlank { "(blank)" } }.eachCount()
        val unsure = rows.count { it.unsure }

        return buildString {
            appendLfLine("# Settings verification matrix")
            appendLfLine()
            appendLfLine("Generated by `./gradlew :core:generateVerificationMatrix`; see")
            appendLfLine("`docs/settings-verification-plan.md` for the verification levels and probe design.")
            appendLfLine()
            appendLfLine("> Status is the starting point for implementation. `planned` does not mean verified.")
            appendLfLine()
            appendLfLine("## Summary")
            appendLfLine()
            appendLfLine("- Modelled options: **${rows.size}**")
            appendLfLine("- `inASA=Unknown` (@Unsure): **$unsure**")
            appendLfLine()
            appendLfLine("| Category | Options | Target levels | Probe kind |")
            appendLfLine("|---|---:|---|---|")
            categories.forEach { category ->
                appendLfLine(
                    "| `$category` | ${byCategory[category] ?: 0} | " +
                        "`${targetLevels.getValue(category)}` | ${probeKinds.getValue(category)} |",
                )
            }
            appendLfLine()
            appendLfLine("## Categories")
            appendLfLine()
            appendLfLine(
                "- **server-effective** - loaded by the server and observable through server/game state; target V1, V2 and V3.",
            )
            appendLfLine(
                "- **launch-only** - emitted as a launch argument; verify the process command line, engine-parsed options and representative behavior.",
            )
            appendLfLine(
                "- **client-only** - server loads it for clients (HUD, camera, gamma, MOTD); V3 needs a real client and is tracked as manual.",
            )
            appendLfLine(
                "- **external-service** - consumed against an HTTP endpoint or remote list; verify loaded value plus a local mock service.",
            )
            appendLfLine(
                "- **loaded-only** - loaded into runtime config with no independent server-side behavior probe yet.",
            )
            appendLfLine()
            appendLfLine("## by inASA")
            appendLfLine()
            appendLfLine("| inASA | Options |")
            appendLfLine("|---|---:|")
            byInAsa.keys.sorted().forEach { key ->
                appendLfLine("| `$key` | ${byInAsa.getValue(key)} |")
            }
            appendLfLine()
            appendLfLine("## Files")
            appendLfLine()
            appendLfLine(
                "- `docs/settings-verification-matrix.csv` - full per-option matrix (category, target levels, status, notes).",
            )
        }
    }

    internal fun csvEscape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    internal fun parseCsv(text: String): List<List<String>> {
        val source = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < source.length) {
            val char = source[index]
            if (inQuotes) {
                if (char == '"') {
                    if (index + 1 < source.length && source[index + 1] == '"') {
                        field.append('"')
                        index += 2
                    } else {
                        inQuotes = false
                        index++
                    }
                } else {
                    field.append(char)
                    index++
                }
                continue
            }
            when (char) {
                '"' -> {
                    inQuotes = true
                    index++
                }
                ',' -> {
                    row.add(field.toString())
                    field.clear()
                    index++
                }
                '\r' -> {
                    if (index + 1 < source.length && source[index + 1] == '\n') index++
                    row.add(field.toString())
                    field.clear()
                    rows.add(row)
                    row = mutableListOf()
                    index++
                }
                '\n' -> {
                    row.add(field.toString())
                    field.clear()
                    rows.add(row)
                    row = mutableListOf()
                    index++
                }
                else -> {
                    field.append(char)
                    index++
                }
            }
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }

    private fun defaultRepoRoot(): Path {
        var current = Path.of("").toAbsolutePath()
        while (true) {
            if (Files.exists(current.resolve("ArkServerOptions.csv"))) return current
            val parent = current.parent ?: return Path.of("").toAbsolutePath()
            current = parent
        }
    }
}
