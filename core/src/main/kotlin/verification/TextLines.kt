package eu.wynq.arkascendedservermanager.core.verification

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

internal fun normalizeLf(text: String): String =
    text.replace("\r\n", "\n").replace('\r', '\n')

internal fun StringBuilder.appendLfLine(value: String = ""): StringBuilder =
    append(value).append('\n')

internal fun readUtf8Normalized(path: Path): String =
    normalizeLf(String(Files.readAllBytes(path), StandardCharsets.UTF_8))
