package com.example.data

import com.example.model.*

object BiblioticaSeedData {
    val defaultHouses = listOf(
        House(
            id = "embercrest",
            name = "Embercrest",
            motto = "Courage in Every Chapter",
            description = "Scholars of daring curiosity, firelight debates, and bold dungeon expeditions.",
            colorHex = "#D65A4F",
            emblem = "phoenix",
            totalPoints = 120L,
            weeklyPoints = 45L,
            monthlyPoints = 120L,
            memberCount = 0L
        ),
        House(
            id = "thornvale",
            name = "Thornvale",
            motto = "Wisdom Rooted Deep",
            description = "Keepers of botanical lore, gentle creature care, and steadfast library stewardship.",
            colorHex = "#3D8B5E",
            emblem = "stag",
            totalPoints = 115L,
            weeklyPoints = 40L,
            monthlyPoints = 115L,
            memberCount = 0L
        ),
        House(
            id = "aetherwing",
            name = "Aetherwing",
            motto = "Beyond the Horizon Spire",
            description = "Astral researchers, quick-witted duelists, and seekers of lost star-charts.",
            colorHex = "#4788C7",
            emblem = "owl",
            totalPoints = 118L,
            weeklyPoints = 42L,
            monthlyPoints = 118L,
            memberCount = 0L
        ),
        House(
            id = "goldenshade",
            name = "Goldenshade",
            motto = "Honor, Craft, and Light",
            description = "Artisans of gemcraft, diligent readers, and guardians of the Grand Vault.",
            colorHex = "#D6A134",
            emblem = "lion",
            totalPoints = 110L,
            weeklyPoints = 38L,
            monthlyPoints = 110L,
            memberCount = 0L
        )
    )

    val defaultBooks = listOf(
        Book(
            id = "book_arcane_botany",
            title = "Compendium of Luminescent Flora",
            author = "Prof. Elara Moss",
            isbn = "978-1-4028-9462-1",
            department = "Magical Botany",
            category = "Science & Alchemy",
            subject = "Herbology",
            publicationYear = 2024,
            language = "English",
            description = "An illustrated field manual covering glowing ferns, moon-lotus nectar, and soothing tonics for tired familiars.",
            coverColorHex = "#3E7D5B",
            shelf = "S-04",
            rack = "R-02",
            floor = "1st Floor",
            totalCopies = 5,
            availableCopies = 5
        ),
        Book(
            id = "book_starlight_algorithms",
            title = "Astral Data Structures & Runic Logic",
            author = "Archmage K. Turing",
            isbn = "978-1-4028-9463-8",
            department = "Computer Science",
            category = "Engineering",
            subject = "Algorithms",
            publicationYear = 2025,
            language = "English",
            description = "Bridges classic graph theory with enchanted labyrinth pathfinding and cooperative dungeon tactics.",
            coverColorHex = "#3A7CA5",
            shelf = "S-12",
            rack = "R-05",
            floor = "2nd Floor",
            totalCopies = 4,
            availableCopies = 4
        ),
        Book(
            id = "book_dragon_anatomy",
            title = "Three Stages of Companion Evolution",
            author = "Dr. Lyra Ember",
            isbn = "978-1-4028-9464-5",
            department = "Creature Studies",
            category = "Bestiary",
            subject = "Pet Evolution",
            publicationYear = 2023,
            language = "English",
            description = "Documents the Baby, Teen, and Adult transformations across 1,000+ academy creatures and star milestones.",
            coverColorHex = "#6B53A6",
            shelf = "S-01",
            rack = "R-01",
            floor = "1st Floor",
            totalCopies = 6,
            availableCopies = 6
        ),
        Book(
            id = "book_crystal_physics",
            title = "Prism Harmonics & Seven Gems",
            author = "Master Orion Vale",
            isbn = "978-1-4028-9465-2",
            department = "Physics & Gems",
            category = "Science & Alchemy",
            subject = "Crystallography",
            publicationYear = 2022,
            language = "English",
            description = "Explores the lattice properties of Ruby, Sapphire, Emerald, Amethyst, Topaz, Diamond, and Obsidian.",
            coverColorHex = "#C25B7E",
            shelf = "S-08",
            rack = "R-03",
            floor = "2nd Floor",
            totalCopies = 3,
            availableCopies = 3
        ),
        Book(
            id = "book_forgotten_chronicles",
            title = "Chronicles of the Forgotten Library",
            author = "Vespera Quill",
            isbn = "978-1-4028-9466-9",
            department = "Arcane Literature",
            category = "History & Lore",
            subject = "Academy History",
            publicationYear = 2021,
            language = "English",
            description = "Uncovers the founding of Embercrest, Thornvale, Aetherwing, and Goldenshade houses.",
            coverColorHex = "#D4A74A",
            shelf = "S-02",
            rack = "R-04",
            floor = "3rd Floor",
            totalCopies = 4,
            availableCopies = 4
        ),
        Book(
            id = "book_sparring_tactics",
            title = "Gentle Sparring & Arena Etiquette",
            author = "Coach Rowan Gale",
            isbn = "978-1-4028-9467-6",
            department = "Battle Arts",
            category = "Strategy",
            subject = "Arena Combat",
            publicationYear = 2024,
            language = "English",
            description = "Teaches non-lethal turn-based pet sparring strategies, defence timing, and sportsmanship.",
            coverColorHex = "#D65A4F",
            shelf = "S-15",
            rack = "R-01",
            floor = "1st Floor",
            totalCopies = 5,
            availableCopies = 5
        ),
        Book(
            id = "book_calculus_spellcraft",
            title = "Differential Equations for Potion Brewing",
            author = "Prof. H. Euler",
            isbn = "978-1-4028-9468-3",
            department = "Mathematics",
            category = "Mathematics",
            subject = "Calculus",
            publicationYear = 2023,
            language = "English",
            description = "Applies rate-of-change models to healing elixirs, energy restoration, and antidote stabilization.",
            coverColorHex = "#4788C7",
            shelf = "S-09",
            rack = "R-06",
            floor = "2nd Floor",
            totalCopies = 4,
            availableCopies = 4
        ),
        Book(
            id = "book_mythic_languages",
            title = "Lexicon of Owl & Crow Messengers",
            author = "Scribe Miriam Thorne",
            isbn = "978-1-4028-9469-0",
            department = "Arcane Literature",
            category = "Languages",
            subject = "Linguistics",
            publicationYear = 2020,
            language = "French",
            description = "Decodes the chirps, glyphs, and envelope seals used by Bibliotica's animal messengers.",
            coverColorHex = "#8B5CF6",
            shelf = "S-06",
            rack = "R-02",
            floor = "3rd Floor",
            totalCopies = 3,
            availableCopies = 3
        )
    )

