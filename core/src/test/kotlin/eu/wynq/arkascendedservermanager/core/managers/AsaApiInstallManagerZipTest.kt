package eu.wynq.arkascendedservermanager.core.managers

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.readText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AsaApiInstallManagerZipTest {
    private lateinit var tempDir: Path

    @BeforeTest
    fun setUp() {
        tempDir = Files.createTempDirectory("aasm-zip-test")
    }

    @AfterTest
    fun tearDown() {
        tempDir.toFile().deleteRecursively()
    }

    private fun zipBytes(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, content) in entries) {
                zip.putNextEntry(ZipEntry(name))
                if (!name.endsWith("/")) {
                    zip.write(content)
                }
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun `extractZipSafely extracts nested files inside normalized root`() {
        val root = tempDir.resolve("install/sub/..")
        val archive =
            zipBytes(
                listOf(
                    "plugins/" to ByteArray(0),
                    "plugins/example.dll" to "binary-content".toByteArray(),
                ),
            )

        AsaApiInstallManager.extractZipSafely(ByteArrayInputStream(archive), root)

        val extracted = tempDir.resolve("install/plugins/example.dll")
        assertTrue(extracted.toFile().isFile)
        assertEquals("binary-content", extracted.readText())
    }

    @Test
    fun `extractZipSafely blocks zip-slip path traversal`() {
        val root = tempDir.resolve("install")
        val archive =
            zipBytes(
                listOf(
                    "../escaped.txt" to "pwned".toByteArray(),
                ),
            )

        assertFailsWith<SecurityException> {
            AsaApiInstallManager.extractZipSafely(ByteArrayInputStream(archive), root)
        }
        assertFalse(tempDir.resolve("escaped.txt").toFile().exists())
    }

    @Test
    fun `extractZipSafely rejects intermediate symlinks and leaves no partial files`() {
        val root = tempDir.resolve("install").also { Files.createDirectories(it) }
        val outside = tempDir.resolve("outside").also { Files.createDirectories(it) }
        // Creating symlinks needs developer mode or elevation on Windows.
        if (runCatching { Files.createSymbolicLink(root.resolve("link"), outside) }.isFailure) return
        val archive =
            zipBytes(
                listOf(
                    "first.txt" to "ok".toByteArray(),
                    "link/sub/escaped.txt" to "pwned".toByteArray(),
                ),
            )

        assertFailsWith<SecurityException> {
            AsaApiInstallManager.extractZipSafely(ByteArrayInputStream(archive), root)
        }
        assertFalse(outside.resolve("sub").toFile().exists())
        assertFalse(root.resolve("first.txt").toFile().exists())
    }

    @Test
    fun `extractZipSafely leaves no partial or staging files when a later entry fails`() {
        val root = tempDir.resolve("install")
        val archive =
            zipBytes(
                listOf(
                    "first.txt" to "ok".toByteArray(),
                    "../escaped.txt" to "pwned".toByteArray(),
                ),
            )

        assertFailsWith<SecurityException> {
            AsaApiInstallManager.extractZipSafely(ByteArrayInputStream(archive), root)
        }
        assertFalse(root.resolve("first.txt").toFile().exists())
        assertEquals(listOf("install"), tempDir.toFile().list()?.toList())
    }

    @Test
    fun `extractZipSafely enforces max entry count limit`() {
        val root = tempDir.resolve("install")
        val archive =
            zipBytes(
                (1..5).map { idx -> "file-$idx.txt" to "x".toByteArray() },
            )

        assertFailsWith<SecurityException> {
            AsaApiInstallManager.extractZipSafely(
                ByteArrayInputStream(archive),
                root,
                maxEntries = 3,
            )
        }
    }

    @Test
    fun `extractZipSafely enforces max total decompressed bytes limit`() {
        val root = tempDir.resolve("install")
        val archive =
            zipBytes(
                listOf(
                    "a.bin" to ByteArray(64) { 1 },
                    "b.bin" to ByteArray(64) { 2 },
                ),
            )

        assertFailsWith<SecurityException> {
            AsaApiInstallManager.extractZipSafely(
                ByteArrayInputStream(archive),
                root,
                maxTotalBytes = 100L,
            )
        }
    }
}
