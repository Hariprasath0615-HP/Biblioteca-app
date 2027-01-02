package com.example

import com.example.model.CreatureCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class CreatureCatalogTest {
    @Test
    fun catalogueContainsAllStableCreatureIds() {
        val creatures = CreatureCatalog.search(limit = CreatureCatalog.TOTAL_CREATURES)
        assertEquals(CreatureCatalog.TOTAL_CREATURES, creatures.size)
        assertEquals((1..CreatureCatalog.TOTAL_CREATURES).toList(), creatures.map { it.id })
    }

    @Test
    fun outOfRangeIdsAreSafelyClamped() {
        assertEquals(1, CreatureCatalog.getById(Int.MIN_VALUE).id)
        assertEquals(CreatureCatalog.TOTAL_CREATURES, CreatureCatalog.getById(Int.MAX_VALUE).id)
    }

    @Test
    fun signatureCreaturesKeepTheirOriginalNames() {
        val expected = mapOf(
            1031 to "Puffalo", 1032 to "Emberkit", 1033 to "Bloopfin", 1034 to "Mossmunk",
            1035 to "Starwhisk", 1036 to "Shellby", 1037 to "Twizzle", 1038 to "Cinnabun",
            1039 to "Prismole", 1040 to "Petalyn", 1041 to "Noodlebug", 1042 to "Pebblit",
            1043 to "Frostmew", 1044 to "Drizzlewing", 1045 to "Duskpaws", 1046 to "Bramblepup",
            1047 to "Lullabell", 1048 to "Coraloo", 1049 to "Mallowisp", 1050 to "Tumblet"
        )
        expected.forEach { (id, name) -> assertEquals(name, CreatureCatalog.getById(id).name) }
    }

    @Test
    fun searchHonoursQueryOffsetAndLimit() {
        val firstPage = CreatureCatalog.search(limit = 12)
        val secondPage = CreatureCatalog.search(limit = 12, offset = 12)
        val named = CreatureCatalog.search(query = "Puffalo", limit = 5)
        assertEquals(12, firstPage.size)
        assertEquals(12, secondPage.size)
        assertTrue(firstPage.none { first -> secondPage.any { it.id == first.id } })
        assertTrue(named.any { it.name == "Puffalo" })
    }

    @Test
    fun concurrentLookupsReturnTheSameCachedSpecies() {
        val executor = Executors.newFixedThreadPool(8)
        try {
            val tasks = (1..64).map { Callable { CreatureCatalog.getById(1031) } }
            val results = executor.invokeAll(tasks).map { it.get() }
            results.forEach { assertSame(results.first(), it) }
        } finally {
            executor.shutdownNow()
        }
    }
}
