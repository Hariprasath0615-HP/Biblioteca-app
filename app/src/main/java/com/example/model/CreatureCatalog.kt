package com.example.model

import androidx.compose.ui.graphics.Color

enum class BodySilhouette { ROUND_BLOB, LITHE_FELINE, STOUT_DRAKE, AVIAN_OVAL, SERPENT_COIL, SPRITE_CHIBI, SHELL_BEAST, SPECTRAL_CLOAK }
enum class EarHornType { NONE, FLUFFY_EARS, POINTED_FOX, HORNS_CURVED, ANTLERS, FIN_CREST, HALO_CROWN, FEATHER_PLUME }
enum class WingType { NONE, FEATHERED, DRAGON_BAT, BUTTERFLY_FAIRY, CRYSTAL_SHARD, WISPY_ETHEREAL }
enum class TailType { NONE, FLUFFY_PLUME, DRAGON_SPADE, FOX_MULTI, MERMAID_FIN, LANTERN_ORB, LEAF_VINE }
enum class EyeStyle { SPARKLE_ROUND, GENTLE_OVAL, FIERCE_SLANT, STAR_PUPIL, BUTTON_CUTE, GLOW_MYSTIC }
enum class MarkingPattern { SOLID, BELLY_PATCH, STRIPES, STAR_SPOTS, CRYSTAL_RUNES, CHEEK_BLUSH_RUNES }

data class CreatureSpecies(
    val id: Int,
    val name: String,
    val teenName: String,
    val adultName: String,
    val category: CreatureCategory,
    val rarity: PetRarity,
    val description: String,
    val signatureAbility: String,
    val basePower: Int,
    val baseDefence: Int,
    val bodySilhouette: BodySilhouette,
    val earHornType: EarHornType,
    val wingType: WingType,
    val tailType: TailType,
    val eyeStyle: EyeStyle,
    val markingPattern: MarkingPattern,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color
) {
    fun stageDisplayName(stage: PetStage): String = when (stage) {
        PetStage.BABY -> name
        PetStage.TEEN -> teenName
        PetStage.ADULT -> adultName
    }
}

object CreatureCatalog {
    const val TOTAL_CREATURES = 1050

    // Exact rarity counts: 525 Common (50%), 263 Uncommon (25%), 157 Rare (15%), 84 Epic (8%), 21 Legendary (2%)
    private val raritySchedule: List<PetRarity> by lazy {
        buildList(TOTAL_CREATURES) {
            repeat(525) { add(PetRarity.COMMON) }
            repeat(263) { add(PetRarity.UNCOMMON) }
            repeat(157) { add(PetRarity.RARE) }
            repeat(84) { add(PetRarity.EPIC) }
            repeat(21) { add(PetRarity.LEGENDARY) }
        }
    }

    private val prefixes = listOf(
        "Lumi", "Vel", "Astra", "Bram", "Cinder", "Dew", "Elv", "Fae", "Glim", "Haze",
        "Iris", "Jasp", "Kestrel", "Lark", "Moss", "Nyx", "Opal", "Petal", "Quill", "Rune",
        "Sable", "Thorn", "Umbra", "Vesper", "Wisp", "Zephyr", "Aether", "Beryl", "Clover", "Dusk",
        "Echo", "Fern", "Garnet", "Hollow", "Ivory", "Juniper", "Koi", "Lichen", "Mirth", "Nectar",
        "Onyx", "Plume", "Quartz", "Ripple", "Sol", "Tinsel", "Ursa", "Verdant", "Willow", "Zinnia"
    )

    private val roots = listOf(
        "puff", "whisk", "drake", "finch", "kit", "sprout", "fin", "glint", "wisp", "marrow",
        "spark", "claw", "wing", "tail", "bloom", "shell", "moth", "hound", "lynx", "newt",
        "owl", "hare", "stag", "sprite", "shade", "ember", "frost", "crest", "orb", "wyrm"
    )

    private val teenTitles = listOf(
        "Apprentice", "Adept", "Swift", "Glowing", "Mystic", "Crested", "Runic", "Starbound", "Verdant", "Arcane"
    )