    // Note: Store NEVER sells additional pets (per requirement 16 & 27.8)
    // The student market sells eggs only. Consumables remain earnable through quests,
    // reading milestones and expeditions, but cannot be purchased from the store.
    val defaultStoreItems = listOf(
        StoreItem(
            id = "egg_common",
            name = "Meadow Egg",
            category = "Common Eggs",
            description = "A gentle starter egg. Published hatch rates: 65% Common, 25% Uncommon, 8% Rare, 1.8% Epic, 0.2% Legendary.",
            rarity = PetRarity.COMMON.name,
            silverCost = 120,
            stock = 9999,
            effectType = "EGG_COMMON",
            effectValue = 1
        ),
        StoreItem(
            id = "egg_uncommon",
            name = "Glimmer Egg",
            category = "Uncommon Eggs",
            description = "A softly glowing egg. Hatch rates: 45% Common, 35% Uncommon, 15% Rare, 4.5% Epic, 0.5% Legendary.",
            rarity = PetRarity.UNCOMMON.name,
            goldCost = 8,
            silverCost = 180,
            stock = 5000,
            effectType = "EGG_UNCOMMON",
            effectValue = 1
        ),
        StoreItem(
            id = "egg_rare",
            name = "Runebound Egg",
            category = "Rare Eggs",
            description = "An egg etched with ancient runes. Hatch rates: 25% Uncommon, 45% Rare, 25% Epic, 5% Legendary.",
            rarity = PetRarity.RARE.name,
            goldCost = 18,
            stock = 2500,
            effectType = "EGG_RARE",
            effectValue = 1
        ),
        StoreItem(
            id = "egg_epic",
            name = "Astral Egg",
            category = "Epic Eggs",
            description = "A radiant astral egg. Hatch rates: 35% Rare, 50% Epic, 15% Legendary.",
            rarity = PetRarity.EPIC.name,
            goldCost = 35,
            gemType = GemType.AMETHYST.name,
            gemCost = 1,
            stock = 1000,
            effectType = "EGG_EPIC",
            effectValue = 1
        ),
        StoreItem(
            id = "egg_legendary",
            name = "Celestial Egg",
            category = "Legendary Eggs",
            description = "A star-forged egg. Hatch rates: 70% Epic, 30% Legendary.",
            rarity = PetRarity.LEGENDARY.name,
            goldCost = 75,
            gemType = GemType.DIAMOND.name,
            gemCost = 2,
            stock = 250,
            effectType = "EGG_LEGENDARY",
            effectValue = 1
        )
,
        StoreItem(
            id = "chest_common",
            name = "Meadow Creature Chest",
            category = "Common Chests",
            description = "A nest-wrapped woodland chest containing one Common Egg. Its shell carries leaf and meadow markings.",
            rarity = PetRarity.COMMON.name,
            silverCost = 100,
            stock = 9999,
            effectType = "CHEST_COMMON",
            effectValue = 1
        ),
        StoreItem(
            id = "chest_uncommon",
            name = "Glimmer Creature Chest",
            category = "Uncommon Chests",
            description = "A softly glowing chest containing one Uncommon Egg, traced with wind-rune filigree.",
            rarity = PetRarity.UNCOMMON.name,
            goldCost = 8,
            silverCost = 150,
            stock = 5000,
            effectType = "CHEST_UNCOMMON",
            effectValue = 1
        ),
        StoreItem(
            id = "chest_rare",
            name = "Runebound Creature Chest",
            category = "Rare Chests",
            description = "A blue-violet relic chest containing one Rare Egg with crystal and arcane shell details.",
            rarity = PetRarity.RARE.name,
            goldCost = 18,
            stock = 2500,
            effectType = "CHEST_RARE",
            effectValue = 1
        ),
        StoreItem(
            id = "chest_epic",
            name = "Astral Creature Chest",
            category = "Epic Chests",
            description = "A radiant astral chest containing one Epic Egg, decorated with star-metal and prismatic seams.",
            rarity = PetRarity.EPIC.name,
            goldCost = 35,
            gemType = GemType.AMETHYST.name,
            gemCost = 1,
            stock = 1000,
            effectType = "CHEST_EPIC",
            effectValue = 1
        ),
        StoreItem(
            id = "chest_legendary",
            name = "Aurora Creature Chest",
            category = "Legendary Chests",
            description = "A brilliant aurora chest containing one Legendary Egg with gilded runes and a radiant core.",
            rarity = PetRarity.LEGENDARY.name,
            goldCost = 75,
            gemType = GemType.DIAMOND.name,
            gemCost = 2,
            stock = 250,
            effectType = "CHEST_LEGENDARY",
            effectValue = 1
        ),
        StoreItem(
            id = "hatching_booster",
            name = "Nestkeeper's Hatching Booster",
            category = "Hatching Boosters",
            description = "A warm feather charm that removes 20 taps from the active egg's hatch requirement. Up to four can be applied to one egg.",
            rarity = PetRarity.RARE.name,
            goldCost = 10,
            silverCost = 120,
            stock = 9999,
            effectType = "HATCH_BOOSTER",
            effectValue = 20
        )
    )

