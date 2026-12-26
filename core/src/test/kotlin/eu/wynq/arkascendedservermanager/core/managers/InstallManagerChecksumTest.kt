package eu.wynq.arkascendedservermanager.core.managers

import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class InstallManagerChecksumTest {
    private lateinit var tempDir: Path

    @BeforeTest
    fun setUp() {
        tempDir = Files.createTempDirectory("aasm-checksum-test")
    }

    @AfterTest
    fun tearDown() {
        tempDir.toFile().deleteRecursively()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun `installBinaryWithChecksum writes target file when checksum matches`() {
        val payload = "overseer-binary-payload".toByteArray()
        val expected = "  ${sha256(payload).uppercase()} \n"
        val target = tempDir.resolve("bin/Overseer.exe")

        InstallManager.installBinaryWithChecksum(ByteArrayInputStream(payload), expected, target)

        assertContentEquals(payload, target.readBytes())
        assertFalse(tempDir.resolve("bin/Overseer.exe.tmp").toFile().exists())
    }

    @Test
    fun `installBinaryWithChecksum rejects mismatch and preserves existing target`() {
        val original = "existing-good-binary".toByteArray()
        val target = tempDir.resolve("bin/Overseer.exe")
        target.parent.toFile().mkdirs()
        target.writeBytes(original)

        val tampered = "tampered-payload".toByteArray()
        val wrongChecksum = "0".repeat(64)

        assertFailsWith<IllegalStateException> {
            InstallManager.installBinaryWithChecksum(ByteArrayInputStream(tampered), wrongChecksum, target)
        }

        assertContentEquals(original, target.readBytes())
        assertFalse(tempDir.resolve("bin/Overseer.exe.tmp").toFile().exists())
    }

    @Test
    fun `getLatestBuild delegates to SteamCmdLatestBuildService TTL cache`() =
        kotlinx.coroutines.runBlocking {
            val now = 1_000_000L
            var calls = 0
            val service =
                SteamCmdLatestBuildService(
                    settingsSteamCmdPathProvider = { "C:\\steamcmd" },
                    fetcher = {
                        calls++
                        Result.success("build-$calls")
                    },
                    nowMillis = { now },
                )

            val first = service.getLatestBuild(steamCmdPath = "C:\\steamcmd")
            val cached = service.getLatestBuild(steamCmdPath = "C:\\steamcmd")
            val forced = service.getLatestBuild(steamCmdPath = "C:\\steamcmd", forceRefresh = true)

            assertEquals("build-1", first.getOrThrow())
            assertEquals("build-1", cached.getOrThrow())
            assertEquals("build-2", forced.getOrThrow())
            assertEquals(2, calls)
        }
}