    private val adultTitles = listOf(
        "Archon", "Sovereign", "Elder", "Celestial", "Grand", "Luminary", "Mythic", "Chronicle", "Astral", "Paragon"
    )

    private val abilitiesByCategory = mapOf(
        CreatureCategory.MYTHICAL to listOf("Astral Roar", "Rune Nova", "Fable Strike", "Mythic Aegis"),
        CreatureCategory.DRAGONS to listOf("Starlight Breath", "Ember Vortex", "Gilded Wing", "Draconic Pulse"),
        CreatureCategory.CATS_DOGS to listOf("Velvet Pounce", "Moonlit Howl", "Purr Ward", "Comet Dash"),
        CreatureCategory.BIRDS to listOf("Gale Feather", "Dawn Song", "Sky Talon", "Prism Gust"),
        CreatureCategory.FOXES_RABBITS to listOf("Nine-Tail Trick", "Clover Leap", "Mirage Dash", "Lantern Charm"),
        CreatureCategory.FOREST to listOf("Bramble Bind", "Sunleaf Mend", "Moss Shield", "Acorn Volley"),
        CreatureCategory.AQUATIC to listOf("Tidal Bubble", "Coral Barrier", "Pearl Surge", "Mist Wave"),
        CreatureCategory.FAIRIES to listOf("Pollen Gleam", "Chime Heal", "Pixie Waltz", "Rainbow Veil"),
        CreatureCategory.GHOSTS to listOf("Wisp Chill", "Lantern Drift", "Echo Haunt", "Phantom Veil"),
        CreatureCategory.FRIENDLY_UNDEAD to listOf("Bone Rattle", "Cozy Shroud", "Crypt Lantern", "Soul Hug"),
        CreatureCategory.ELEMENTAL to listOf("Crystal Flare", "Spark Cascade", "Gale Shard", "Magma Ring"),
        CreatureCategory.HYBRID to listOf("Chimera Fang", "Twin Resonance", "Fusion Gleam", "Omni Guard")
    )

    private val palettePairs = listOf(
        Triple(Color(0xFFC5B4F0), Color(0xFFF3EEFF), Color(0xFFD4A74A)), // Pastel Lavender & Gold
        Triple(Color(0xFF9ACCF5), Color(0xFFE6F4FF), Color(0xFF567FD6)), // Powder Blue & Cobalt
        Triple(Color(0xFFF4A9C1), Color(0xFFFFEEF4), Color(0xFFC94D7B)), // Blush Pink & Rose
        Triple(Color(0xFF8FD1A8), Color(0xFFE8FAEE), Color(0xFF3E7D5B)), // Sage Green & Forest
        Triple(Color(0xFFF3C677), Color(0xFFFFF7E3), Color(0xFFD66A4F)), // Warm Cream & Amber
        Triple(Color(0xFF9ADBD5), Color(0xFFE6FAF8), Color(0xFF3B8E8C)), // Seafoam & Teal
        Triple(Color(0xFFE3A689), Color(0xFFFFF0E8), Color(0xFFA64B38)), // Peach Coral & Rust
        Triple(Color(0xFFB5A7DF), Color(0xFFF1EDFF), Color(0xFF6B53A6)), // Plum Mist & Violet
        Triple(Color(0xFF8295C9), Color(0xFFE8EEFF), Color(0xFFF0B44C)), // Twilight Indigo & Star
        Triple(Color(0xFFA3C982), Color(0xFFF1FAE8), Color(0xFF5B8A3C)), // Meadow Moss & Leaf
        Triple(Color(0xFFD99FE0), Color(0xFFFCEEFF), Color(0xFF8B4399)), // Orchid Pastel & Magenta
        Triple(Color(0xFF7EC4CF), Color(0xFFE6F8FA), Color(0xFFE07A5F))  // Sky Cyan & Terracotta
    )

    private val cache = HashMap<Int, CreatureSpecies>(128)

    fun getById(rawId: Int): CreatureSpecies {
        val id = rawId.coerceIn(1, TOTAL_CREATURES)
        return cache.getOrPut(id) { generateSpecies(id) }
    }

