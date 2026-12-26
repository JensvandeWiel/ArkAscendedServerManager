package eu.wynq.arkascendedservermanager.core.catalog

import eu.wynq.arkascendedservermanager.appapi.catalog.CatalogEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogTest {
    @Test
    fun `creature catalog contains verified ASA class names`() {
        val rex = ArkCatalogs.creatures.firstOrNull { it.className == "Rex_Character_BP_C" }

        assertTrue(rex != null, "Rex_Character_BP_C should be in the creature catalog")
        assertTrue(rex.isAsaVerified, "Rex should be marked as ASA-verified")
        assertTrue(rex.nameTag == "Rex")
    }

    @Test
    fun `engram catalog contains the stone hatchet`() {
        val hatchet =
            ArkCatalogs.engrams.firstOrNull {
                it.className == "EngramEntry_StoneHatchet_C"
            }

        assertTrue(hatchet != null, "EngramEntry_StoneHatchet_C should be in the engram catalog")
        assertTrue(hatchet.isAsaVerified)
    }

    @Test
    fun `resource catalog contains thatch`() {
        val thatch =
            ArkCatalogs.resources.firstOrNull {
                it.className == "PrimalItemResource_Thatch_C"
            }

        assertTrue(thatch != null, "PrimalItemResource_Thatch_C should be in the resource catalog")
    }

    @Test
    fun `catalog exposes its generation date`() {
        assertTrue(ArkCatalogs.generatedAt.isNotBlank(), "the shipped catalog should have a generation date")
    }

    @Test
    fun `search matches names class names tags and aliases`() {
        val results = ArkCatalogs.search(ArkCatalogs.creatures, "mega rex")

        assertTrue(results.any { it.className == "MegaRex_Character_BP_C" })
    }

    @Test
    fun `entry matching is token-based and case-insensitive`() {
        val entry =
            CatalogEntry(
                name = "Metal Hatchet",
                className = "PrimalItem_WeaponMetalHatchet_C",
                category = "Tools",
                nameTag = "Hatchet",
                aliases = listOf("Axe"),
            )

        assertTrue(entry.matches(""))
        assertTrue(entry.matches("metal HATCHET"))
        assertTrue(entry.matches("tools"))
        assertTrue(entry.matches("weaponmetalhatchet"))
        assertTrue(entry.matches("hatchet"))
        assertTrue(entry.matches("axe"))
        assertFalse(entry.matches("metal pick"))
    }

    @Test
    fun `catalog search respects result limit and blank query`() {
        assertEquals(3, ArkCatalogs.search(ArkCatalogs.creatures, "", limit = 3).size)
        assertEquals(2, ArkCatalogs.search(ArkCatalogs.creatures, "   ", limit = 2).size)
        assertTrue(ArkCatalogs.search(ArkCatalogs.creatures, "definitely-not-a-dino").isEmpty())
    }

    @Test
    fun `asa verification flag is true only for confirmed entries`() {
        assertTrue(CatalogEntry("Rex", "Rex_Character_BP_C", asa = "yes").isAsaVerified)
        assertFalse(CatalogEntry("Rex", "Rex_Character_BP_C", asa = "unknown").isAsaVerified)
        assertFalse(CatalogEntry("Rex", "Rex_Character_BP_C").isAsaVerified)
    }
}
