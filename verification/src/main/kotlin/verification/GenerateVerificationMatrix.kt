package eu.wynq.arkascendedservermanager.verification

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

fun main(args: Array<String>) {
    val check = args.contains("--check")
    val repoRoot = Path.of("").toAbsolutePath()
    val rows = VerificationMatrix.build(repoRoot)
    val csv = VerificationMatrix.renderCsv(rows)
    val markdown = VerificationMatrix.renderMarkdown(rows)
    val csvPath = repoRoot.resolve("docs/settings-verification-matrix.csv")
    val markdownPath = repoRoot.resolve("docs/settings-verification-matrix.md")

    if (check) {
        val stale =
            buildList {
                if (Files.exists(csvPath)) {
                    if (readUtf8Normalized(csvPath) != csv) {
                        add(repoRoot.relativize(csvPath).toString())
                    }
                } else {
                    add(repoRoot.relativize(csvPath).toString())
                }
                if (Files.exists(markdownPath)) {
                    if (readUtf8Normalized(markdownPath) != markdown) {
                        add(repoRoot.relativize(markdownPath).toString())
                    }
                } else {
                    add(repoRoot.relativize(markdownPath).toString())
                }
            }
        if (stale.isNotEmpty()) {
            System.err.println("stale verification matrix files: ${stale.joinToString(", ")}")
            System.err.println("run: ./gradlew :core:generateVerificationMatrix")
            kotlin.system.exitProcess(1)
        }
        println("verification matrix is up to date (${rows.size} options)")
        return
    }

    Files.createDirectories(csvPath.parent)
    Files.write(csvPath, csv.toByteArray(StandardCharsets.UTF_8))
    Files.write(markdownPath, markdown.toByteArray(StandardCharsets.UTF_8))
    val summary =
        VerificationMatrix.categories.joinToString(", ") { category ->
            "$category=${rows.count { it.category == category }}"
        }
    println("wrote ${csvPath.fileName} and ${markdownPath.fileName} (${rows.size} options: $summary)")
}
