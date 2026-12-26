package eu.wynq.arkascendedservermanager.corenative

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoreNativeIntegrationTest {
    private lateinit var tempDir: Path

    @BeforeTest
    fun setUp() {
        tempDir = Files.createTempDirectory("aasm-core-native-jna-test")
    }

    @AfterTest
    fun tearDown() {
        tempDir.toFile().deleteRecursively()
    }

    private fun utf16z(text: String): ByteArray {
        val out = ArrayList<Byte>()
        for (unit in text.toCharArray()) {
            out.add((unit.code and 0xFF).toByte())
            out.add(((unit.code shr 8) and 0xFF).toByte())
        }
        out.add(0)
        out.add(0)
        return out.toByteArray()
    }

    @Test
    fun `jna binding reads utf16 ark version and frees native string`() {
        val fixture = tempDir.resolve("ArkAscendedServer.exe")
        val bytes = "prefix".toByteArray() + utf16z("ArkVersion") + utf16z("104.2") + byteArrayOf(1, 2, 3)
        Files.write(fixture, bytes)

        assertEquals("104.2", CoreNative.getAsaVersion(fixture))
    }

    @Test
    fun `jna binding returns null when marker is absent or file is missing`() {
        val noMarker = tempDir.resolve("NoMarker.exe")
        Files.write(noMarker, utf16z("NothingHere"))

        assertNull(CoreNative.getAsaVersion(noMarker))
        assertNull(CoreNative.getAsaVersion(tempDir.resolve("DoesNotExist.exe")))
    }
}
