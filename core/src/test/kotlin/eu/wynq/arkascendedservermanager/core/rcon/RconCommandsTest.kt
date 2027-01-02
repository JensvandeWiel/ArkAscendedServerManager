package eu.wynq.arkascendedservermanager.core.rcon

import eu.wynq.arkascendedservermanager.appapi.rcon.DinoSpec
import eu.wynq.arkascendedservermanager.appapi.rcon.DinoStat
import eu.wynq.arkascendedservermanager.appapi.rcon.OnlinePlayer
import eu.wynq.arkascendedservermanager.appapi.rcon.PlayerCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.RconCommands
import eu.wynq.arkascendedservermanager.appapi.rcon.isPlayerId
import eu.wynq.arkascendedservermanager.appapi.rcon.isSendableName
import eu.wynq.arkascendedservermanager.appapi.rcon.parsePlayers
import eu.wynq.arkascendedservermanager.appapi.rcon.replyLines
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RconCommandsTest {
    @Test
    fun `reads the players, also with a comma in the name`() {
        val reply = listOf("", "0. Helena, 0002a1b2c3d4 ", "1. Bob, the Builder, 0002ffff0000").joinToString("\n")

        assertEquals(
            listOf(OnlinePlayer("Helena", "0002a1b2c3d4"), OnlinePlayer("Bob, the Builder", "0002ffff0000")),
            parsePlayers(reply),
        )
        assertEquals(emptyList(), parsePlayers("No Players Connected \n "))
    }

    @Test
    fun `an answer that says nothing has no lines`() {
        assertEquals(emptyList(), replyLines("Server received, But no response!! \n "))
        assertEquals(listOf("Helena: hi"), replyLines("Helena: hi\n"))
    }

    @Test
    fun `wraps a blueprint path once`() {
        val wrapped = "Blueprint'/Game/A/Item.Item'"

        assertEquals(wrapped, RconCommands.wrapBlueprint("/Game/A/Item.Item"))
        assertEquals(wrapped, RconCommands.wrapBlueprint("""""Blueprint'/Game/A/Item.Item'"""""))
        assertEquals(wrapped, RconCommands.wrapBlueprint("/Game/A/Item.Item_C"))
        assertEquals(
            "GiveItemToPlayer 7 \"$wrapped\" 2 1 0",
            PlayerCommands.giveItem(7, "/Game/A/Item.Item", 2, 1, false),
        )
    }

    @Test
    fun `refuses text that would break a command`() {
        assertFalse(isSendableName("a \"quoted\" name"))
        assertFalse(isSendableName("line\nbreak"))
        assertFalse(isPlayerId("0002 ServerChat hi"))
        assertTrue(isPlayerId("0002a1b2c3d4"))
    }

    @Test
    fun `leaves stats and colors to the game unless they are switched on`() {
        val spec =
            DinoSpec(
                blueprint = "/Game/Dinos/Raptor.Raptor",
                wildLevel = 120,
                wild = mapOf(DinoStat.HEALTH to 10),
                colors = List(6) { 5 },
            )

        assertEquals(120, spec.level)
        assertFalse(spec.copy(colors = emptyList()).isCustom)
        assertTrue(""" 120 0 "" "" """ in spec.spawnExactCommand())
        assertTrue(""" 0.0 "" 0 0 500""" in spec.spawnExactCommand())
    }

    @Test
    fun `builds the exact dino command with the level the game expects`() {
        val spec =
            DinoSpec(
                blueprint = "/Game/Dinos/Raptor.Raptor",
                setsWildStats = true,
                wild = mapOf(DinoStat.HEALTH to 10, DinoStat.MELEE to 5),
                setsTamedStats = true,
                tamed = mapOf(DinoStat.SPEED to 3),
                name = "Blue",
                neutered = true,
                imprintPercent = 50,
            )

        assertEquals(19, spec.level)
        val expected =
            listOf(
                """cheat SpawnExactDino "Blueprint'/Game/Dinos/Raptor.Raptor'" "" 0 16 3""",
                """"10,0,0,0,0,5,0,0" "0,0,0,0,0,0,3,0" "Blue" 0 1 "" "" "" 0 0.5 "" 0 0 500 0 0""",
            ).joinToString(" ")
        assertEquals(expected, spec.spawnExactCommand())
        assertEquals("cheat GMSummon \"Raptor_Character_BP_C\" 12", spec.quickSummonCommand("Raptor_Character_BP_C"))
    }
}
