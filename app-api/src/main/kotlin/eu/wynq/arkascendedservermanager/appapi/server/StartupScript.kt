package eu.wynq.arkascendedservermanager.appapi.server

internal fun String.isNumeric() = all { it.isDigit() }

internal fun String.toBooleanOrNull(): Boolean? =
    when (trim().lowercase()) {
        "true", "1", "yes" -> true
        "false", "0", "no" -> false
        else -> null
    }

internal object MissingParsedValue

data class ParsedStartupScript(
    val map: String?,
    val queryValues: Map<String, String>,
    val dashValues: Map<String, String>,
    val flags: Set<String>,
)

internal fun parseStartupScript(startupScript: String): ParsedStartupScript {
    // Tokenize respecting quoted strings
    val tokens = tokenizeStartupString(startupScript)

    val argumentTokens =
        buildList {
            if (tokens.firstOrNull() == "start") {
                // tokens layout possibilities:
                // old format: [start, path, map?...] -> start args at index 2
                // new format: [start, profileName, path, map?...] -> start args at index 3
                val startIndex =
                    when {
                        tokens.size >= 3 && !looksLikePath(tokens[1]) && looksLikePath(tokens[2]) -> 3
                        tokens.size >= 2 && looksLikePath(tokens[1]) -> 2
                        else -> 2
                    }
                for (index in startIndex until tokens.size) add(tokens[index])
            } else {
                addAll(tokens)
            }
        }

    return parseArgumentTokens(argumentTokens)
}

fun parseArgumentTokens(argumentTokens: List<String>): ParsedStartupScript {
    var parsedMap: String? = null
    val queryValues = linkedMapOf<String, String>()
    val dashValues = linkedMapOf<String, String>()
    val flags = linkedSetOf<String>()

    argumentTokens.forEachIndexed { index, token ->
        val segments = token.split('?').filter { it.isNotBlank() }
        if (segments.isEmpty()) {
            return@forEachIndexed
        }

        if (index == 0 && parsedMap == null) {
            val firstSegment = segments.firstOrNull()
            parsedMap = firstSegment?.takeIf { !it.contains('=') && !it.startsWith('-') }
            for (segmentIndex in 1 until segments.size) {
                parseSegment(segments[segmentIndex], queryValues, dashValues, flags)
            }
        } else {
            segments.forEach { segment ->
                parseSegment(segment, queryValues, dashValues, flags)
            }
        }
    }

    return ParsedStartupScript(
        map = parsedMap,
        queryValues = queryValues,
        dashValues = dashValues,
        flags = flags,
    )
}

/** Parses the actual process command line (executable path followed by server launch arguments). */
fun parseProcessCommandLine(commandLine: String): ParsedStartupScript {
    val tokens = tokenizeStartupString(commandLine)
    return parseArgumentTokens(tokens.drop(1))
}

/** Splits at spaces outside quotes and drops the quotes, also those around only a value. */
fun tokenizeStartupString(input: String): List<String> {
    val result = mutableListOf<String>()
    val token = StringBuilder()
    var quoted = false
    var started = false
    input.forEach { char ->
        when {
            char == '"' -> {
                quoted = !quoted
                started = true
            }
            char.isWhitespace() && !quoted -> {
                if (started) result.add(token.toString())
                token.clear()
                started = false
            }
            else -> {
                token.append(char)
                started = true
            }
        }
    }
    if (started) result.add(token.toString())
    return result
}

private fun looksLikePath(token: String): Boolean =
    token.contains('\\') ||
        token.contains('/') ||
        token.contains(':') ||
        token.endsWith(".exe", ignoreCase = true)

private fun parseSegment(
    segment: String,
    queryValues: MutableMap<String, String>,
    dashValues: MutableMap<String, String>,
    flags: MutableSet<String>,
) {
    val trimmed = segment.trim()
    if (trimmed.isEmpty()) return

    when {
        trimmed.startsWith("-") -> {
            val value = trimmed.removePrefix("-")
            val pieces = value.split('=', limit = 2)
            if (pieces.size == 2) {
                dashValues[pieces[0]] = pieces[1]
            } else {
                flags += value
            }
        }

        else -> {
            val pieces = trimmed.split('=', limit = 2)
            if (pieces.size == 2) {
                queryValues[pieces[0]] = pieces[1]
            }
        }
    }
}
