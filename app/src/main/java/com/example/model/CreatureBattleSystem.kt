package com.example.model

enum class CreatureCombatRole(val label: String, val description: String) {
    GUARDIAN("Guardian", "Protects allies and absorbs pressure."),
    STRIKER("Striker", "Deals powerful focused damage."),
    SUPPORT("Support", "Restores allies and strengthens the party."),
    CONTROLLER("Controller", "Slows, roots or disrupts opponents.")
}

enum class CreatureAbilityKind(val label: String) {
    PASSIVE("Passive"),
    ELEMENTAL("Element Skill"),
    TECHNIQUE("Technique"),
    ULTIMATE("Ultimate")
}

data class CreatureAbility(
    val id: String,
    val name: String,
    val kind: CreatureAbilityKind,
    val description: String,
    val powerMultiplier: Double
)

fun CreatureSpecies.primaryElement(): CreatureElement =
    CreatureElement.forCreature(id, category)

fun CreatureSpecies.secondaryElement(): CreatureElement? {
    val primary = primaryElement()
    return if (id % 7 == 0 || id % 13 == 0) {
        CreatureElement.entries[(primary.ordinal + 5 + (id % 3)) % CreatureElement.entries.size]
            .takeIf { it != primary }
    } else null
}

fun CreatureSpecies.combatRole(): CreatureCombatRole =
    CreatureCombatRole.entries[(id + category.ordinal * 2) % CreatureCombatRole.entries.size]

fun CreatureSpecies.abilityKit(): List<CreatureAbility> {
    val element = primaryElement()
    val secondary = secondaryElement()
    val names = when (element) {
        CreatureElement.FLAME -> listOf("Cinder Pounce", "Flare Guard", "Wildfire Crown")
        CreatureElement.TIDE -> listOf("Riptide Pulse", "Pearl Shelter", "Maelstrom Song")
        CreatureElement.NATURE -> listOf("Bramble Bind", "Verdant Mend", "Elderbloom Burst")
        CreatureElement.EARTH -> listOf("Quake Slam", "Granite Ward", "Mountainheart")
        CreatureElement.GALE -> listOf("Zephyr Dash", "Updraft Veil", "Skybreaker Waltz")
        CreatureElement.STORM -> listOf("Volt Arc", "Static Aegis", "Thunderclap Nova")
        CreatureElement.FROST -> listOf("Glacier Shard", "Snowdrift Guard", "Winterglass Crown")
        CreatureElement.RADIANCE -> listOf("Dawn Spark", "Halo Mend", "Aurora Lance")
        CreatureElement.SHADOW -> listOf("Umbral Feint", "Dusk Mantle", "Eclipse Pulse")
        CreatureElement.CRYSTAL -> listOf("Prism Lance", "Facet Barrier", "Shatterlight Wave")
        CreatureElement.METAL -> listOf("Iron Talon", "Magnet Guard", "Titanium Tempest")
        CreatureElement.ARCANE -> listOf("Rune Bolt", "Glyph Veil", "Astral Overdrive")
    }
    val passive = when (element) {
        CreatureElement.FLAME -> "Warm Core"
        CreatureElement.TIDE -> "Flowing Spirit"
        CreatureElement.NATURE -> "Living Roots"
        CreatureElement.EARTH -> "Stoneheart"
        CreatureElement.GALE -> "Lightfoot"
        CreatureElement.STORM -> "Charged Nerves"
        CreatureElement.FROST -> "Winter Coat"
        CreatureElement.RADIANCE -> "Gentle Beacon"
        CreatureElement.SHADOW -> "Veil Walker"
        CreatureElement.CRYSTAL -> "Prismatic Skin"
        CreatureElement.METAL -> "Tempered Frame"
        CreatureElement.ARCANE -> "Rune Memory"
    }
    val dualNote = secondary?.let { " Resonates faintly with ${it.label.lowercase()}." }.orEmpty()
    return listOf(
        CreatureAbility("passive", passive, CreatureAbilityKind.PASSIVE, "A constant elemental trait.$dualNote", 0.0),
        CreatureAbility("elemental", names[0], CreatureAbilityKind.ELEMENTAL, "A focused ${element.label.lowercase()} attack.", 1.25),
        CreatureAbility("technique", names[1], CreatureAbilityKind.TECHNIQUE, "A tactical move shaped by ${element.label.lowercase()} energy.", 1.45),
        CreatureAbility("ultimate", names[2], CreatureAbilityKind.ULTIMATE, "The creature's signature elemental finisher.", 2.15)
    )
}
