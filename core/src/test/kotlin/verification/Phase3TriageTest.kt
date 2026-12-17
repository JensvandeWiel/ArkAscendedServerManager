package eu.wynq.arkascendedservermanager.core.verification

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Phase3TriageTest {
    private val repoRoot: Path = run {
        var current = Path.of("").toAbsolutePath()
        while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
            current = current.parent ?: error("ArkServerOptions.csv not found")
        }
        current
    }

    @Test
    fun `triages P0 unknown options against live discovery snapshot`() {
        val matrix = VerificationMatrix.build(repoRoot)
        val evidence = Phase3Triage.readDiscoveryEvidence(repoRoot.resolve("docs/settings-runtime-discovery.csv"))
        val hints = Phase3Triage.readWikiHints(repoRoot.resolve("ArkServerOptions.csv"))
        val rows = Phase3Triage.build(matrix, evidence, hints)

        assertEquals(68, rows.size)
        assertEquals(58, rows.count { it.directRuntimeProperty })
        assertEquals(10, rows.count { !it.directRuntimeProperty })
        assertTrue(rows.all { it.inAsa == "Unknown" })
        assertTrue(rows.all { it.priority.startsWith("P0-") })

        val allowed = rows.single { it.option == "bAllowCustomRecipes" }
        assertTrue(allowed.directRuntimeProperty)
        assertTrue(allowed.evidence.any { it.property == "bAllowCustomRecipes" })

        val multiHome = rows.single { it.option == "MultiHome" }
        assertFalse(multiHome.directRuntimeProperty)
        assertTrue(multiHome.nextAction.contains("No direct scalar property"))

        val launchUnknown = rows.filter { it.category == "launch-only" }
        assertEquals(8, launchUnknown.size)
        assertTrue(launchUnknown.none { it.directRuntimeProperty })
        val externalUnknown = rows.single { it.category == "external-service" }
        assertEquals("CustomDynamicConfigUrl", externalUnknown.option)
        assertTrue(rows.any { it.wikiHint.isNotBlank() })
    }

    @Test
    fun `renders deterministic triage and matches committed docs`() {
        val matrix = VerificationMatrix.build(repoRoot)
        val rows = Phase3Triage.build(
            matrix,
            Phase3Triage.readDiscoveryEvidence(repoRoot.resolve("docs/settings-runtime-discovery.csv")),
            Phase3Triage.readWikiHints(repoRoot.resolve("ArkServerOptions.csv")),
        )
        val csv = Phase3Triage.renderCsv(rows)
        val markdown = Phase3Triage.renderMarkdown(rows)
        assertEquals(
            csv,
            String(Files.readAllBytes(repoRoot.resolve("docs/settings-verification-p0-triage.csv")), StandardCharsets.UTF_8),
            "P0 triage CSV is stale; run ./gradlew :core:generatePhase3Triage",
        )
        assertEquals(
            markdown,
            String(Files.readAllBytes(repoRoot.resolve("docs/settings-verification-p0-triage.md")), StandardCharsets.UTF_8),
            "P0 triage markdown is stale; run ./gradlew :core:generatePhase3Triage",
        )
        assertTrue(markdown.contains("Direct runtime property observed (58)"))
        assertTrue(markdown.contains("No direct runtime property (10)"))
        assertTrue(csv.contains("direct-property-observed"))
        assertTrue(csv.contains("no-direct-runtime-property"))
    }
}
