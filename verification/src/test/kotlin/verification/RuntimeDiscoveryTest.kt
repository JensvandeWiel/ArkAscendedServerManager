package eu.wynq.arkascendedservermanager.verification

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RuntimeDiscoveryTest {
    private fun property(
        name: String,
        type: String = "FloatProperty",
        value: Any? = null,
    ): JsonObject =
        buildJsonObject {
            put("name", name)
            put("type", type)
            put("offset", 0)
            put("array_dim", 1)
            if (value != null) put("value", JsonPrimitive(value.toString()))
        }

    @Test
    fun `parse reflection dump event and discover new and missing options`() {
        val event =
            buildJsonObject {
                put("event", "reflection_dump")
                put(
                    "objects",
                    buildJsonObject {
                        put(
                            "game_mode",
                            buildJsonObject {
                                put("available", true)
                                put("class", "TestGameMode_C")
                                put(
                                    "properties",
                                    buildJsonArray {
                                        add(property("BabyMatureSpeedMultiplier", value = "1.0"))
                                        add(property("bUseDinoLevelUpAnimations", "BoolProperty", "true"))
                                        add(property("BrandNewMultiplier", value = "2.5"))
                                        add(property("ActorList", "ObjectProperty"))
                                    },
                                )
                            },
                        )
                    },
                )
            }
        val reflected = ReflectionDumpParser.parse(event)
        assertEquals("TestGameMode_C", reflected["game_mode"]?.className)
        assertEquals(4, reflected["game_mode"]?.properties?.size)

        val modelled =
            listOf(
                VerificationMatrix.Row(
                    location = "Configuration Files > Game.ini",
                    name = "BabyMatureSpeedMultiplier",
                    modelFile = "Game.kt",
                    modelField = "babyMatureSpeedMultiplier",
                    modelType = "Float",
                    inAsa = "Yes",
                    unsure = false,
                    implemented = "Yes",
                    category = "server-effective",
                    targetLevels = "V1,V2,V3",
                    probeKind = "runtime-config",
                    status = "planned",
                    notes = "",
                ),
                VerificationMatrix.Row(
                    location = "Configuration Files > Game.ini",
                    name = "RemovedOption",
                    modelFile = "Game.kt",
                    modelField = "removedOption",
                    modelType = "Float",
                    inAsa = "Yes",
                    unsure = false,
                    implemented = "Yes",
                    category = "server-effective",
                    targetLevels = "V1,V2,V3",
                    probeKind = "runtime-config",
                    status = "planned",
                    notes = "",
                ),
            )
        val wiki =
            listOf(
                WikiOptionRow(
                    location = "Configuration Files > Game.ini",
                    name = "bUseDinoLevelUpAnimations",
                    inAsa = "Yes",
                    inAse = "Yes",
                    default = "True",
                    type = "boolean",
                    info = "Play level up animations",
                    implemented = "Yes",
                ),
                WikiOptionRow(
                    location = "Configuration Files > Game.ini",
                    name = "UnmodeledWikiOption",
                    inAsa = "Yes",
                    inAse = "Yes",
                    default = "1.0",
                    type = "float",
                    info = "Unmodeled thing",
                    implemented = "",
                ),
            )

        val report = RuntimeDiscovery.analyze(reflected, modelled, wiki)
        assertEquals(2, report.matches.size)
        assertEquals(listOf("BrandNewMultiplier"), report.newCandidates.map { it.property.name })
        assertEquals(listOf("RemovedOption"), report.missingModelled.map { it.option })
        assertEquals(
            listOf("bUseDinoLevelUpAnimations", "UnmodeledWikiOption"),
            report.wikiOptionsNotModelled.map { it.name },
        )
        assertTrue(RuntimeDiscovery.renderDiscoveryCsv(report).contains("new_candidate"))
        assertTrue(RuntimeDiscovery.renderDiscoveryMarkdown(report).contains("RemovedOption"))
        assertTrue(RuntimeDiscovery.renderUseCasesCsv(modelled, wiki, report).contains("Play level up animations"))
        assertEquals("baby mature speed multiplier", RuntimeDiscovery.usecaseHint("BabyMatureSpeedMultiplier"))
        assertEquals("ai force overlap check", RuntimeDiscovery.usecaseHint("AIForceOverlapCheck"))
        assertEquals("xp multiplier", RuntimeDiscovery.usecaseHint("XPMultiplier"))
    }

    @Test
    fun `prefers a modelled option over a wiki alias with a b prefix`() {
        val event =
            buildJsonObject {
                put("event", "reflection_dump")
                put(
                    "objects",
                    buildJsonObject {
                        put(
                            "game_mode",
                            buildJsonObject {
                                put("available", true)
                                put("class", "TestGameMode_C")
                                put(
                                    "properties",
                                    buildJsonArray {
                                        add(property("bAllowFlyerCarryPvE", "BoolProperty", "false"))
                                    },
                                )
                            },
                        )
                    },
                )
            }
        val report =
            RuntimeDiscovery.analyze(
                ReflectionDumpParser.parse(event),
                listOf(
                    VerificationMatrix.Row(
                        location = "Configuration Files > GameUserSettings.ini > [ServerSettings]",
                        name = "AllowFlyerCarryPvE",
                        modelFile = "GameUserSettings.kt",
                        modelField = "allowFlyerCarryPvE",
                        modelType = "Boolean",
                        inAsa = "Yes",
                        unsure = false,
                        implemented = "Yes",
                        category = "server-effective",
                        targetLevels = "V1",
                        probeKind = "runtime-config",
                        status = "planned",
                        notes = "",
                    ),
                ),
                listOf(
                    WikiOptionRow(
                        location = "Configuration Files > GameUserSettings.ini > [ServerSettings]",
                        name = "bAllowFlyerCarryPVE",
                        inAsa = "Yes",
                        inAse = "Yes",
                        default = "False",
                        type = "boolean",
                        info = "Allows flyers to carry creatures in PvE",
                        implemented = "",
                    ),
                ),
            )
        assertEquals(1, report.matches.size)
        assertEquals("AllowFlyerCarryPvE", report.matches.single().matchedOption)
        assertEquals("model", report.matches.single().matchedSource)
        assertTrue(report.missingModelled.isEmpty())
    }

    @Test
    fun `normalizes b prefix and underscores without losing option names`() {
        assertEquals("usedinolevelupanimations", RuntimeDiscovery.normalizePropertyName("bUseDinoLevelUpAnimations"))
        assertEquals("busedinolevelupanimations", RuntimeDiscovery.normalizeOptionName("bUseDinoLevelUpAnimations"))
        assertEquals("babymaturespeedmultiplier", RuntimeDiscovery.normalizeOptionName("BabyMatureSpeedMultiplier"))
        assertTrue(
            RuntimeDiscovery
                .propertyKeys("bUseDinoLevelUpAnimations")
                .contains(RuntimeDiscovery.normalizeOptionName("UseDinoLevelUpAnimations")),
        )
        assertEquals(
            "perlevelstatsmultiplierdinowild",
            RuntimeDiscovery.normalizeOptionName("PerLevelStatsMultiplier_DinoWild"),
        )
    }
}
