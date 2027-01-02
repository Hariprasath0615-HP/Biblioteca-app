package com.example

import com.example.model.BossCatalog
import com.example.model.BossTier
import com.example.model.CreatureElement
import com.example.model.CreatureCatalog
import com.example.model.DungeonRealm
import com.example.model.abilityKit
import com.example.model.primaryElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BossCatalogTest {
    @Test
    fun catalogueContains160UniqueBossesAcrossEightRealms() {
        assertEquals(160, BossCatalog.all.size)
        assertEquals(160, BossCatalog.all.map { it.id }.toSet().size)
        assertEquals(160, BossCatalog.all.map { it.name }.toSet().size)
        DungeonRealm.entries.forEach { realm ->
            assertEquals(20, BossCatalog.forRealm(realm).size)
        }
    }

    @Test
    fun eachRealmHasOneSovereignThreeApexEightRegionalAndEightSecretBosses() {
        DungeonRealm.entries.forEach { realm ->
            val tiers = BossCatalog.forRealm(realm).groupingBy { it.tier }.eachCount()
            assertEquals(1, tiers[BossTier.SOVEREIGN])
            assertEquals(3, tiers[BossTier.APEX])
            assertEquals(8, tiers[BossTier.REGIONAL])
            assertEquals(8, tiers[BossTier.SECRET])
        }
    }

    @Test
    fun bossArtUsesAllEightSilhouetteFamilies() {
        assertEquals((0..7).toSet(), BossCatalog.all.map { it.artForm }.toSet())
    }

    @Test
    fun everyBossHasARealElementWeaknessAndThreeAttacks() {
        BossCatalog.all.forEach { boss ->
            assertTrue(boss.baseHp > 0)
            assertTrue(boss.baseAttack > 0)
            assertTrue(boss.baseDefence > 0)
            assertTrue(boss.attacks.size == 3)
            assertTrue(boss.weakness.isStrongAgainst(boss.element))
            assertNotNull(BossCatalog.getById(boss.id))
        }
        assertEquals(CreatureElement.FLAME, CreatureCatalog.getById(1032).primaryElement())
    }

    @Test
    fun signatureCompanionsHaveFourDistinctAbilitySlots() {
        val kit = CreatureCatalog.getById(1032).abilityKit()
        assertEquals(4, kit.size)
        assertEquals(listOf("passive", "elemental", "technique", "ultimate"), kit.map { it.id })
        assertEquals(4, kit.map { it.name }.toSet().size)
    }
}
