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
        val v3Probes = Phase3Evidence.readV3Probes(
            repoRoot.resolve("tools/verification/evidence/ark-102.5-v3-probes.json"),
        )
        val closures = Phase3Evidence.readClosures(
            repoRoot.resolve("tools/verification/evidence/phase3-closures.json"),
        )
        return Phase3Evidence.build(matrix, discovery, hooks, findings, v3Probes, closures) to hooks
    }

    @Test
    fun `builds cross-family evidence ledger without fabricating v3 evidence`() {
        val (rows, hooks) = loadRows()
        assertEquals(293, rows.size)
        assertEquals(34, hooks.hooks.size)
        assertEquals(30, hooks.hooks.count { it.observed })

        val hookObserved = rows.filter { it.v2Status == "hook-observed" }
        assertEquals(56, hookObserved.size)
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

        val verified = rows.filter { it.v3Status == "verified-effective" }
        assertEquals(
            setOf(
                "BabyCuddleIntervalMultiplier",
                "BabyFoodConsumptionSpeedMultiplier",
                "BabyImprintAmountMultiplier",
                "DinoCharacterFoodDrainMultiplier",
                "DinoClassDamageMultipliers",
                "DinoClassResistanceMultipliers",
                "DinoDamageMultiplier",
                "DinoSpawnWeightMultipliers",
                "DayCycleSpeedScale",
                "DayTimeSpeedScale",
                "EggHatchSpeedMultiplier",
                "HarvestResourceItemAmountClassMultipliers",
                "ItemStackSizeMultiplier",
                "MatingIntervalMultiplier",
                "OverrideEngramEntries",
                "OverrideEngramEntries",
                "NightTimeSpeedScale",
                "PvEStructureDecayPeriodMultiplier",
                "TamedDinoCharacterFoodDrainMultiplier",
                "TamedDinoClassDamageMultipliers",
                "TamedDinoClassResistanceMultipliers",
                "TamedDinoDamageMultiplier",
                "WildDinoCharacterFoodDrainMultiplier",
            ),
            verified.map { it.option }.toSet(),
        )
        assertTrue(verified.all { it.gateStatus == "closed" })

        assertEquals(61, rows.count { it.v1Status == "launch-line-verified" })
        assertTrue(rows.filter { it.v1Status == "launch-line-verified" }.all { it.category == "launch-only" })
        assertEquals(17, rows.count { it.v3Status == "closed-client-only" })
        assertEquals(8, rows.count { it.v3Status == "closed-external-service" })
        assertEquals(9, rows.count { it.v3Status == "closed-app-only" })
        assertEquals(237, rows.count { it.gateStatus == "blocked" })
        assertTrue(rows.any { it.option == "ServerCrosshair" && it.v3Status == "closed-client-only" })
        assertTrue(rows.any { it.option == "BanListURL" && it.v3Status == "closed-external-service" })
        assertTrue(rows.any { it.option == "OldConsole" && it.v3Status == "closed-app-only" })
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
        assertTrue(markdown.contains("## Phase 3 gate: **BLOCKED**"))
        assertTrue(markdown.contains("verified-effective"))
    }

    @Test
    fun `closure artifacts and checklists are deterministic and complete`() {
        val matrix = VerificationMatrix.build(repoRoot)
        val closures = Phase3Closures.build(matrix)
        assertEquals(34, closures.size)
        assertEquals(17, closures.count { it.reason == "client-only" })
        assertEquals(8, closures.count { it.reason == "external-service-mock-required" })
        assertEquals(9, closures.count { it.reason == "app-only-not-server-option" })
        assertEquals(closures.size, closures.map { it.option.lowercase() + it.reason }.toSet().size + 0)
        assertEquals(
            Phase3Closures.renderJson(closures),
            String(Files.readAllBytes(repoRoot.resolve("tools/verification/evidence/phase3-closures.json")), StandardCharsets.UTF_8),
        )
        assertEquals(
            Phase3Closures.renderClientChecklist(matrix),
            String(Files.readAllBytes(repoRoot.resolve("docs/verification/client-checklist.md")), StandardCharsets.UTF_8),
        )
        assertEquals(
            Phase3Closures.renderExternalChecklist(matrix),
            String(Files.readAllBytes(repoRoot.resolve("docs/verification/external-service-checklist.md")), StandardCharsets.UTF_8),
        )
    }
}
