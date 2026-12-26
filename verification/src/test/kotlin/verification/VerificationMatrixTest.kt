package eu.wynq.arkascendedservermanager.verification

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VerificationMatrixTest {
    private val repoRoot: Path =
        run {
            var current = Path.of("").toAbsolutePath()
            while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
                current = current.parent ?: error("ArkServerOptions.csv not found")
            }
            current
        }
    private val rows = VerificationMatrix.build(repoRoot)
    private val byName = rows.groupBy { it.name }

    @Test
    fun `all modelled options are present once`() {
        assertEquals(293, rows.size)
        val keys = rows.map { Triple(it.location, it.name, it.modelField) }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(rows.any { it.modelFile == "Settings.kt" })
        assertTrue(rows.any { it.modelFile == "Game.kt" })
        assertTrue(rows.any { it.modelFile == "GameUserSettings.kt" })
    }

    @Test
    fun `CLI options are launch-only`() {
        val row = byName.getValue("NoDinos").single()
        assertEquals("launch-only", row.category)
        assertEquals("V1,V2,V3", row.targetLevels)
        assertTrue(row.probeKind.contains("cmdline"))
    }

    @Test
    fun `baby setting is server-effective`() {
        val row = byName.getValue("BabyMatureSpeedMultiplier").single()
        assertEquals("server-effective", row.category)
        assertEquals("V1,V2,V3", row.targetLevels)
        assertEquals("planned", row.status)
    }

    @Test
    fun `external and client overrides are applied`() {
        assertEquals("external-service", byName.getValue("BanListURL").single().category)
        assertEquals("external-service", byName.getValue("CustomNotificationURL").single().category)
        assertEquals("client-only", byName.getValue("ServerCrosshair").single().category)
        assertEquals("client-only", byName.getValue("AllowThirdPersonPlayer").single().category)
    }

    @Test
    fun `render is deterministic and matches committed docs`() {
        val csv = VerificationMatrix.renderCsv(rows)
        val markdown = VerificationMatrix.renderMarkdown(rows)
        assertEquals(csv, VerificationMatrix.renderCsv(VerificationMatrix.build(repoRoot)))

        val csvOnDisk = readUtf8Normalized(repoRoot.resolve("docs/settings-verification-matrix.csv"))
        val mdOnDisk = readUtf8Normalized(repoRoot.resolve("docs/settings-verification-matrix.md"))
        assertEquals(
            csv,
            csvOnDisk,
            "docs/settings-verification-matrix.csv is stale; run ./gradlew :core:generateVerificationMatrix",
        )
        assertEquals(
            markdown,
            mdOnDisk,
            "docs/settings-verification-matrix.md is stale; run ./gradlew :core:generateVerificationMatrix",
        )
        VerificationMatrix.categories.forEach { category ->
            assertTrue(markdown.contains("`$category`"))
        }
        assertTrue(markdown.contains("Modelled options: **${rows.size}**"))
    }

    @Test
    fun `CSV parser handles quoted commas and embedded newlines`() {
        val parsed = VerificationMatrix.parseCsv("a,b\r\n\"x,y\",\"line1\nline2\"\r\n")
        assertEquals(2, parsed.size)
        assertEquals(listOf("a", "b"), parsed[0])
        assertEquals(listOf("x,y", "line1\nline2"), parsed[1])
    }

    @Test
    fun `normalization matches wiki option names`() {
        assertEquals("port", VerificationMatrix.normalizeOptionName("?Port=<Server Port>"))
        assertEquals(
            "perlevelstatsmultiplier_dinotamed",
            VerificationMatrix.normalizeOptionName("PerLevelStatsMultiplier_DinoTamed'''<_type>'''[0]"),
        )
        assertFalse(VerificationMatrix.normalizeOptionName("-AlwaysTickDedicatedSkeletalMeshes").isEmpty())
    }
}