    fun starterPool(): List<CreatureSpecies> = listOf(
        getById(1), getById(2), getById(3), getById(4), getById(5), getById(6)
    )

    fun search(
        query: String = "",
        category: CreatureCategory? = null,
        rarity: PetRarity? = null,
        limit: Int = 80,
        offset: Int = 0
    ): List<CreatureSpecies> {
        val q = query.trim().lowercase()
        val matched = ArrayList<CreatureSpecies>(limit)
        var skipped = 0
        for (id in 1..TOTAL_CREATURES) {
            val species = getById(id)
            if (category != null && species.category != category) continue
            if (rarity != null && species.rarity != rarity) continue
            if (q.isNotEmpty()) {
                val hit = species.name.lowercase().contains(q) ||
                    species.adultName.lowercase().contains(q) ||
                    species.category.label.lowercase().contains(q) ||
                    id.toString() == q
                if (!hit) continue
            }
            if (skipped < offset) {
                skipped++
                continue
            }
            matched.add(species)
            if (matched.size >= limit) break
        }
        return matched
    }

    // The final twenty legacy IDs are reserved for individually authored mythic species.
    // Their IDs remain stable so existing pet ownership and saved references are not remapped.
    private fun generateSpecies(id: Int): CreatureSpecies {
        val procedural = generateProceduralSpecies(id)
        val design = mythicDesigns[id] ?: return procedural
        return procedural.copy(
            name = design.name,
            teenName = design.teenName,
            adultName = design.adultName,
            category = design.category,
            rarity = PetRarity.LEGENDARY,
            description = design.lore,
            signatureAbility = design.ability,
            bodySilhouette = design.body,
            earHornType = design.crest,
            wingType = design.wings,
            tailType = design.tail,
            eyeStyle = design.eyes,
            markingPattern = design.markings,
            primaryColor = design.primary,
            secondaryColor = design.secondary,
            accentColor = design.accent,
            basePower = 42 + (id % 9),
            baseDefence = 38 + (id % 7)
        )
    }

    private data class MythicDesign(
        val name: String, val teenName: String, val adultName: String,
        val category: CreatureCategory, val lore: String, val ability: String,
        val body: BodySilhouette, val crest: EarHornType, val wings: WingType,
        val tail: TailType, val eyes: EyeStyle, val markings: MarkingPattern,
        val primary: Color, val secondary: Color, val accent: Color
    )

