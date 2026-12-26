package eu.wynq.arkascendedservermanager.verification

import java.nio.file.Files
import java.nio.file.Path

/**
 * Generates the runtime option discovery report from a probe JSONL file:
 *
 *   java ... DiscoveryReportMainKt --reflection <probe.jsonl> [--out-dir docs]
 *
 * It diffs reflected runtime properties against the modelled options and the wiki
 * option CSV, and writes:
 *   - settings-runtime-discovery.md
 *   - settings-runtime-discovery.csv
 *   - settings-usecases.csv
 */
fun main(args: Array<String>) {
    var reflectionFile: String? = null
    var outDir = "docs"
    var index = 0
    while (index < args.size) {
        when (val arg = args[index]) {
            "--reflection" -> reflectionFile = args.getOrNull(++index) ?: error("--reflection needs a value")
            "--out-dir" -> outDir = args.getOrNull(++index) ?: error("--out-dir needs a value")
            else -> error("unknown argument: $arg")
        }
        index++
    }
    val reflectionPath = Path.of(reflectionFile ?: error("--reflection <probe.jsonl> is required"))
    val repoRoot = findRepoRoot()
    val reflectionEvent = ReflectionDumpParser.latestReflectionEvent(reflectionPath)
    val reflected = ReflectionDumpParser.parse(reflectionEvent)
    val modelled = VerificationMatrix.build(repoRoot)
    val wiki = RuntimeDiscovery.readWikiOptionRows(repoRoot.resolve("ArkServerOptions.csv"))
    val report = RuntimeDiscovery.analyze(reflected, modelled, wiki)

    val outputDir = Path.of(outDir)
    val target = if (outputDir.isAbsolute) outputDir else repoRoot.resolve(outputDir)
    writeReport(target, report, modelled, wiki)
    println(
        "discovery report: ${report.reflectedClasses.size} classes, ${report.totalProperties} properties, " +
            "${report.matchedCount} matches, ${report.newCandidates.size} new candidates, " +
            "${report.missingModelled.size} modelled-missing, ${report.wikiOptionsNotModelled.size} wiki-not-modelled",
    )
}

private fun writeReport(
    outputDir: Path,
    report: DiscoveryReport,
    modelled: List<VerificationMatrix.Row>,
    wiki: List<WikiOptionRow>,
) {
    Files.createDirectories(outputDir)
    Files.writeString(
        outputDir.resolve("settings-runtime-discovery.md"),
        RuntimeDiscovery.renderDiscoveryMarkdown(report),
    )
    Files.writeString(outputDir.resolve("settings-runtime-discovery.csv"), RuntimeDiscovery.renderDiscoveryCsv(report))
    Files.writeString(
        outputDir.resolve("settings-usecases.csv"),
        RuntimeDiscovery.renderUseCasesCsv(modelled, wiki, report),
    )
}

private fun findRepoRoot(): Path {
    var current = Path.of("").toAbsolutePath()
    while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
        current = current.parent ?: error("ArkServerOptions.csv not found from current directory")
    }
    return current
}
