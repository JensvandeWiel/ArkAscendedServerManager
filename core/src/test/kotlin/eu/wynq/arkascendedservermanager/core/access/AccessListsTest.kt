package eu.wynq.arkascendedservermanager.core.access

import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.access.effectiveIds
import eu.wynq.arkascendedservermanager.core.files.AccessFiles
import java.nio.file.Files
import kotlin.io.path.createDirectories
import kotlin.io.path.readLines
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AccessListsTest {
    @Test
    fun `a cluster adds to the global list and leaves entries out`() {
        val entries =
            listOf(
                AccessEntry(AccessKind.ADMIN, "global", "g"),
                AccessEntry(AccessKind.ADMIN, "left", "l"),
                AccessEntry(AccessKind.ADMIN, "left", "l", clusterId = "c", excluded = true),
                AccessEntry(AccessKind.ADMIN, "own", "o", clusterId = "c"),
                AccessEntry(AccessKind.BAN, "banned", "b"),
            )

        assertEquals(setOf("global", "own"), effectiveIds(entries, AccessKind.ADMIN, "c"))
        assertEquals(setOf("global", "left"), effectiveIds(entries, AccessKind.ADMIN, "other"))
        assertEquals(setOf("global", "left"), effectiveIds(entries, AccessKind.ADMIN, null))
    }

    @Test
    fun `writing a list keeps what was added by hand and drops what the manager removed`() {
        val install = Files.createTempDirectory("aasm-access")
        val file = install.resolve("ShooterGame/Saved/AllowedCheaterAccountIDs.txt")
        file.parent.createDirectories()
        file.writeText("byhand\n")

        AccessFiles.write(install, AccessKind.ADMIN, setOf("a", "b"))
        assertEquals(listOf("byhand", "a", "b"), file.readLines())

        AccessFiles.write(install, AccessKind.ADMIN, setOf("b"))
        assertEquals(listOf("byhand", "b"), file.readLines())
        assertEquals(setOf("b"), AccessFiles.managed(install, AccessKind.ADMIN))
        install.toFile().deleteRecursively()
    }

    @Test
    fun `no file is made for an empty list, and bans are not written as a game file`() {
        val install = Files.createTempDirectory("aasm-access")

        AccessFiles.write(install, AccessKind.WHITELIST, emptySet())
        AccessFiles.write(install, AccessKind.BAN, setOf("x"))

        assertFalse(Files.exists(install.resolve("ShooterGame/Binaries/Win64/PlayersExclusiveJoinList.txt")))
        assertFalse(Files.exists(install.resolve("ShooterGame/Saved/aasm-bans.txt")))
        assertEquals(setOf("x"), AccessFiles.managed(install, AccessKind.BAN))
        install.toFile().deleteRecursively()
    }
}
