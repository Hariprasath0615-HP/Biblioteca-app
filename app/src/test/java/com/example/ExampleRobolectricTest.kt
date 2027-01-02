package com.example

import com.example.model.CreatureCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic local catalogue smoke test.
 *
 * The former template Robolectric test downloaded an Android runtime from Maven during CI
 * just to read one string resource. The project has no Android-specific behavior to validate
 * in that placeholder test; keep this smoke test offline and exercise a real app invariant.
 */
class ExampleRobolectricTest {
    @Test
    fun starterCompanionsAreAvailableAndHaveStableIds() {
        val starters = CreatureCatalog.starterPool()
        assertEquals(6, starters.size)
        assertEquals(6, starters.map { it.id }.toSet().size)
        assertTrue(starters.all { it.id in 1..CreatureCatalog.TOTAL_CREATURES })
    }
}
