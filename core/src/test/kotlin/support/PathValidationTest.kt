package eu.wynq.arkascendedservermanager.core.support

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PathValidationTest {
    @Test
    fun `blank paths are rejected with a reason`() {
        val blank = validatePath("   ")
        assertFalse(blank.isValid)
        assertEquals("Data path cannot be blank", blank.reason)
        assertFalse(isValidPath(""))
    }

    @Test
    fun `relative paths are rejected`() {
        val relative = validatePath("relative\\ark")
        assertFalse(relative.isValid)
        assertEquals("Data path must be absolute", relative.reason)
        assertFalse(isValidPath("ark-server"))
    }

    @Test
    fun `absolute paths are accepted`() {
        val absolute =
            java.nio.file.Path
                .of("")
                .toAbsolutePath()
                .toString()
        assertTrue(validatePath(absolute).isValid)
        assertTrue(isValidPath(absolute))
    }

    @Test
    fun `path length limit is enforced and configurable`() {
        val tooLong = "C:\\" + "a".repeat(MAX_DEFAULT_PATH_LENGTH)
        val rejected = validatePath(tooLong)
        assertFalse(rejected.isValid)
        assertTrue(rejected.reason.orEmpty().contains("cannot exceed $MAX_DEFAULT_PATH_LENGTH"))

        val shortPath = "C:\\ark"
        assertEquals(6, shortPath.length)
        assertTrue(validatePath(shortPath, maxLength = 6).isValid)
        assertFalse(validatePath(shortPath, maxLength = 5).isValid)
    }

    @Test
    fun `invalid file system characters are rejected`() {
        val result = validatePath("C:\\invalid\u0000path")
        assertFalse(result.isValid)
        assertNotNull(result.reason)
        assertTrue(result.reason.contains("valid file system path"))
    }
}
