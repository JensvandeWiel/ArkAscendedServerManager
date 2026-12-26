package eu.wynq.arkascendedservermanager.verification

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Phase3ClosuresTest {
    private val repoRoot: Path =
        run {
            var current = Path.of("").toAbsolutePath()
            while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
                current = current.parent ?: error("ArkServerOptions.csv not found")
            }
            current
        }

    private fun row(
        name: String,
        category: String,
        implemented: String = "Yes",
        modelFile: String = "GameUserSettings.kt",
        modelField: String = name,
    ) = VerificationMatrix.Row(
        location = "TestSection",
        name = name,
        modelFile = modelFile,
        modelField = modelField,
        modelType = "Boolean",
        inAsa = "Yes",
        unsure = false,
        implemented = implemented,
        category = category,
        targetLevels = "V1",
        probeKind = "runtime-config",
        status = "planned",
        notes = "",
    )

    @Test
    fun `build emits closures only for non-server-verifiable categories and app-only helpers`() {
        val rows =
            listOf(
                row("ServerCrosshair", "client-only"),
                row("BanListURL", "external-service"),
                row("HelperPlumbing", "server-effective", implemented = "app-only"),
                row("TamingSpeedMultiplier", "server-effective", implemented = "Yes"),
            )

        val closures = Phase3Closures.build(rows)
        assertEquals(3, closures.size)
        val byOption = closures.associateBy { it.option }

        val client = byOption.getValue("ServerCrosshair")
        assertEquals("client-only-servercrosshair", client.id)
        assertEquals("client-only", client.reason)
        assertEquals("manual-client-checklist", client.proofType)
        assertEquals("docs/verification/client-checklist.md#servercrosshair", client.proofPath)

        val external = byOption.getValue("BanListURL")
        assertEquals("external-service-banlisturl", external.id)
        assertEquals("external-service-mock-required", external.reason)
        assertEquals("mock-http-checklist", external.proofType)
        assertEquals("docs/verification/external-service-checklist.md#banlisturl", external.proofPath)

        val appOnly = byOption.getValue("HelperPlumbing")
        assertEquals("app-only-helperplumbing", appOnly.id)
        assertEquals("app-only-not-server-option", appOnly.reason)
        assertEquals("matrix-app-only", appOnly.proofType)
        assertEquals("docs/settings-verification-matrix.csv", appOnly.proofPath)

        assertFalse(byOption.containsKey("TamingSpeedMultiplier"))
        assertTrue(closures.zipWithNext().all { (a, b) -> compareValues(a.reason, b.reason) <= 0 })
    }

    @Test
    fun `renders closures json and checklists with anchored option entries`() {
        val rows =
            listOf(
                row("ServerCrosshair", "client-only"),
                row("BanListURL", "external-service"),
                row("TamingSpeedMultiplier", "server-effective"),
            )
        val closures = Phase3Closures.build(rows)

        val json = Phase3Closures.renderJson(closures)
        assertTrue(json.contains("\"schema_version\": 1"))
        assertTrue(json.contains("\"option\"") || json.contains("\"options\""))
        assertTrue(json.contains("\"ServerCrosshair\""))
        assertTrue(json.contains("\"docs/verification/client-checklist.md#servercrosshair\""))

        val client = Phase3Closures.renderClientChecklist(rows)
        assertTrue(client.contains("| `ServerCrosshair` (`#servercrosshair`) |"))
        assertFalse(client.contains("BanListURL"))

        val external = Phase3Closures.renderExternalChecklist(rows)
        assertTrue(external.contains("| `BanListURL` (`#banlisturl`) |"))
        assertFalse(external.contains("ServerCrosshair"))
    }

    @Test
    fun `committed closure artifacts are current`() {
        val matrix = VerificationMatrix.build(repoRoot)
        val closures = Phase3Closures.build(matrix)

        val expectedFiles =
            mapOf(
                "tools/verification/evidence/phase3-closures.json" to Phase3Closures.renderJson(closures),
                "docs/verification/client-checklist.md" to Phase3Closures.renderClientChecklist(matrix),
                "docs/verification/external-service-checklist.md" to Phase3Closures.renderExternalChecklist(matrix),
            )
        expectedFiles.forEach { (relativePath, expected) ->
            val actual = readUtf8Normalized(repoRoot.resolve(relativePath))
            assertEquals(expected, actual, "$relativePath is stale; run ./gradlew :core:generatePhase3Closures")
        }
    }
}
