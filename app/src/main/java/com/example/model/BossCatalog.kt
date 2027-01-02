package com.example.model

enum class BossTier(val label: String, val multiplier: Double, val description: String) {
    SOVEREIGN("Realm Sovereign", 3.25, "The final guardian of a realm."),
    APEX("Apex Warden", 2.35, "A high-threat boss with a signature battle mechanic."),
    REGIONAL("Regional Boss", 1.35, "A powerful guardian of a distinct region."),
    SECRET("Hidden Boss", 1.85, "A concealed encounter found beyond the main path.")
}

data class BossMonster(
    val id: String,
    val name: String,
    val title: String,
    val realm: DungeonRealm,
    val tier: BossTier,
    val element: CreatureElement,
    val secondaryElement: CreatureElement?,
    val description: String,
    val signatureAbility: String,
    val attacks: List<String>,
    val weakness: CreatureElement,
    val baseHp: Int,
    val baseAttack: Int,
    val baseDefence: Int,
    val artForm: Int,
    val legacyMonsterType: MonsterType
)

object BossCatalog {
    const val BOSSES_PER_REALM = 20
    const val TOTAL_BOSSES = 160

    private val roots = listOf(
        "Thornmaw", "Mossclaw", "Glimmerfang", "Briarback", "Cindervane",
        "Moonspike", "Shardhorn", "Riftcaller", "Stormcrest", "Dreadbloom",
        "Ironroot", "Frostveil", "Embercoil", "Duskwatcher", "Pearlbreaker",
        "Runebloom", "Skyrender", "Hollowmane", "Prismantle", "Nightbriar"
    )
    private val epithets = listOf(
        "the Ancient", "the Unbound", "the Watcher", "the Crowned", "the Restless",
        "the Hollow", "the Unbroken", "the Dreaming", "the Last Light", "the Deep",
        "the Unseen", "the Wild", "the Silent", "the Starforged", "the Forgotten",
        "the Evergloom", "the Verdant", "the Relentless", "the First Flame", "the Boundless"
    )
    private val realmNames = listOf(
        "Groveheart", "Prismdeep", "Gloamkeep", "Ashenreach",
        "Inkbound", "Sunscar", "Frosthollow", "Aetherfall"
    )
    private val elementCycles = listOf(
        listOf(CreatureElement.NATURE, CreatureElement.EARTH, CreatureElement.TIDE, CreatureElement.GALE),
        listOf(CreatureElement.CRYSTAL, CreatureElement.METAL, CreatureElement.ARCANE, CreatureElement.STORM),
        listOf(CreatureElement.SHADOW, CreatureElement.ARCANE, CreatureElement.RADIANCE, CreatureElement.FROST),
        listOf(CreatureElement.FLAME, CreatureElement.EARTH, CreatureElement.STORM, CreatureElement.METAL),
        listOf(CreatureElement.ARCANE, CreatureElement.RADIANCE, CreatureElement.SHADOW, CreatureElement.CRYSTAL),
        listOf(CreatureElement.EARTH, CreatureElement.FLAME, CreatureElement.METAL, CreatureElement.NATURE),
        listOf(CreatureElement.FROST, CreatureElement.TIDE, CreatureElement.GALE, CreatureElement.CRYSTAL),
        listOf(CreatureElement.ARCANE, CreatureElement.STORM, CreatureElement.RADIANCE, CreatureElement.SHADOW)
    )
    private val attackVerbs = listOf("Rend", "Surge", "Nova", "Tempest", "Collapse", "Requiem", "Barrage", "Eclipse")

    fun forRealm(realm: DungeonRealm): List<BossMonster> =
        List(BOSSES_PER_REALM) { index -> create(realm, index) }

    val all: List<BossMonster> by lazy {
        DungeonRealm.entries.flatMap(::forRealm)
    }

    fun getById(id: String): BossMonster? = all.firstOrNull { it.id == id }

    private fun create(realm: DungeonRealm, index: Int): BossMonster {
        val tier = when (index) {
            0 -> BossTier.SOVEREIGN
            in 1..3 -> BossTier.APEX
            in 4..11 -> BossTier.REGIONAL
            else -> BossTier.SECRET
        }
        val rootIndex = (index * 7 + realm.ordinal * 3) % roots.size
        val epithetIndex = (index * 9 + realm.ordinal * 5) % epithets.size
        val elementCycle = elementCycles[realm.ordinal]
        val element = elementCycle[(index + realm.ordinal) % elementCycle.size]
        val secondary = if (index % 4 == 0) {
            CreatureElement.entries[(element.ordinal + 4 + realm.ordinal) % CreatureElement.entries.size]
                .takeIf { it != element }
        } else null
        val realmPower = realm.recommendedPower
        val hp = ((190 + realm.ordinal * 30 + index * 11) * tier.multiplier).toInt()
        val attack = 13 + realm.ordinal * 3 + index / 2 + tier.ordinal * 5
        val defence = 8 + realm.ordinal * 2 + index / 3 + tier.ordinal * 4
        val signature = when (element) {
            CreatureElement.FLAME -> "Caldera Break"
            CreatureElement.TIDE -> "Abyssal Undertow"
            CreatureElement.NATURE -> "Worldroot Snare"
            CreatureElement.EARTH -> "Continental Slam"
            CreatureElement.GALE -> "Cyclone Rend"
            CreatureElement.STORM -> "Skyfire Tempest"
            CreatureElement.FROST -> "Glacier Lock"
            CreatureElement.RADIANCE -> "Dawnfall Ray"
            CreatureElement.SHADOW -> "Umbral Devour"
            CreatureElement.CRYSTAL -> "Prism Shatter"
            CreatureElement.METAL -> "Ironheart Siege"
            CreatureElement.ARCANE -> "Runebreaker Pulse"
        }
        val attacks = listOf(
            "${element.label} ${attackVerbs[(index + realm.ordinal) % attackVerbs.size]}",
            "${attackVerbs[(index + 3) % attackVerbs.size]}ing Field",
            "${attackVerbs[(index + 5) % attackVerbs.size]} of the ${realmNames[realm.ordinal]}"
        )
        return BossMonster(
            id = "${realm.name.lowercase()}_${(index + 1).toString().padStart(2, '0')}",
            name = "${realmNames[realm.ordinal]} ${roots[rootIndex]}",
            title = epithets[epithetIndex],
            realm = realm,
            tier = tier,
            element = element,
            secondaryElement = secondary,
            description = "A ${tier.label.lowercase()} born in the ${realm.title}. Its living armour channels ${element.label.lowercase()} energy and its battle pattern changes as the encounter turns.",
            signatureAbility = signature,
            attacks = attacks,
            weakness = element.weaknessAgainst(),
            baseHp = (hp + realmPower * 2).coerceAtLeast(180),
            baseAttack = attack,
            baseDefence = defence,
            artForm = (index + realm.ordinal * 2) % 8,
            legacyMonsterType = MonsterType.entries[(index + realm.ordinal) % MonsterType.entries.size]
        )
    }
}