    val defaultAssignments = listOf(
        HouseAssignment(
            id = "assign_week_1",
            title = "Comparative Study: Luminescent Flora & Potions",
            description = "Borrow a Magical Botany or Mathematics tome and write a short 3-sentence summary comparing how herbs stabilize healing potions.",
            assignmentType = "Book Comparison",
            houseId = "ALL",
            pointsReward = 25L,
            dueDateLabel = "Sunday 11:59 PM",
            active = true
        ),
        HouseAssignment(
            id = "assign_week_2",
            title = "Creature Lore Quiz: Three-Stage Evolution",
            description = "Inspect any 3 creatures in the 1,050+ Monster Album and describe their Baby-to-Adult growth traits.",
            assignmentType = "Magical Knowledge Challenge",
            houseId = "ALL",
            pointsReward = 20L,
            dueDateLabel = "Next Wednesday",
            active = true
        )
    )

    val defaultEvents = listOf(
        CalendarEvent(
            id = "evt_daily_reward",
            title = "Moon Rabbit Daily Blessing",
            description = "Claim your daily coins, gems, and streak bonus from the Sanctuary.",
            category = "Reward Availability",
            dateIso = "2026-12-16",
            timeLabel = "All Day"
        ),
        CalendarEvent(
            id = "evt_crystal_raid",
            title = "Crystal Caverns Co-op Expedition",
            description = "Form a 2-4 scholar party to challenge the Crystal Golem boss for Sapphire & Diamond drops.",
            category = "Dungeon Event",
            dateIso = "2026-12-17",
            timeLabel = "4:00 PM"
        ),
        CalendarEvent(
            id = "evt_house_cup",
            title = "Inter-House Sparring & Reading Cup",
            description = "Earn bonus house points through on-time returns and friendly pet sparring.",
            category = "Competition",
            dateIso = "2026-12-19",
            timeLabel = "2:00 PM"
        ),
        CalendarEvent(
            id = "evt_assignment_due",
            title = "Weekly House Assignment Deadline",
            description = "Submit your house research summary before midnight.",
            category = "Weekly Assignment",
            dateIso = "2026-12-20",
            timeLabel = "11:59 PM"
        )
    )
}
