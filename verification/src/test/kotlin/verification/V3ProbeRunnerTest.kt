package eu.wynq.arkascendedservermanager.verification

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class V3ProbeRunnerTest {
    private fun case(
        id: String = "test",
        expect: V3Expectation = V3Expectation("ratio", factor = 2.0),
    ) = V3ProbeCase(
        id = id,
        family = "Test Family",
        options = listOf("TestOption"),
        hookId = "test_hook",
        objectSpec = "game_mode",
        mutations = listOf(V3Mutation("game_mode", "TestField", "2.0")),
        expect = expect,
    )

    @Test
    fun `evaluates ratio changed equals and failure verdicts`() {
        val ratioCase = case()
        val pass = V3ProbeEvaluator.evaluate(ratioCase, 10.0, 20.0, restored = true)
        assertEquals("pass", pass.verdict)
        assertEquals(2.0, pass.ratio)

        val fail = V3ProbeEvaluator.evaluate(ratioCase, 10.0, 10.0, restored = true)
        assertEquals("fail", fail.verdict)

        val changed =
            V3ProbeEvaluator.evaluate(
                case(expect = V3Expectation("changed", tolerance = 0.01)),
                1.0,
                1.5,
                restored = true,
            )
        assertEquals("pass", changed.verdict)

        val equals =
            V3ProbeEvaluator.evaluate(
                case(expect = V3Expectation("equals", expectedValue = 4.0, tolerance = 0.01)),
                1.0,
                4.0,
                restored = true,
            )
        assertEquals("pass", equals.verdict)

        val error = V3ProbeEvaluator.evaluate(ratioCase, null, null, restored = false, error = "boom")
        assertEquals("inconclusive", error.verdict)
        assertFalse(error.restored)
    }

    @Test
    fun `parses committed manifest and renders deterministic sanitized report`() {
        val repoRoot =
            run {
                var current = Path.of("").toAbsolutePath()
                while (!Files.exists(current.resolve("ArkServerOptions.csv"))) {
                    current = current.parent ?: error("ArkServerOptions.csv not found")
                }
                current
            }
        val cases = V3ProbeManifest.parse(repoRoot.resolve("tools/verification/v3/probes.json"))
        assertEquals(22, cases.size)
        assertTrue(cases.any { it.id == "day-cycle-speed-scale" })
        assertTrue(cases.any { it.id == "dino-damage-multiplier" && it.secondObjectSpec != null })
        assertTrue(cases.any { it.id == "baby-cuddle-interval-multiplier" })
        assertTrue(cases.any { it.id == "mating-interval-multiplier" && it.observeField == "NextAllowedMatingTime" })
        assertTrue(cases.any { it.id == "night-time-speed-scale" && it.fixtureMutations.isNotEmpty() })

        val results =
            listOf(
                V3ProbeEvaluator.evaluate(cases[0], 0.77, 1.54, restored = true),
                V3ProbeEvaluator.evaluate(cases[1], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[2], 28800.0, 57600.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[3], 14400.0, 7200.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[4], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[5], 0.77, 1.54, restored = true),
                V3ProbeEvaluator.evaluate(cases[6], 0.3333333432674408, 0.1666666716337204, restored = true),
                V3ProbeEvaluator.evaluate(cases[7], 345600.0, 691200.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[8], 100.0, 200.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[9], 118366.578125, 762601.875, restored = true),
                V3ProbeEvaluator.evaluate(cases[10], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[11], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[12], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[13], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[14], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[15], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[16], 1.0, 2.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[17], 48.0, 99.0, restored = true),
                V3ProbeEvaluator.evaluate(cases[18], 407.68115234375, 815.1613159179688, restored = true),
                V3ProbeEvaluator.evaluate(cases[19], 407.68115234375, 815.3623046875, restored = true),
                V3ProbeEvaluator.evaluate(cases[20], 407.68115234375, 815.3623046875, restored = true),
                V3ProbeEvaluator.evaluate(cases[21], 407.68115234375, 815.3623046875, restored = true),
            )
        val rendered = V3ProbeReport.render(results)
        val parsed = Json.parseToJsonElement(rendered).jsonObject
        assertEquals(
            22,
            parsed["summary"]
                ?.jsonObject
                ?.get("pass")
                ?.jsonPrimitive
                ?.content
                ?.toInt(),
        )
        assertTrue(rendered.contains("day-cycle-speed-scale"))
        assertTrue(rendered.contains("dino-damage-multiplier"))
        assertTrue(rendered.contains("day-time-speed-scale"))
        assertTrue(rendered.contains("baby-imprint-amount-multiplier"))
        assertTrue(rendered.contains("pve-structure-decay-period-multiplier"))
        assertTrue(rendered.contains("item-stack-size-multiplier"))
        assertTrue(rendered.contains("mating-interval-multiplier"))
        assertTrue(rendered.contains("observe_field"))
        assertTrue(rendered.contains("night-time-speed-scale"))
        assertTrue(rendered.contains("fixture_mutations"))
        assertTrue(cases.any { it.id == "harvest-resource-item-amount-class-multipliers" })
        assertTrue(cases.any { it.id == "dino-class-resistance-multipliers" })
        assertTrue(cases.any { it.id == "dino-spawn-weight-multipliers" })
        assertTrue(cases.any { it.id == "override-engram-entries" })
        assertTrue(
            cases.any { it.id == "tamed-dino-character-food-drain-multiplier" && it.fixtureMutations.isNotEmpty() },
        )
        assertTrue(cases.any { it.id == "override-engram-entries" })
        assertFalse(rendered.contains("a90abf15b72abb51"))
        assertEquals(rendered, V3ProbeReport.render(results))
    }
}
