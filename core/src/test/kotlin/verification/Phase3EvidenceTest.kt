package eu.wynq.arkascendedservermanager.core.verification

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Phase3EvidenceTest {
    private val repoRoot: Path = run {
        var current = Path.of("").toAbsolutePath()
        while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
            current = current.parent ?: error("ArkServerOptions.csv not found")
        }
        current
    }

    private fun loadRows(): Pair<List<Phase3Evidence.Row>, Phase3Evidence.HookEvidence> {
        val matrix = VerificationMatrix.build(repoRoot)
        val discovery = Phase3Triage.readDiscoveryEvidence(repoRoot.resolve("docs/settings-runtime-discovery.csv"))
        val hooks = Phase3Evidence.readHookEvidence(
            repoRoot.resolve("tools/verification/evidence/ark-102.5-phase3-hooks.json"),
        )
        val findings = Phase3Evidence.readFindings(
            repoRoot.resolve("tools/verification/evidence/ark-102.5-known-findings.json"),
        )
        return Phase3Evidence.build(matrix, discovery, hooks, findings) to hooks
    }

    @Test
    fun `builds cross-family evidence ledger without fabricating v3 evidence`() {
        val (rows, hooks) = loadRows()
        assertEquals(293, rows.size)
        assertEquals(10, hooks.hooks.size)
        assertTrue(hooks.hooks.all { it.observed })

        val hookObserved = rows.filter { it.v2Status == "hook-observed" }
        assertEquals(36, hookObserved.size)
        val coveredFamilies = hookObserved.map { it.family }.toSet()
        assertEquals(10, coveredFamilies.size)
        assertFalse("External Services & URLs" in coveredFamilies)

        val baby = rows.single { it.option == "BabyMatureSpeedMultiplier" }
        assertEquals("v3-finding-open", baby.v3Status)
        assertEquals("loaded-observed", baby.v1Status)
        assertEquals("hook-observed", baby.v2Status)

        val maxPersonal = rows.single { it.option == "MaxPersonalTamedDinos" }
        assertEquals("semantics-finding-open", maxPersonal.v3Status)

        val playerDamage = rows.single { it.option == "PlayerDamageMultiplier" }
        assertEquals("hook-observed", playerDamage.v2Status)
        assertEquals("behavior-probe-required", playerDamage.v3Status)

        assertEquals(61, rows.count { it.v1Status == "launch-line-verified" })
        assertTrue(rows.filter { it.v1Status == "launch-line-verified" }.all { it.category == "launch-only" })
        assertTrue(rows.filter { it.category == "client-only" }.all { it.v3Status == "manual-client-required" })
        assertTrue(rows.filter { it.category == "external-service" }.all { it.v3Status == "mock-service-required" })
        assertTrue(rows.none { it.v3Status == "behavior-verified" })
    }

    @Test
    fun `matches committed evidence artifacts and has no secrets`() {
        val (rows, hooks) = loadRows()
        val csv = Phase3Evidence.renderCsv(rows)
        val markdown = Phase3Evidence.renderMarkdown(rows, hooks)
        assertEquals(
            csv,
            String(Files.readAllBytes(repoRoot.resolve("docs/settings-verification-phase3-evidence.csv")), StandardCharsets.UTF_8),
            "Phase 3 evidence CSV is stale; run ./gradlew :core:generatePhase3Evidence",
        )
        assertEquals(
            markdown,
            String(Files.readAllBytes(repoRoot.resolve("docs/settings-verification-phase3-evidence.md")), StandardCharsets.UTF_8),
            "Phase 3 evidence markdown is stale; run ./gradlew :core:generatePhase3Evidence",
        )
        val artifact = String(
            Files.readAllBytes(repoRoot.resolve("tools/verification/evidence/ark-102.5-phase3-hooks.json")),
            StandardCharsets.UTF_8,
        )
        assertTrue(artifact.contains("phase3.json"))
        assertFalse(artifact.contains("ServerAdminPassword="))
        assertFalse(artifact.contains("a90abf15b72abb51"))
        assertTrue(markdown.contains("Families with observed V2 hook options: **10/11**"))
        assertTrue(markdown.contains("External Services & URLs"))
    }
}
