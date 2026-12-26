package eu.wynq.arkascendedservermanager.core.support

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile

const val DEFAULT_WATCH_MAX_INITIAL_LINES: Int = 500
const val DEFAULT_WATCH_MAX_INITIAL_BYTES: Long = 256L * 1024L

/**
 * Watches [file] and emits completed UTF-8 lines as they are appended.
 *
 * On initial attach, emits at most [maxInitialLines] lines from the last
 * [maxInitialBytes] bytes so large historical logs do not exhaust memory.
 * Incomplete trailing lines are buffered until a newline is written.
 */
fun watchFileContent(
    file: File,
    pollIntervalMs: Long = 500L,
    maxInitialLines: Int = DEFAULT_WATCH_MAX_INITIAL_LINES,
    maxInitialBytes: Long = DEFAULT_WATCH_MAX_INITIAL_BYTES,
): Flow<String> =
    flow {
        require(pollIntervalMs > 0L) { "pollIntervalMs must be positive" }
        require(maxInitialLines >= 0) { "maxInitialLines must be non-negative" }
        require(maxInitialBytes >= 0L) { "maxInitialBytes must be non-negative" }

        var lastPosition = 0L
        val pending = ByteArrayOutputStream()
        var activeFile: RandomAccessFile? = null

        fun closeActiveFile() {
            activeFile?.let {
                try {
                    it.close()
                } catch (_: Exception) {
                    // Best-effort close on file rotation or cancellation.
                }
            }
            activeFile = null
        }

        suspend fun emitCompleteLines(
            bytes: ByteArray,
            length: Int,
        ) {
            for (index in 0 until length) {
                val value = bytes[index].toInt()
                if (value == '\n'.code) {
                    val raw = pending.toByteArray()
                    pending.reset()
                    val trimmedLength =
                        if (raw.isNotEmpty() && raw.last() == '\r'.code.toByte()) {
                            raw.size - 1
                        } else {
                            raw.size
                        }
                    emit(String(raw, 0, trimmedLength, Charsets.UTF_8))
                } else {
                    pending.write(value)
                }
            }
        }

        try {
            if (file.exists() && maxInitialBytes > 0L && maxInitialLines > 0) {
                val snapshot = readTailSnapshot(file, maxInitialBytes, maxInitialLines)
                snapshot.lines.forEach { emit(it) }
                lastPosition = snapshot.endPosition
            } else if (file.exists()) {
                lastPosition = file.length()
            }

            val buffer = ByteArray(8192)
            while (currentCoroutineContext().isActive) {
                if (!file.exists()) {
                    closeActiveFile()
                    lastPosition = 0L
                    pending.reset()
                } else {
                    val currentLength = file.length()
                    if (currentLength < lastPosition) {
                        closeActiveFile()
                        lastPosition = 0L
                        pending.reset()
                    }
                    if (currentLength > lastPosition) {
                        val raf = activeFile ?: RandomAccessFile(file, "r").also { activeFile = it }
                        raf.seek(lastPosition)
                        while (currentCoroutineContext().isActive) {
                            val read = raf.read(buffer)
                            if (read <= 0) break
                            lastPosition += read.toLong()
                            emitCompleteLines(buffer, read)
                        }
                    }
                }

                delay(pollIntervalMs)
            }
        } finally {
            closeActiveFile()
        }
    }.flowOn(Dispatchers.IO)

private data class TailSnapshot(
    val lines: List<String>,
    val endPosition: Long,
)

private fun readTailSnapshot(
    file: File,
    maxInitialBytes: Long,
    maxInitialLines: Int,
): TailSnapshot {
    RandomAccessFile(file, "r").use { raf ->
        val fileLength = raf.length()
        val startOffset = (fileLength - maxInitialBytes).coerceAtLeast(0L)
        raf.seek(startOffset)
        val byteCount = (fileLength - startOffset).toInt()
        val bytes = ByteArray(byteCount)
        raf.readFully(bytes)

        val lastNewlineIndex = bytes.lastIndexOf('\n'.code.toByte())
        if (lastNewlineIndex < 0) {
            // No complete line inside the tail window yet; wait for newline from start of tail.
            return TailSnapshot(emptyList(), startOffset)
        }

        val completeText = String(bytes, 0, lastNewlineIndex, Charsets.UTF_8)
        val rawLines = completeText.split('\n').map { it.removeSuffix("\r") }
        val lines =
            if (startOffset > 0L && rawLines.size > 1) {
                rawLines.drop(1)
            } else {
                rawLines
            }
        val capped = if (lines.size > maxInitialLines) lines.takeLast(maxInitialLines) else lines
        val endPosition = startOffset + lastNewlineIndex.toLong() + 1L
        return TailSnapshot(capped, endPosition)
    }
}
