package eu.wynq.arkascendedservermanager.core.support

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FileWatcherTest {
    private lateinit var tempDir: Path

    @BeforeTest
    fun setUp() {
        tempDir = Files.createTempDirectory("aasm-watch-test")
    }

    @AfterTest
    fun tearDown() {
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `watchFileContent bounds initial tail and buffers incomplete lines`() =
        runBlocking {
            val file = tempDir.resolve("server.log")
            val initial = (1..20).joinToString("\n", postfix = "\n") { "line-$it" } + "partial"
            file.writeText(initial)

            val received = mutableListOf<String>()
            val job =
                launch {
                    watchFileContent(
                        file = file.toFile(),
                        pollIntervalMs = 20L,
                        maxInitialLines = 3,
                        maxInitialBytes = 4096L,
                    ).collect { received.add(it) }
                }

            withTimeout(2_000L) {
                while (received.size < 3) delay(10L)
            }
            assertEquals(listOf("line-18", "line-19", "line-20"), received)

            Files.writeString(file, "-completed\nnext-line\n", StandardOpenOption.APPEND)
            withTimeout(2_000L) {
                while (received.size < 5) delay(10L)
            }
            assertEquals(
                listOf("line-18", "line-19", "line-20", "partial-completed", "next-line"),
                received,
            )

            job.cancelAndJoin()
        }

    @Test
    fun `watchFileContent resets cleanly on file truncation`() =
        runBlocking {
            val file = tempDir.resolve("rotated.log")
            file.writeText("old-1\nold-2\n")

            val received = mutableListOf<String>()
            val job =
                launch {
                    watchFileContent(
                        file = file.toFile(),
                        pollIntervalMs = 20L,
                        maxInitialLines = 10,
                    ).collect { received.add(it) }
                }

            withTimeout(2_000L) {
                while (received.size < 2) delay(10L)
            }

            file.writeText("new\n")
            withTimeout(2_000L) {
                while (received.size < 3) delay(10L)
            }
            assertEquals(listOf("old-1", "old-2", "new"), received)

            job.cancelAndJoin()
        }
}