    private val mythicDesigns = mapOf(
        1031 to MythicDesign("Yazhi Cub", "Temple Guardian Yazhi", "Raj Yazhi", CreatureCategory.MYTHICAL,
            "A beloved guardian inspired by South Indian temple sculpture, with a lion's body, expressive face and ornate mane.", "Temple Roar",
            BodySilhouette.LITHE_FELINE, EarHornType.HORNS_CURVED, WingType.NONE, TailType.DRAGON_SPADE, EyeStyle.FIERCE_SLANT, MarkingPattern.CHEEK_BLUSH_RUNES,
            Color(0xFFE6A64B), Color(0xFFFFE6A6), Color(0xFF8B3F2F)),
        1032 to MythicDesign("Garuda Chick", "Skyfire Garuda", "Suparna Garuda", CreatureCategory.BIRDS,
            "A noble celestial eagle guardian with a hooked beak, feathered crest and powerful wings.", "Solar Talon",
            BodySilhouette.AVIAN_OVAL, EarHornType.FEATHER_PLUME, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.STAR_PUPIL, MarkingPattern.CRYSTAL_RUNES,
            Color(0xFFE3A34A), Color(0xFFFFE8B7), Color(0xFF8C4A25)),
        1033 to MythicDesign("Airavata Calf", "Cloud-Riding Airavata", "Airavata of the Eight Skies", CreatureCategory.MYTHICAL,
            "A gentle celestial elephant with cloud-soft ears, a curled trunk and pearl-like tusks.", "Monsoon Blessing",
            BodySilhouette.SHELL_BEAST, EarHornType.FLUFFY_EARS, WingType.WISPY_ETHEREAL, TailType.LANTERN_ORB, EyeStyle.GENTLE_OVAL, MarkingPattern.STAR_SPOTS,
            Color(0xFFD8E8F7), Color(0xFFF8FBFF), Color(0xFF7C9BCB)),
        1034 to MythicDesign("Makara Hatchling", "Tidecrest Makara", "Ocean Crown Makara", CreatureCategory.AQUATIC,
            "A river guardian blending aquatic dragon, crocodilian and fish features with a sweeping finned tail.", "Abyssal Current",
            BodySilhouette.SERPENT_COIL, EarHornType.FIN_CREST, WingType.NONE, TailType.MERMAID_FIN, EyeStyle.GLOW_MYSTIC, MarkingPattern.CRYSTAL_RUNES,
            Color(0xFF3BAFC2), Color(0xFFB9F2EA), Color(0xFF245A91)),
        1035 to MythicDesign("Sharabha Cub", "Stormclaw Sharabha", "Eight-Limbed Sharabha", CreatureCategory.MYTHICAL,
            "A legendary temple guardian with a leonine torso, extra limbs, feathered details and a proud crest.", "Eightfold Pounce",
            BodySilhouette.LITHE_FELINE, EarHornType.FEATHER_PLUME, WingType.FEATHERED, TailType.DRAGON_SPADE, EyeStyle.FIERCE_SLANT, MarkingPattern.STRIPES,
            Color(0xFF9B78C9), Color(0xFFE8D9FF), Color(0xFFFFC45C)),
        1036 to MythicDesign("Naga Pearlscale", "Mooncoil Naga", "Ananta Naga", CreatureCategory.MYTHICAL,
            "A wise serpent spirit with a hooded cobra crest, jewel-like scales and a floating pearl.", "Serpent Aegis",
            BodySilhouette.SERPENT_COIL, EarHornType.FIN_CREST, WingType.NONE, TailType.LANTERN_ORB, EyeStyle.GLOW_MYSTIC, MarkingPattern.CRYSTAL_RUNES,
            Color(0xFF4D9C78), Color(0xFFC7F0C9), Color(0xFFE4B95B)),
        1037 to MythicDesign("Gandaberunda Twinflame", "Twin-Sun Gandaberunda", "Gandaberunda Sovereign", CreatureCategory.BIRDS,
            "A rare two-headed celestial bird, each head with its own expression and sweeping plumage.", "Twin Horizon",
            BodySilhouette.AVIAN_OVAL, EarHornType.FEATHER_PLUME, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.STAR_PUPIL, MarkingPattern.STAR_SPOTS,
            Color(0xFFB94D55), Color(0xFFFFD18B), Color(0xFF593C8E)),
        1038 to MythicDesign("Phoenix Emberling", "Dawnfire Phoenix", "Immortal Phoenix", CreatureCategory.BIRDS,
            "A reborn firebird with layered flame-feathers, a fan tail and a warm, hopeful personality.", "Rebirth Flare",
            BodySilhouette.AVIAN_OVAL, EarHornType.FEATHER_PLUME, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.SPARKLE_ROUND, MarkingPattern.CHEEK_BLUSH_RUNES,
            Color(0xFFE85D35), Color(0xFFFFD36A), Color(0xFF9B3C85)),
        1039 to MythicDesign("Qilin Foal", "Jade Qilin", "Celestial Qilin", CreatureCategory.MYTHICAL,
            "A gentle hoofed guardian with a scaled body, single branching horn and flowing cloud mane.", "Jade Blessing",
            BodySilhouette.LITHE_FELINE, EarHornType.ANTLERS, WingType.WISPY_ETHEREAL, TailType.LEAF_VINE, EyeStyle.GENTLE_OVAL, MarkingPattern.CRYSTAL_RUNES,
            Color(0xFF63B99A), Color(0xFFD9F5C4), Color(0xFFE7B95A)),
        1040 to MythicDesign("Fenghuang Chick", "Prism Fenghuang", "Fenghuang Empress", CreatureCategory.BIRDS,
            "A graceful auspicious bird with long ribbon-like tail feathers and a crown-shaped crest.", "Five Virtues",
            BodySilhouette.AVIAN_OVAL, EarHornType.HALO_CROWN, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.STAR_PUPIL, MarkingPattern.STAR_SPOTS,
            Color(0xFFDA6A9B), Color(0xFFFFE6A5), Color(0xFF4F9EAA)),
        1041 to MythicDesign("Kitsune Kit", "Moonveil Kitsune", "Nine-Tailed Kitsune", CreatureCategory.FOXES_RABBITS,
            "A clever fox spirit whose nine tails move independently and glow with foxfire.", "Ninefold Mirage",
            BodySilhouette.LITHE_FELINE, EarHornType.POINTED_FOX, WingType.NONE, TailType.FOX_MULTI, EyeStyle.STAR_PUPIL, MarkingPattern.STAR_SPOTS,
            Color(0xFFF0E7FF), Color(0xFFFFC7D8), Color(0xFF8D65D7)),
        1042 to MythicDesign("Bai Ze Cub", "Runehorn Bai Ze", "Bai Ze Sage", CreatureCategory.MYTHICAL,
            "A wise guardian beast covered in luminous markings and known for its knowledge of spirits.", "Bestiary Insight",
            BodySilhouette.SHELL_BEAST, EarHornType.ANTLERS, WingType.NONE, TailType.FLUFFY_PLUME, EyeStyle.GLOW_MYSTIC, MarkingPattern.CRYSTAL_RUNES,
            Color(0xFFE9E3D5), Color(0xFFFFFFFF), Color(0xFF657BAA)),
        1043 to MythicDesign("Fenrir Pup", "Frostfang Fenrir", "Worldbreaker Fenrir", CreatureCategory.CATS_DOGS,
            "A mighty wolf spirit with oversized paws, a thick winter ruff and a protective heart.", "Ragnarok Howl",
            BodySilhouette.LITHE_FELINE, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.FLUFFY_PLUME, EyeStyle.FIERCE_SLANT, MarkingPattern.STRIPES,
            Color(0xFF7188B8), Color(0xFFE7F0FF), Color(0xFF4B4A78)),
        1044 to MythicDesign("Sleipnir Foal", "Eightwind Sleipnir", "Sleipnir of the Bifrost", CreatureCategory.MYTHICAL,
            "A swift eight-legged sky horse with a flowing mane and luminous hoofprints.", "Bifrost Gallop",
            BodySilhouette.LITHE_FELINE, EarHornType.FEATHER_PLUME, WingType.WISPY_ETHEREAL, TailType.FLUFFY_PLUME, EyeStyle.GENTLE_OVAL, MarkingPattern.STAR_SPOTS,
            Color(0xFFB9C7E8), Color(0xFFF8F4FF), Color(0xFF8A69C5)),
        1045 to MythicDesign("Cerberus Pup", "Emberguard Cerberus", "Threefold Gatekeeper", CreatureCategory.MYTHICAL,
            "A friendly three-headed guardian hound; each head has a distinct mood and personality.", "Triple Guard",
            BodySilhouette.LITHE_FELINE, EarHornType.HORNS_CURVED, WingType.NONE, TailType.DRAGON_SPADE, EyeStyle.BUTTON_CUTE, MarkingPattern.STRIPES,
            Color(0xFF493B68), Color(0xFF9D78B8), Color(0xFFFFA45E)),
        1046 to MythicDesign("Ammit Cub", "Duneheart Ammit", "Ammit Devourer of Shadows", CreatureCategory.MYTHICAL,
            "A distinctive riverbank guardian combining crocodilian scales, a powerful feline body and rounded hippo-like features.", "Judgement Chomp",
            BodySilhouette.SHELL_BEAST, EarHornType.FIN_CREST, WingType.NONE, TailType.DRAGON_SPADE, EyeStyle.GLOW_MYSTIC, MarkingPattern.STRIPES,
            Color(0xFF7C9362), Color(0xFFD6C18D), Color(0xFF594638)),
        1047 to MythicDesign("Simurgh Chick", "Cloudplume Simurgh", "Simurgh of a Thousand Tales", CreatureCategory.BIRDS,
            "An ancient benevolent bird with a long iridescent tail and healing feathers.", "Storyweaver Wind",
            BodySilhouette.AVIAN_OVAL, EarHornType.FEATHER_PLUME, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.GENTLE_OVAL, MarkingPattern.CRYSTAL_RUNES,
            Color(0xFF4B9E9A), Color(0xFFFFD7A0), Color(0xFF8D6BC1)),
        1048 to MythicDesign("Kelpie Foal", "Mistwater Kelpie", "Moonlit Kelpie", CreatureCategory.AQUATIC,
            "A playful water horse with a flowing mane of droplets and a mane that ripples like a stream.", "Undertow Dash",
            BodySilhouette.SERPENT_COIL, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.MERMAID_FIN, EyeStyle.SPARKLE_ROUND, MarkingPattern.BELLY_PATCH,
            Color(0xFF438EAA), Color(0xFFB8E8E9), Color(0xFF4265A8)),
        1049 to MythicDesign("Baku Dreamling", "Cloudsleep Baku", "Baku Dream Eater", CreatureCategory.MYTHICAL,
            "A gentle dream-eating chimera with a soft tapir-like muzzle, rounded ears and a sleepy smile.", "Nightmare Nibble",
            BodySilhouette.ROUND_BLOB, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.LANTERN_ORB, EyeStyle.BUTTON_CUTE, MarkingPattern.STAR_SPOTS,
            Color(0xFFB49BD8), Color(0xFFF0E7FF), Color(0xFF6B8FC4)),
        1050 to MythicDesign("Roc Chick", "Stormwing Roc", "Roc of the Seven Winds", CreatureCategory.BIRDS,
            "A colossal legendary bird reimagined as a curious, oversized fledgling with broad wings.", "Tempest Lift",
            BodySilhouette.AVIAN_OVAL, EarHornType.FEATHER_PLUME, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.SPARKLE_ROUND, MarkingPattern.STRIPES,
            Color(0xFF9A704E), Color(0xFFF1D7A8), Color(0xFF5A6F9D))
    )

