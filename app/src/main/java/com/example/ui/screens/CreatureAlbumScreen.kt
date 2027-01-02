package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.MutedGold
import com.example.ui.theme.Parchment

@Composable
fun CreatureAlbumScreen(
    ownedPets: List<OwnedPet>,
    favourites: Set<Int>,
    onToggleFavourite: (Int) -> Unit,
    defeatedBossIds: Set<String> = emptySet()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Creature Codex") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Boss Codex (160)") })
        }
        if (selectedTab == 0) {
            CreatureSpeciesCatalogue(ownedPets, favourites, onToggleFavourite, modifier = Modifier.weight(1f))
        } else {
            BossBestiaryCatalogue(defeatedBossIds = defeatedBossIds, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CreatureSpeciesCatalogue(
    ownedPets: List<OwnedPet>,
    favourites: Set<Int>,
    onToggleFavourite: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CreatureCategory?>(null) }
    var selectedRarity by remember { mutableStateOf<PetRarity?>(null) }
    var selectedElement by remember { mutableStateOf<CreatureElement?>(null) }
    var showOnlyOwned by remember { mutableStateOf(false) }
    var limit by remember { mutableIntStateOf(60) }
    var detailSpecies by remember { mutableStateOf<CreatureSpecies?>(null) }

    val discoveredIds = remember(ownedPets) { ownedPets.map { it.creatureId.toInt() }.toSet() }
    val activeCreatureIds = remember(ownedPets) { ownedPets.filter { it.activeCompanion }.map { it.creatureId.toInt() }.toSet() }
    val completionPct = ((discoveredIds.size * 100f) / CreatureCatalog.TOTAL_CREATURES).coerceIn(0f, 100f)
    val visibleCreatures = remember(query, selectedCategory, selectedRarity, selectedElement, limit, showOnlyOwned, discoveredIds) {
        CreatureCatalog.search(query = query, category = selectedCategory, rarity = selectedRarity, limit = limit)
            .filter { selectedElement == null || it.primaryElement() == selectedElement }
            .let { list -> if (showOnlyOwned) list.filter { it.id in discoveredIds } else list }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            RpgPageHero(
                eyebrow = "SPECIES • ELEMENTS • DISCOVERY",
                title = "Creature Codex",
                subtitle = "${discoveredIds.size} of ${CreatureCatalog.TOTAL_CREATURES} companions discovered",
                icon = Icons.Filled.CollectionsBookmark,
                accent = MutedGold
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = MutedGold) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("The Living Creature Compendium", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                        Text("Volume I • ${CreatureCatalog.TOTAL_CREATURES} original species", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Discovered ${discoveredIds.size} / ${CreatureCatalog.TOTAL_CREATURES}  •  ${"%.1f".format(completionPct)}% complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FilterChip(selected = showOnlyOwned, onClick = { showOnlyOwned = !showOnlyOwned }, label = { Text("Owned") })
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { completionPct / 100f }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; limit = 60 },
                    placeholder = { Text("Search species, ID or habitat...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = selectedRarity == null, onClick = { selectedRarity = null }, label = { Text("All Rarities") }) }
                    items(PetRarity.entries) { rarity ->
                        FilterChip(selected = selectedRarity == rarity, onClick = { selectedRarity = rarity }, label = { Text(rarity.label) })
                    }
                }
                Spacer(Modifier.height(5.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All Types") }) }
                    items(CreatureCategory.entries) { category ->
                        FilterChip(selected = selectedCategory == category, onClick = { selectedCategory = category }, label = { Text(category.label) })
                    }
                }
                Spacer(Modifier.height(5.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = selectedElement == null, onClick = { selectedElement = null }, label = { Text("All Elements") }) }
                    items(CreatureElement.entries) { element ->
                        FilterChip(
                            selected = selectedElement == element,
                            onClick = { selectedElement = if (selectedElement == element) null else element },
                            label = { Text("${element.symbol} ${element.label}") }
                        )
                    }
                }
            }
        }

        items(visibleCreatures, key = { it.id }) { species ->
            val isDiscovered = species.id in discoveredIds
            val isFav = species.id in favourites
            val isActive = species.id in activeCreatureIds
            val element = species.primaryElement()
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { detailSpecies = species },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, if (isDiscovered) element.color.copy(alpha = 0.78f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                tonalElevation = if (isDiscovered) 4.dp else 1.dp,
                shadowElevation = if (isDiscovered) 3.dp else 0.dp
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("#${species.id.toString().padStart(4, '0')}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { onToggleFavourite(species.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Favourite creature",
                                tint = if (isFav) species.rarity.color else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    MonsterIllustration(species = species, stage = PetStage.BABY, stars = 1, isSilhouette = !isDiscovered, modifier = Modifier.size(104.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (isDiscovered) species.name else "Undiscovered Species",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (isDiscovered) "${element.symbol} ${element.label}" else "???",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDiscovered) element.color else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    if (isDiscovered) RarityBadge(species.rarity)
                    else Text("UNREGISTERED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isActive) Text("Active Companion", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (visibleCreatures.size >= limit && limit < CreatureCatalog.TOTAL_CREATURES) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                RpgButton(
                    text = "Load More • ${visibleCreatures.size} shown",
                    onClick = { limit = (limit + 60).coerceAtMost(CreatureCatalog.TOTAL_CREATURES) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    detailSpecies?.let { species ->
        var previewStage by remember(species.id) { mutableStateOf(PetStage.BABY) }
        val element = species.primaryElement()
        val abilities = species.abilityKit()
        AlertDialog(
            onDismissRequest = { detailSpecies = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("#${species.id} • ${species.stageDisplayName(previewStage)}")
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        RarityBadge(species.rarity)
                        Text("${element.symbol} ${element.label}", style = MaterialTheme.typography.labelMedium, color = element.color)
                    }
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val discovered = species.id in discoveredIds
                    MonsterIllustration(
                        species = species,
                        stage = previewStage,
                        stars = if (previewStage == PetStage.ADULT) 5 else if (previewStage == PetStage.TEEN) 3 else 1,
                        isSilhouette = !discovered,
                        modifier = Modifier.size(150.dp)
                    )
                    if (discovered) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            PetStage.entries.forEach { stage ->
                                FilterChip(selected = previewStage == stage, onClick = { previewStage = stage }, label = { Text(stage.label) })
                            }
                        }
                        Text(species.description, style = MaterialTheme.typography.bodySmall)
                        Text("${species.combatRole().label} • PWR ${species.basePower + previewStage.ordinal * 8} • DEF ${species.baseDefence + previewStage.ordinal * 6}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        species.secondaryElement()?.let { secondary ->
                            Text("Dual affinity: ${element.label} + ${secondary.label}", style = MaterialTheme.typography.labelSmall, color = secondary.color)
                        }
                        abilities.forEach { ability ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ability.kind.let { if (it == CreatureAbilityKind.ULTIMATE) MutedGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${ability.kind.label} • ${ability.name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(ability.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        Text("Undiscovered Species", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("This creature's identity, element and abilities are sealed until you hatch and obtain it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detailSpecies = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun BossBestiaryCatalogue(defeatedBossIds: Set<String>, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var selectedRealm by remember { mutableStateOf<DungeonRealm?>(null) }
    var selectedTier by remember { mutableStateOf<BossTier?>(null) }
    var detailBoss by remember { mutableStateOf<BossMonster?>(null) }
    val filteredBosses = remember(query, selectedRealm, selectedTier, defeatedBossIds) {
        BossCatalog.all.filter { boss ->
            val discovered = boss.id in defeatedBossIds
            (selectedRealm == null || boss.realm == selectedRealm) &&
                (selectedTier == null || boss.tier == selectedTier) &&
                (query.isBlank() || (discovered && (boss.name.contains(query.trim(), ignoreCase = true) ||
                    boss.title.contains(query.trim(), ignoreCase = true) || boss.element.label.contains(query.trim(), ignoreCase = true))))
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            RpgPageHero(
                eyebrow = "160 GUARDIANS • 8 REALMS",
                title = "Boss Bestiary",
                subtitle = "${defeatedBossIds.size} guardians revealed • shadows conceal undiscovered bosses",
                icon = Icons.Filled.Shield,
                accent = MutedGold
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = MutedGold) {
                Text("The Boss Bestiary", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text("A field guide to 160 original guardians, lair keepers and hidden encounters.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("8 realms", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("20 bosses per realm", style = MaterialTheme.typography.labelMedium, color = MutedGold, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search boss, title or element...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                )
                Spacer(Modifier.height(7.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = selectedRealm == null, onClick = { selectedRealm = null }, label = { Text("All Realms") }) }
                    items(DungeonRealm.entries) { realm ->
                        FilterChip(selected = selectedRealm == realm, onClick = { selectedRealm = realm }, label = { Text(realm.title) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = selectedTier == null, onClick = { selectedTier = null }, label = { Text("All Tiers") }) }
                    items(BossTier.entries) { tier ->
                        FilterChip(selected = selectedTier == tier, onClick = { selectedTier = tier }, label = { Text(tier.label) })
                    }
                }
            }
        }

        items(filteredBosses, key = { it.id }) { boss ->
            val discovered = boss.id in defeatedBossIds
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { detailBoss = boss },
                shape = RoundedCornerShape(19.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, if (discovered) boss.element.color.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                tonalElevation = 3.dp
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (discovered) boss.tier.label.uppercase() else "UNDISCOVERED", style = MaterialTheme.typography.labelSmall, color = if (discovered && boss.tier == BossTier.SOVEREIGN) MutedGold else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.ExtraBold)
                    BossMonsterIllustration(boss, sizeDp = 106.dp, isSilhouette = !discovered)
                    Text(if (discovered) boss.name else "Unknown Guardian", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (discovered) boss.title else "Defeat to reveal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Text(if (discovered) "${boss.element.symbol} ${boss.element.label}" else "???", style = MaterialTheme.typography.labelSmall, color = if (discovered) boss.element.color else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text(boss.realm.title, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }

        if (filteredBosses.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStateRpg(animal = MessengerAnimal.OWL, title = "No Bosses Found", subtitle = "Try another realm, tier or search term.")
            }
        }
    }

    detailBoss?.let { boss ->
        AlertDialog(
            onDismissRequest = { detailBoss = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (boss.id in defeatedBossIds) boss.name else "Unknown Guardian")
                    Text(if (boss.id in defeatedBossIds) boss.title else "Defeat this guardian to unlock its Codex entry", style = MaterialTheme.typography.labelMedium, color = if (boss.id in defeatedBossIds) boss.element.color else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val discovered = boss.id in defeatedBossIds
                    BossMonsterIllustration(boss, sizeDp = 176.dp, isSilhouette = !discovered)
                    Text(boss.realm.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    if (discovered) {
                        Text("${boss.tier.label} • ${boss.element.symbol} ${boss.element.label}${boss.secondaryElement?.let { " + " + it.label } ?: ""}", style = MaterialTheme.typography.labelMedium, color = boss.element.color)
                        Text(boss.description, style = MaterialTheme.typography.bodySmall)
                        Text("HP ${boss.baseHp} • ATK ${boss.baseAttack} • DEF ${boss.baseDefence}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("Weakness: ${boss.weakness.label}", style = MaterialTheme.typography.labelSmall, color = boss.weakness.color)
                        Text("Signature: ${boss.signatureAbility}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        boss.attacks.forEach { attack -> Text("• $attack", style = MaterialTheme.typography.labelSmall) }
                    } else {
                        Text("A shadow moves behind the sealed page. Defeat this boss in Dungeon World to reveal its name, element, lair and abilities.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detailBoss = null }) { Text("Close") } }
        )
    }
}
