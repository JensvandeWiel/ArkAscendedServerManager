package eu.wynq.arkascendedservermanager.core.verification

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Phase3BacklogTest {
    private val repoRoot: Path = run {
        var current = Path.of("").toAbsolutePath()
        while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
            current = current.parent ?: error("ArkServerOptions.csv not found")
        }
        current
    }

    @Test
    fun `unknown options are prioritized first across all systems`() {
        val matrix = VerificationMatrix.build(repoRoot)
        val rows = Phase3Backlog.build(matrix)
        assertEquals(matrix.size, rows.size)
        assertTrue(rows.all { it.priority in Phase3Backlog.priorityOrder })
        assertTrue(rows.all { it.family in Phase3Backlog.familyOrder })

        val unknown = rows.filter { it.inAsa == "Unknown" }
        assertEquals(matrix.count { it.inAsa == "Unknown" }, unknown.size)
        assertTrue(unknown.all { it.priority.startsWith("P0-") })

        val p0Order = Phase3Backlog.priorityOrder.take(3)
        val firstNonP0 = rows.indexOfFirst { it.priority !in p0Order }
        assertTrue(firstNonP0 > 0)
        assertTrue(rows.take(firstNonP0).all { it.priority in p0Order })

        val p0Counts = rows.filter { it.priority.startsWith("P0-") }
            .groupingBy { it.category }
            .eachCount()
        assertEquals(59, p0Counts["server-effective"])
        assertEquals(8, p0Counts["launch-only"])
        assertEquals(1, p0Counts["external-service"])
    }

    @Test
    fun `includes every system family and matches committed backlog files`() {
        val rows = Phase3Backlog.build(VerificationMatrix.build(repoRoot))
        val families = rows.map { it.family }.toSet()
        assertTrue("Breeding, Eggs & Imprinting" in families)
        assertTrue("Structures, Building & Decay" in families)
        assertTrue("Items, Crops, Loot & Spoiling" in families)
        assertTrue("Server, Network, Admin & Logging" in families)
        assertTrue(families.size >= 10)

        val csv = Phase3Backlog.renderCsv(rows)
        val markdown = Phase3Backlog.renderMarkdown(rows)
        val csvOnDisk = String(
            Files.readAllBytes(repoRoot.resolve("docs/settings-verification-phase3-backlog.csv")),
            StandardCharsets.UTF_8,
        )
        val mdOnDisk = String(
            Files.readAllBytes(repoRoot.resolve("docs/settings-verification-phase3-backlog.md")),
            StandardCharsets.UTF_8,
        )
        assertEquals(csv, csvOnDisk, "Phase 3 backlog CSV is stale; run ./gradlew :core:generatePhase3Backlog")
        assertEquals(markdown, mdOnDisk, "Phase 3 backlog markdown is stale; run ./gradlew :core:generatePhase3Backlog")
        assertTrue(markdown.contains("P0-unknown-server"))
        assertTrue(markdown.contains("inASA=Unknown"))
    }
}
