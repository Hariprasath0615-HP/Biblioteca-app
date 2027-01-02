package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.concurrent.ConcurrentHashMap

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
        "Glimmer", "Cuddle", "Meadow", "Moonbeam", "Sunpetal", "Velvet", "Cloudtop", "Starry", "Bramble", "Dreamtail"
    )

    private val abilitiesByCategory = mapOf(
        CreatureCategory.MYTHICAL to listOf("Sparkle Puff", "Cuddle Guard", "Twinkle Dash", "Dream Bubble"),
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

    private val cache = ConcurrentHashMap<Int, CreatureSpecies>(128)

    fun getById(rawId: Int): CreatureSpecies {
        val id = rawId.coerceIn(1, TOTAL_CREATURES)
        return cache.computeIfAbsent(id) { generateSpecies(it) }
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

    // These final legacy IDs now map to original, non-religious fantasy companions.
    // IDs remain stable so existing collections and pet ownership are preserved.
    private fun generateSpecies(id: Int): CreatureSpecies {
        val base = generateProceduralSpecies(id)
        val design = signatureDesigns[id] ?: return base
        return base.copy(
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

    private data class SignatureDesign(
        val name: String, val teenName: String, val adultName: String,
        val category: CreatureCategory, val lore: String, val ability: String,
        val body: BodySilhouette, val crest: EarHornType, val wings: WingType,
        val tail: TailType, val eyes: EyeStyle, val markings: MarkingPattern,
        val primary: Color, val secondary: Color, val accent: Color
    )

    private val signatureDesigns = mapOf(
        1031 to SignatureDesign("Puffalo", "Cloud Puffalo", "Cumulus Puffalo", CreatureCategory.FOREST,
            "A round, cloud-soft meadow buddy with tiny leaf-shaped ears and a floating pollen tail.", "Cloud Bounce",
            BodySilhouette.ROUND_BLOB, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.LANTERN_ORB, EyeStyle.BUTTON_CUTE, MarkingPattern.STAR_SPOTS,
            Color(0xFFD8C8F5), Color(0xFFFFF1FA), Color(0xFF9A78C8)),
        1032 to SignatureDesign("Emberkit", "Cinder Emberkit", "Sunspot Emberkit", CreatureCategory.CATS_DOGS,
            "A tiny fox-cat with oversized paws, a fluffy flame-shaped tail and a warm-hearted nature.", "Cuddleflame",
            BodySilhouette.LITHE_FELINE, EarHornType.POINTED_FOX, WingType.NONE, TailType.FLUFFY_PLUME, EyeStyle.SPARKLE_ROUND, MarkingPattern.CHEEK_BLUSH_RUNES,
            Color(0xFFF29A62), Color(0xFFFFE4B8), Color(0xFFB94D43)),
        1033 to SignatureDesign("Bloopfin", "Reef Bloopfin", "Sapphire Bloopfin", CreatureCategory.AQUATIC,
            "A bubble-cheeked swimmer with translucent side fins and a curled ribbon tail.", "Bubble Pop",
            BodySilhouette.SHELL_BEAST, EarHornType.FIN_CREST, WingType.NONE, TailType.MERMAID_FIN, EyeStyle.GENTLE_OVAL, MarkingPattern.BELLY_PATCH,
            Color(0xFF61C9E4), Color(0xFFE1FAFF), Color(0xFF3976C8)),
        1034 to SignatureDesign("Mossmunk", "Fern Mossmunk", "Oldgrove Mossmunk", CreatureCategory.FOREST,
            "A nimble acorn-hoarding forest friend with a leaf cape and a springy squirrel tail.", "Acorn Shield",
            BodySilhouette.LITHE_FELINE, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.LEAF_VINE, EyeStyle.BUTTON_CUTE, MarkingPattern.BELLY_PATCH,
            Color(0xFF83B879), Color(0xFFE8F4C9), Color(0xFF557B45)),
        1035 to SignatureDesign("Starwhisk", "Comet Starwhisk", "Orbit Starwhisk", CreatureCategory.FAIRIES,
            "A tiny floating kitten with star freckles, soft moth wings and a curious nose.", "Stardust Sprinkle",
            BodySilhouette.SPRITE_CHIBI, EarHornType.POINTED_FOX, WingType.BUTTERFLY_FAIRY, TailType.LANTERN_ORB, EyeStyle.STAR_PUPIL, MarkingPattern.STAR_SPOTS,
            Color(0xFF9C91E8), Color(0xFFF4EFFF), Color(0xFFFFD36B)),
        1036 to SignatureDesign("Shellby", "Tidepool Shellby", "Coral Crown Shellby", CreatureCategory.AQUATIC,
            "A cheerful turtle-like pal with a flower-shaped shell, tiny flippers and a shy smile.", "Shell Spin",
            BodySilhouette.SHELL_BEAST, EarHornType.NONE, WingType.NONE, TailType.NONE, EyeStyle.GENTLE_OVAL, MarkingPattern.STAR_SPOTS,
            Color(0xFF63B99B), Color(0xFFE2F4C9), Color(0xFFE6A65C)),
        1037 to SignatureDesign("Twizzle", "Ribbon Twizzle", "Prism Twizzle", CreatureCategory.BIRDS,
            "A two-crested songbird with mismatched feather tufts and a ribbon-like tail fan.", "Double Chirp",
            BodySilhouette.AVIAN_OVAL, EarHornType.FEATHER_PLUME, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.SPARKLE_ROUND, MarkingPattern.STRIPES,
            Color(0xFFE18AB8), Color(0xFFFFE8C8), Color(0xFF6D78C7)),
        1038 to SignatureDesign("Cinnabun", "Toasty Cinnabun", "Cinnamon Cinnabun", CreatureCategory.FOXES_RABBITS,
            "A cinnamon-roll bunny with long floppy ears, tiny paws and a warm swirl marking.", "Sugar Hop",
            BodySilhouette.ROUND_BLOB, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.FLUFFY_PLUME, EyeStyle.BUTTON_CUTE, MarkingPattern.BELLY_PATCH,
            Color(0xFFC98B67), Color(0xFFFFE6C9), Color(0xFF8D594A)),
        1039 to SignatureDesign("Prismole", "Glimmer Prismole", "Aurora Prismole", CreatureCategory.ELEMENTAL,
            "A velvet mole with a crystal nose, glowing cheek gems and tiny digging paws.", "Gem Digger",
            BodySilhouette.ROUND_BLOB, EarHornType.NONE, WingType.CRYSTAL_SHARD, TailType.NONE, EyeStyle.GLOW_MYSTIC, MarkingPattern.CRYSTAL_RUNES,
            Color(0xFF78BBD8), Color(0xFFE8F8FF), Color(0xFF9C78D0)),
        1040 to SignatureDesign("Petalyn", "Bloom Petalyn", "Garden Petalyn", CreatureCategory.FAIRIES,
            "A flower-tailed fawn sprite with petal ears and soft pollen wings.", "Petal Shower",
            BodySilhouette.SPRITE_CHIBI, EarHornType.ANTLERS, WingType.BUTTERFLY_FAIRY, TailType.LEAF_VINE, EyeStyle.GENTLE_OVAL, MarkingPattern.STAR_SPOTS,
            Color(0xFFF2A8C5), Color(0xFFFFF1D6), Color(0xFF6EAA76)),
        1041 to SignatureDesign("Noodlebug", "Wiggle Noodlebug", "Jellybean Noodlebug", CreatureCategory.HYBRID,
            "A soft, long-bodied cuddle bug with tiny feet, feeler ears and a jellybean-shaped nose.", "Wiggle Wave",
            BodySilhouette.SERPENT_COIL, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.LANTERN_ORB, EyeStyle.BUTTON_CUTE, MarkingPattern.STAR_SPOTS,
            Color(0xFFFFC66D), Color(0xFFFFF0C9), Color(0xFFDE7FA7)),
        1042 to SignatureDesign("Pebblit", "River Pebblit", "Granite Pebblit", CreatureCategory.ELEMENTAL,
            "A pocket-sized stone puppy with mossy eyebrows and a smooth pebble shell.", "Pebble Pals",
            BodySilhouette.SHELL_BEAST, EarHornType.NONE, WingType.NONE, TailType.NONE, EyeStyle.GENTLE_OVAL, MarkingPattern.BELLY_PATCH,
            Color(0xFF9AA7B7), Color(0xFFE6E9ED), Color(0xFF6F9A82)),
        1043 to SignatureDesign("Frostmew", "Snowdrop Frostmew", "Glacier Frostmew", CreatureCategory.CATS_DOGS,
            "A snow-cat with oversized mitten paws, fluffy ear tufts and a little icy nose.", "Snowflake Purr",
            BodySilhouette.LITHE_FELINE, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.FLUFFY_PLUME, EyeStyle.GENTLE_OVAL, MarkingPattern.STAR_SPOTS,
            Color(0xFFB7D7F3), Color(0xFFF7FCFF), Color(0xFF7795D2)),
        1044 to SignatureDesign("Drizzlewing", "Rainy Drizzlewing", "Monsoon Drizzlewing", CreatureCategory.BIRDS,
            "A round rainbird with a droplet crest, tiny webbed feet and a fan of cloud feathers.", "Rain Ribbon",
            BodySilhouette.AVIAN_OVAL, EarHornType.FIN_CREST, WingType.FEATHERED, TailType.FLUFFY_PLUME, EyeStyle.SPARKLE_ROUND, MarkingPattern.BELLY_PATCH,
            Color(0xFF76B8D8), Color(0xFFE7F8FF), Color(0xFF5572B7)),
        1045 to SignatureDesign("Duskpaws", "Velvet Duskpaws", "Moonshadow Duskpaws", CreatureCategory.GHOSTS,
            "A friendly dusk kitten with a soft shadow cape, glowing toe beans and a heart-shaped nose.", "Nightlight Nap",
            BodySilhouette.SPECTRAL_CLOAK, EarHornType.POINTED_FOX, WingType.WISPY_ETHEREAL, TailType.LANTERN_ORB, EyeStyle.BUTTON_CUTE, MarkingPattern.STAR_SPOTS,
            Color(0xFF77709D), Color(0xFFE7DFFF), Color(0xFFB7A4F2)),
        1046 to SignatureDesign("Bramblepup", "Hedge Bramblepup", "Wildrose Bramblepup", CreatureCategory.FOREST,
            "A puppy-like hedgehog with soft leaf quills, rounded cheeks and a wagging vine tail.", "Bramble Roll",
            BodySilhouette.SHELL_BEAST, EarHornType.FLUFFY_EARS, WingType.NONE, TailType.LEAF_VINE, EyeStyle.BUTTON_CUTE, MarkingPattern.STRIPES,
            Color(0xFFB88C6A), Color(0xFFFFE8C9), Color(0xFF6F9B5E)),
        1047 to SignatureDesign("Lullabell", "Chime Lullabell", "Dreamsong Lullabell", CreatureCategory.FAIRIES,
            "A floating bell-shaped moth with velvet wings and a glowing pearl belly.", "Sleepy Chime",
            BodySilhouette.SPRITE_CHIBI, EarHornType.FEATHER_PLUME, WingType.BUTTERFLY_FAIRY, TailType.LANTERN_ORB, EyeStyle.GENTLE_OVAL, MarkingPattern.STAR_SPOTS,
            Color(0xFFB6A3E8), Color(0xFFF8EEFF), Color(0xFFF4C76B)),
        1048 to SignatureDesign("Coraloo", "Reef Coraloo", "Tidegarden Coraloo", CreatureCategory.AQUATIC,
            "A tiny coral crab-dragon with soft pincers, frilled gills and a bubbly tail fin.", "Coral Confetti",
            BodySilhouette.SHELL_BEAST, EarHornType.FIN_CREST, WingType.NONE, TailType.MERMAID_FIN, EyeStyle.SPARKLE_ROUND, MarkingPattern.STAR_SPOTS,
            Color(0xFFF28F86), Color(0xFFFFE5D8), Color(0xFF4CA6B5)),
        1049 to SignatureDesign("Mallowisp", "Marshmallow Mallowisp", "Moonmallow Mallowisp", CreatureCategory.GHOSTS,
            "A harmless marshmallow wisp with tiny mitten hands, a floating scarf and a delighted grin.", "Cotton Cloud",
            BodySilhouette.ROUND_BLOB, EarHornType.NONE, WingType.WISPY_ETHEREAL, TailType.LANTERN_ORB, EyeStyle.BUTTON_CUTE, MarkingPattern.CHEEK_BLUSH_RUNES,
            Color(0xFFE6C8F2), Color(0xFFFFF7FF), Color(0xFF9E7DC8)),
        1050 to SignatureDesign("Tumblet", "Bouncy Tumblet", "Evergreen Tumblet", CreatureCategory.DRAGONS,
            "A tiny round dragon with oversized ears, stubby wings and a tail that curls like a cinnamon bun.", "Tumble Flame",
            BodySilhouette.STOUT_DRAKE, EarHornType.HORNS_CURVED, WingType.DRAGON_BAT, TailType.DRAGON_SPADE, EyeStyle.SPARKLE_ROUND, MarkingPattern.BELLY_PATCH,
            Color(0xFF82B9A4), Color(0xFFE7F7D8), Color(0xFFE59A5A))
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
        val baseName = "${prefix}${root} ${id.toString().padStart(4, '0')}"
        val teenName = "${teenTitles[(idx * 7) % teenTitles.size]} $baseName"
        val adultName = "${adultTitles[(idx * 11) % adultTitles.size]} $baseName"

        // Build a deterministic design recipe from several independent traits.
        // This keeps each creature ID stable while avoiding one fixed silhouette per category.
        val bodyOptions = when (category) {
            CreatureCategory.DRAGONS -> listOf(BodySilhouette.STOUT_DRAKE, BodySilhouette.SERPENT_COIL, BodySilhouette.ROUND_BLOB)
            CreatureCategory.CATS_DOGS -> listOf(BodySilhouette.LITHE_FELINE, BodySilhouette.ROUND_BLOB, BodySilhouette.SPRITE_CHIBI)
            CreatureCategory.BIRDS -> listOf(BodySilhouette.AVIAN_OVAL, BodySilhouette.SPRITE_CHIBI, BodySilhouette.ROUND_BLOB)
            CreatureCategory.FOXES_RABBITS -> listOf(BodySilhouette.LITHE_FELINE, BodySilhouette.ROUND_BLOB, BodySilhouette.SHELL_BEAST)
            CreatureCategory.FOREST -> listOf(BodySilhouette.ROUND_BLOB, BodySilhouette.SHELL_BEAST, BodySilhouette.LITHE_FELINE, BodySilhouette.SPRITE_CHIBI)
            CreatureCategory.AQUATIC -> listOf(BodySilhouette.SHELL_BEAST, BodySilhouette.SERPENT_COIL, BodySilhouette.ROUND_BLOB)
            CreatureCategory.FAIRIES -> listOf(BodySilhouette.SPRITE_CHIBI, BodySilhouette.ROUND_BLOB, BodySilhouette.AVIAN_OVAL)
            CreatureCategory.GHOSTS -> listOf(BodySilhouette.SPECTRAL_CLOAK, BodySilhouette.ROUND_BLOB, BodySilhouette.SPRITE_CHIBI)
            CreatureCategory.FRIENDLY_UNDEAD -> listOf(BodySilhouette.SPECTRAL_CLOAK, BodySilhouette.SHELL_BEAST, BodySilhouette.ROUND_BLOB)
            CreatureCategory.ELEMENTAL -> listOf(BodySilhouette.ROUND_BLOB, BodySilhouette.SHELL_BEAST, BodySilhouette.STOUT_DRAKE, BodySilhouette.SPRITE_CHIBI)
            CreatureCategory.HYBRID, CreatureCategory.MYTHICAL -> BodySilhouette.entries
        }
        val body = bodyOptions[Math.floorMod(idx * 7 + id / 11, bodyOptions.size)]

        val earOptions = when (category) {
            CreatureCategory.FOXES_RABBITS, CreatureCategory.CATS_DOGS -> listOf(EarHornType.POINTED_FOX, EarHornType.FLUFFY_EARS, EarHornType.NONE)
            CreatureCategory.DRAGONS -> listOf(EarHornType.HORNS_CURVED, EarHornType.FIN_CREST, EarHornType.FLUFFY_EARS)
            CreatureCategory.BIRDS -> listOf(EarHornType.FEATHER_PLUME, EarHornType.FIN_CREST, EarHornType.NONE)
            CreatureCategory.FOREST -> listOf(EarHornType.ANTLERS, EarHornType.FLUFFY_EARS, EarHornType.POINTED_FOX, EarHornType.NONE)
            CreatureCategory.FAIRIES -> listOf(EarHornType.FEATHER_PLUME, EarHornType.FLUFFY_EARS, EarHornType.ANTLERS, EarHornType.NONE)
            CreatureCategory.MYTHICAL -> listOf(EarHornType.FLUFFY_EARS, EarHornType.FEATHER_PLUME, EarHornType.POINTED_FOX, EarHornType.NONE)
            else -> listOf(EarHornType.NONE, EarHornType.FIN_CREST, EarHornType.FLUFFY_EARS, EarHornType.POINTED_FOX)
        }
        val earHorn = earOptions[Math.floorMod(idx * 11 + rarity.ordinal * 3, earOptions.size)]

        val wingOptions = when (category) {
            CreatureCategory.BIRDS -> listOf(WingType.FEATHERED, WingType.NONE, WingType.CRYSTAL_SHARD)
            CreatureCategory.DRAGONS -> listOf(WingType.DRAGON_BAT, WingType.NONE, WingType.CRYSTAL_SHARD)
            CreatureCategory.FAIRIES -> listOf(WingType.BUTTERFLY_FAIRY, WingType.NONE, WingType.FEATHERED)
            CreatureCategory.ELEMENTAL -> listOf(WingType.CRYSTAL_SHARD, WingType.NONE, WingType.WISPY_ETHEREAL)
            CreatureCategory.GHOSTS, CreatureCategory.FRIENDLY_UNDEAD -> listOf(WingType.WISPY_ETHEREAL, WingType.NONE, WingType.BUTTERFLY_FAIRY)
            else -> listOf(WingType.NONE, WingType.FEATHERED, WingType.BUTTERFLY_FAIRY, WingType.CRYSTAL_SHARD)
        }
        val wing = wingOptions[Math.floorMod(idx * 13 + category.ordinal * 5, wingOptions.size)]

        val tailOptions = when (category) {
            CreatureCategory.FOXES_RABBITS, CreatureCategory.CATS_DOGS -> listOf(TailType.FLUFFY_PLUME, TailType.FOX_MULTI, TailType.NONE)
            CreatureCategory.DRAGONS -> listOf(TailType.DRAGON_SPADE, TailType.FLUFFY_PLUME, TailType.NONE)
            CreatureCategory.AQUATIC -> listOf(TailType.MERMAID_FIN, TailType.LANTERN_ORB, TailType.NONE)
            CreatureCategory.FOREST -> listOf(TailType.LEAF_VINE, TailType.FLUFFY_PLUME, TailType.NONE)
            CreatureCategory.GHOSTS, CreatureCategory.FRIENDLY_UNDEAD -> listOf(TailType.LANTERN_ORB, TailType.FLUFFY_PLUME, TailType.NONE)
            else -> TailType.entries
        }
        val tail = tailOptions[Math.floorMod(idx * 17 + rarity.ordinal * 7, tailOptions.size)]

        val eye = EyeStyle.entries[Math.floorMod(idx * 3 + rarity.ordinal + category.ordinal, EyeStyle.entries.size)]
        val pattern = MarkingPattern.entries[Math.floorMod(idx * 11 + category.ordinal * 3, MarkingPattern.entries.size)]
        val palette = palettePairs[Math.floorMod(idx * 13 + category.ordinal * 3 + rarity.ordinal * 5, palettePairs.size)]
        val abilities = abilitiesByCategory[category] ?: listOf("Arcane Spark")
        val ability = abilities[Math.floorMod(idx * 3 + category.ordinal, abilities.size)]

        val basePwr = (12 + (idx % 9) + (rarity.ordinal * 8))
        val baseDef = (10 + ((idx * 2) % 8) + (rarity.ordinal * 6))

        val lore = when (rarity) {
            PetRarity.LEGENDARY -> "A one-of-a-kind ${category.label.lowercase()} companion with a rare personality and a special bond with its scholar."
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

}