    private fun generateProceduralSpecies(id: Int): CreatureSpecies {
        // Deterministic permutation so rarities & categories interleave naturally across IDs
        val idx = id - 1
        val rarityIdx = ((idx * 37 + 13) % TOTAL_CREATURES)
        val rarity = raritySchedule[rarityIdx]
        val categories = CreatureCategory.entries
        val category = categories[(idx * 5 + idx / 12) % categories.size]

        val prefix = prefixes[(idx + (idx / 50) * 7) % prefixes.size]
        val root = roots[(idx / prefixes.size + idx * 3) % roots.size]
        val suffixNumber = if (idx >= prefixes.size * roots.size) " ${romanOrNum(idx)}" else ""
        val baseName = "${prefix}${root}$suffixNumber"
        val teenName = "${teenTitles[(idx * 7) % teenTitles.size]} $baseName"
        val adultName = "${adultTitles[(idx * 11) % adultTitles.size]} $baseName"

        val body = when (category) {
            CreatureCategory.DRAGONS -> if (idx % 2 == 0) BodySilhouette.STOUT_DRAKE else BodySilhouette.SERPENT_COIL
            CreatureCategory.CATS_DOGS, CreatureCategory.FOXES_RABBITS -> BodySilhouette.LITHE_FELINE
            CreatureCategory.BIRDS -> BodySilhouette.AVIAN_OVAL
            CreatureCategory.FAIRIES -> BodySilhouette.SPRITE_CHIBI
            CreatureCategory.GHOSTS, CreatureCategory.FRIENDLY_UNDEAD -> BodySilhouette.SPECTRAL_CLOAK
            CreatureCategory.AQUATIC -> if (idx % 2 == 0) BodySilhouette.SHELL_BEAST else BodySilhouette.SERPENT_COIL
            else -> BodySilhouette.entries[(idx * 3 + category.ordinal) % BodySilhouette.entries.size]
        }

        val earHorn = when (category) {
            CreatureCategory.FOXES_RABBITS, CreatureCategory.CATS_DOGS -> if (idx % 2 == 0) EarHornType.POINTED_FOX else EarHornType.FLUFFY_EARS
            CreatureCategory.DRAGONS -> if (idx % 2 == 0) EarHornType.HORNS_CURVED else EarHornType.FIN_CREST
            CreatureCategory.BIRDS -> EarHornType.FEATHER_PLUME
            CreatureCategory.FOREST -> if (idx % 2 == 0) EarHornType.ANTLERS else EarHornType.FLUFFY_EARS
            CreatureCategory.FAIRIES, CreatureCategory.MYTHICAL -> if (rarity == PetRarity.LEGENDARY) EarHornType.HALO_CROWN else EarHornType.HORNS_CURVED
            else -> EarHornType.entries[(idx * 5 + 1) % EarHornType.entries.size]
        }

        val wing = when (category) {
            CreatureCategory.BIRDS -> WingType.FEATHERED
            CreatureCategory.DRAGONS -> WingType.DRAGON_BAT
            CreatureCategory.FAIRIES -> WingType.BUTTERFLY_FAIRY
            CreatureCategory.ELEMENTAL -> WingType.CRYSTAL_SHARD
            CreatureCategory.GHOSTS -> WingType.WISPY_ETHEREAL
            else -> if (idx % 3 == 0) WingType.entries[(idx % (WingType.entries.size - 1)) + 1] else WingType.NONE
        }

        val tail = when (category) {
            CreatureCategory.FOXES_RABBITS -> if (idx % 2 == 0) TailType.FOX_MULTI else TailType.FLUFFY_PLUME
            CreatureCategory.DRAGONS -> TailType.DRAGON_SPADE
            CreatureCategory.AQUATIC -> TailType.MERMAID_FIN
            CreatureCategory.FOREST -> TailType.LEAF_VINE
            CreatureCategory.GHOSTS, CreatureCategory.ELEMENTAL -> TailType.LANTERN_ORB
            else -> TailType.entries[(idx * 7) % TailType.entries.size]
        }

        val eye = EyeStyle.entries[(idx * 3 + rarity.ordinal) % EyeStyle.entries.size]
        val pattern = MarkingPattern.entries[(idx * 11 + category.ordinal) % MarkingPattern.entries.size]
        val palette = palettePairs[(idx * 13 + category.ordinal * 3) % palettePairs.size]
        val abilities = abilitiesByCategory[category] ?: listOf("Arcane Spark")
        val ability = abilities[(idx * 3) % abilities.size]

        val basePwr = (12 + (idx % 9) + (rarity.ordinal * 8))
        val baseDef = (10 + ((idx * 2) % 8) + (rarity.ordinal * 6))

        val lore = when (rarity) {
            PetRarity.LEGENDARY -> "A mythical ${category.label.lowercase()} guardian spoken of only in the forbidden scrolls of Bibliotica."
            PetRarity.EPIC -> "An enchanted ${category.label.lowercase()} companion drawn to scholars who master deep library lore."
            PetRarity.RARE -> "A prized ${category.label.lowercase()} spirit whose markings shimmer whenever pages turn nearby."
            PetRarity.UNCOMMON -> "A spirited ${category.label.lowercase()} familiar fond of sunlit reading alcoves and warm tea."
            PetRarity.COMMON -> "A cheerful ${category.label.lowercase()} academy creature that curls beside open textbooks."
        }

        return CreatureSpecies(
            id = id,
            name = baseName,
            teenName = teenName,
            adultName = adultName,
            category = category,
            rarity = rarity,
            description = lore,
            signatureAbility = ability,
            basePower = basePwr,
            baseDefence = baseDef,
            bodySilhouette = body,
            earHornType = earHorn,
            wingType = wing,
            tailType = tail,
            eyeStyle = eye,
            markingPattern = pattern,
            primaryColor = palette.first,
            secondaryColor = palette.second,
            accentColor = palette.third
        )
    }

    private fun romanOrNum(n: Int): String = when ((n / 1500) % 3) {
        0 -> "II"
        1 -> "III"
        else -> "IV"
    }
}
