package eu.wynq.arkascendedservermanager.verification

import eu.wynq.arkascendedservermanager.appapi.server.ArgKind
import eu.wynq.arkascendedservermanager.appapi.server.ArgOption
import eu.wynq.arkascendedservermanager.appapi.server.ParsedStartupScript
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.server.parseProcessCommandLine
import java.util.Locale
import kotlin.math.abs

/**
 * Verifies launch-line options generically from their [ArgOption] metadata against the
 * actual running process command line reported by the probe.
 *
 * Secret-bearing options are checked for presence only so reports never echo passwords.
 */
object LaunchArgumentVerifier {
    fun verify(
        settings: Settings,
        commandLine: String,
        activeMods: List<Int>? = null,
    ): List<ProbeSnapshotVerifier.Check> {
        val parsed = parseProcessCommandLine(commandLine)
        val checks = mutableListOf<ProbeSnapshotVerifier.Check>()
        verifyInstance(settings.administration, parsed, checks)
        verifyInstance(settings.options, parsed, checks)

        if (activeMods != null) {
            val expected = activeMods.joinToString(",")
            val actual = parsed.dashValues["mods"].orEmpty()
            checks +=
                makeCheck(
                    option = "ActiveMods",
                    path = "command_line.-mods",
                    expectedPresent = true,
                    expectedRaw = expected,
                    actualRaw = parsed.dashValues["mods"] ?: "",
                    sensitive = false,
                )
        }
        return checks
    }

    private fun verifyInstance(
        instance: Any,
        parsed: ParsedStartupScript,
        checks: MutableList<ProbeSnapshotVerifier.Check>,
    ) {
        val fields =
            instance.javaClass.declaredFields
                .filter { it.isAnnotationPresent(ArgOption::class.java) }
                .sortedBy { it.getAnnotation(ArgOption::class.java)?.order ?: Int.MAX_VALUE }
        for (field in fields) {
            val option = field.getAnnotation(ArgOption::class.java) ?: continue
            field.isAccessible = true
            val value = field.get(instance)
            val sensitive = isSensitiveName(option.name)
            when (option.kind) {
                ArgKind.RAW -> {
                    val expected = (value as? String)?.takeIf { it.isNotBlank() }
                    checks +=
                        makeCheck(
                            option = option.name,
                            path = "command_line.map",
                            expectedPresent = expected != null,
                            expectedRaw = expected,
                            actualRaw = parsed.map,
                            sensitive = sensitive,
                        )
                }

                ArgKind.QUERY -> {
                    val expected =
                        when (value) {
                            is String -> value.takeIf { it.isNotBlank() }
                            null -> null
                            else -> value.toString()
                        }
                    checks +=
                        makeCheck(
                            option = option.name,
                            path = "command_line.?${option.name}",
                            expectedPresent = expected != null,
                            expectedRaw = expected,
                            actualRaw = parsed.queryValues[option.name],
                            sensitive = sensitive,
                        )
                }

                ArgKind.BOOLEAN_QUERY -> {
                    val expected = (value as? Boolean)?.let { if (it) "True" else "False" }
                    checks +=
                        makeCheck(
                            option = option.name,
                            path = "command_line.?${option.name}",
                            expectedPresent = expected != null,
                            expectedRaw = expected,
                            actualRaw = parsed.queryValues[option.name],
                            sensitive = sensitive,
                        )
                }

                ArgKind.FLAG_VALUE -> {
                    val expected =
                        when (value) {
                            is String -> value.takeIf { it.isNotBlank() }
                            null -> null
                            else -> value.toString()
                        }
                    checks +=
                        makeCheck(
                            option = option.name,
                            path = "command_line.-${option.name}",
                            expectedPresent = expected != null,
                            expectedRaw = expected,
                            actualRaw = parsed.dashValues[option.name],
                            sensitive = sensitive,
                        )
                }

                ArgKind.FLAG -> {
                    val expectedPresent = option.force || value == true
                    val actualPresent = parsed.flags.contains(option.name)
                    checks +=
                        makeCheck(
                            option = option.name,
                            path = "command_line.-${option.name}",
                            expectedPresent = expectedPresent,
                            expectedRaw = if (expectedPresent) "-${option.name}" else null,
                            actualRaw = if (actualPresent) "-${option.name}" else null,
                            sensitive = sensitive,
                        )
                }

                ArgKind.LIST -> {
                    val sanitized =
                        (value as? List<*>)
                            .orEmpty()
                            .filterIsInstance<String>()
                            .mapNotNull { it.trim().takeIf { item -> item.isNotEmpty() && item.all(Char::isDigit) } }
                    val expected = sanitized.takeIf { it.isNotEmpty() }?.joinToString(",")
                    checks +=
                        makeCheck(
                            option = option.name,
                            path = "command_line.-${option.name}",
                            expectedPresent = expected != null,
                            expectedRaw = expected,
                            actualRaw = parsed.dashValues[option.name],
                            sensitive = sensitive,
                        )
                }
            }
        }
    }

    private fun makeCheck(
        option: String,
        path: String,
        expectedPresent: Boolean,
        expectedRaw: String?,
        actualRaw: String?,
        sensitive: Boolean,
    ): ProbeSnapshotVerifier.Check {
        val actualPresent = actualRaw != null
        val passed =
            when {
                expectedPresent != actualPresent -> false
                !expectedPresent -> true
                sensitive && actualRaw == "***" -> true
                sensitive -> true
                expectedRaw != null && actualRaw != null -> valuesMatch(expectedRaw, actualRaw)
                else -> expectedRaw == actualRaw
            }
        val expectedDisplay: Any? =
            when {
                sensitive && expectedPresent -> "***"
                expectedPresent -> expectedRaw
                else -> "<absent>"
            }
        val actualDisplay: Any? =
            when {
                sensitive && actualPresent -> "***"
                actualPresent -> actualRaw
                else -> "<absent>"
            }
        return ProbeSnapshotVerifier.Check(
            option = option,
            snapshotPath = path,
            expected = expectedDisplay,
            actual = actualDisplay,
            passed = passed,
            message = if (passed) null else "expected $expectedDisplay but command line has $actualDisplay",
        )
    }

    private fun valuesMatch(
        expected: String,
        actual: String,
    ): Boolean {
        if (expected == actual) return true
        val expectedNumber = expected.toDoubleOrNull()
        val actualNumber = actual.toDoubleOrNull()
        return expectedNumber != null && actualNumber != null && abs(expectedNumber - actualNumber) < 1e-4
    }

    private fun isSensitiveName(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        return listOf("password", "secret", "token", "accesskey", "privatekey", "apikey", "webhook")
            .any { lower.contains(it) }
    }
}
