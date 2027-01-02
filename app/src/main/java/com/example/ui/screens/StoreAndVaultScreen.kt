package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun StoreAndVaultScreen(
    user: UserAccount,
    storeItems: List<StoreItem>,
    activePet: OwnedPet?,
    isVerifiedGod: Boolean,
    onBuyItem: (StoreItem) -> Unit,
    onExchangeGem: (GemType) -> Unit,
    onOpenMysteryChest: () -> Unit,
    onUseVaultItemOnPet: (String) -> Unit,
    onOpenRarityChest: (String) -> Unit,
    onBeginEggHatch: (String) -> Unit,
    onUseHatchingBooster: () -> Unit
) {
    if (!isVerifiedGod && user.roleEnum() != UserRole.STUDENT) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Store access is reserved for Students and God.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Market, 1 = Gems Exchange, 2 = Treasure Vault
    var openingChestId by remember { mutableStateOf<String?>(null) }
    val chestReveal by animateFloatAsState(
        targetValue = if (openingChestId == null) 0f else 1f,
        animationSpec = tween(durationMillis = 720),
        label = "treasure_chest_reveal"
    )
    LaunchedEffect(openingChestId) {
        if (openingChestId != null) {
            kotlinx.coroutines.delay(2100)
            openingChestId = null
        }
    }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember(storeItems) {
        listOf("All") + storeItems
            .filter { it.effectType.startsWith("CHEST_") || it.effectType == "HATCH_BOOSTER" }
            .map { it.category }.distinct()
    }
    val filteredStore = remember(storeItems, selectedCategory) {
        storeItems.filter {
            it.enabled && (it.effectType.startsWith("CHEST_") || it.effectType == "HATCH_BOOSTER") &&
                (selectedCategory == "All" || it.category == selectedCategory)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    SoftGoldBg.copy(alpha = 0.34f),
                    MaterialTheme.colorScheme.background,
                    LavenderMist.copy(alpha = 0.22f)
                )
            )
        ),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RpgPageHero(
                    eyebrow = "THE TREASURE EXCHANGE",
                    title = "Creature Chest Market",
                    subtitle = "Choose a rarity, reveal its egg and hatch a new companion. Individual pets are never sold.",
                    icon = Icons.Filled.Storefront,
                    accent = MutedGold
                )
                RpgCard(containerColor = SoftGoldBg.copy(alpha = 0.65f), borderColor = MutedGold) {
                    CurrencyStrip(user = user)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        StorePromiseChip("Surprise hatch", Modifier.weight(1f))
                        StorePromiseChip("No pet sales", Modifier.weight(1f))
                        StorePromiseChip("Rarity chests", Modifier.weight(1f))
                    }
                }
            }
        openingChestId?.let { chestId ->
            val rarityKey = chestId.substringAfter("chest_", "").substringBefore("_").uppercase()
            val chestRarity = PetRarity.values().firstOrNull { it.name == rarityKey } ?: PetRarity.COMMON
            Dialog(onDismissRequest = { openingChestId = null }) {
                RpgCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = Color(0xFF211936),
                    borderColor = chestRarity.color
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("TREASURE UNSEALED", style = MaterialTheme.typography.labelLarge, color = MutedGold, fontWeight = FontWeight.Black)
                        Text("A magical chest is opening…", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Box(
                            modifier = Modifier.fillMaxWidth().height(190.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier.size(176.dp).background(
                                    Brush.radialGradient(listOf(chestRarity.color.copy(alpha = 0.48f), Color.Transparent)),
                                    RoundedCornerShape(100)
                                )
                            )
                            ChestOpeningIllustration(
                                rarity = chestRarity,
                                openProgress = chestReveal,
                                modifier = Modifier.size(172.dp).graphicsLayer {
                                    val bounce = kotlin.math.sin(chestReveal * Math.PI).toFloat()
                                    scaleX = 0.88f + bounce * 0.10f
                                    scaleY = 0.88f + bounce * 0.10f
                                }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Market") }, modifier = Modifier.testTag("tab_market"))
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Gems") }, modifier = Modifier.testTag("tab_gems"))
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Vault") }, modifier = Modifier.testTag("tab_vault"))
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Choose a rarity chest", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text("Open the chest to receive its matching egg. Buy boosters to shorten incubation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                "${filteredStore.size} offers",
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                items(filteredStore, key = { it.id }) { item ->
                    val rarity = PetRarity.fromRaw(item.rarity)
                    val ownedQty = user.itemCount(item.id)
                    RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = rarity.color.copy(alpha = 0.85f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Brush.verticalGradient(listOf(rarity.color.copy(alpha = 0.30f), rarity.color.copy(alpha = 0.07f))))
                                    .border(BorderStroke(1.dp, rarity.color.copy(alpha = 0.42f)), RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.effectType.startsWith("CHEST_")) {
                                    ChestRarityIllustration(rarity = rarity, modifier = Modifier.size(120.dp))
                                } else {
                                    HatchingBoosterIllustration(modifier = Modifier.size(110.dp))
                                }
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = rarity.color.copy(alpha = 0.65f),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(9.dp).size(17.dp)
                                )
                                Surface(
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp),
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        rarity.name.lowercase().replaceFirstChar { it.uppercase() },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = rarity.color,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (ownedQty > 0) {
                                        Surface(shape = RoundedCornerShape(50), color = SageGreen) {
                                            Text("x$ownedQty", style = MaterialTheme.typography.labelSmall, color = ForestSage, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                                Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val odds = when (rarity) {
                            PetRarity.COMMON -> "80% Common • 16% Uncommon • 4% Rare"
                            PetRarity.UNCOMMON -> "80% Uncommon • 17% Rare • 3% Epic"
                            PetRarity.RARE -> "80% Rare • 18% Epic • 2% Legendary"
                            PetRarity.EPIC -> "85% Epic • 15% Legendary"
                            PetRarity.LEGENDARY -> "100% Legendary"
                        }
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = rarity.color.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.30f))
                        ) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp)) {
                                Text(if (item.effectType == "HATCH_BOOSTER") "INCUBATION BOOST" else "EGG RARITY ODDS", style = MaterialTheme.typography.labelSmall, color = rarity.color, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    if (item.effectType == "HATCH_BOOSTER") "Removes 20 taps from the active egg. Up to four boosters per egg."
                                    else odds,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (item.effectType.startsWith("CHEST_")) {
                            Text("The chest reveals an egg first. Its creature stays hidden until the egg has been tapped and hatched.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            val costParts = buildList {
                                if (item.goldCost > 0) add("${item.goldCost} Gold")
                                if (item.silverCost > 0) add("${item.silverCost} Silver")
                                if (item.gemCost > 0 && item.gemType.isNotBlank()) {
                                    add("${item.gemCost} ${GemType.fromRaw(item.gemType)?.label ?: item.gemType}")
                                }
                            }.joinToString(" + ").ifBlank { "Free" }
                            Column(Modifier.weight(1f)) {
                                Text(costParts, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            }
                            RpgButton(
                                text = when {
                                    item.stock <= 0L -> "Sold Out"
                                    item.effectType == "HATCH_BOOSTER" -> "Buy Booster"
                                    else -> "Buy Chest"
                                },
                                icon = Icons.Filled.ShoppingBag,
                                onClick = { onBuyItem(item) },
                                enabled = item.stock > 0L,
                                testTag = "buy_${item.id}"
                            )
                        }
                    }
                }
            }

            1 -> {
                item {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Seven Academy Gems", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Exchange rare gems forged in daily blessings and dungeons for Gold & Silver Coins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(GemType.entries) { gem ->
                    val count = user.gemCount(gem)
                    val goldValue = (gem.rarity.ordinal + 1) * 12L
                    val silverValue = (gem.rarity.ordinal + 1) * 35L
                    RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = gem.color.copy(alpha = 0.7f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GemIllustration(gem = gem, sizeDp = 46.dp)
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(gem.label, style = MaterialTheme.typography.titleMedium)
                                    RarityBadge(gem.rarity)
                                }
                                Text(gem.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text("Owned: $count  •  Rate: +$goldValue Gold & +$silverValue Silver", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            RpgButton(
                                text = "Trade 1",
                                enabled = count > 0L,
                                onClick = { onExchangeGem(gem) },
                                testTag = "trade_gem_${gem.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            2 -> {
                val ownedEntries = if (isVerifiedGod) {
                    (user.inventory.keys + storeItems.map { it.id } + listOf(
                        "mystery_box", "food_normal", "food_premium", "potion_healing", "potion_energy",
                        "potion_growth", "potion_power", "potion_defence", "potion_dungeon", "antidote_elixir",
                        "accessory_crown", "creature_token"
                    )).distinct().map { it to Long.MAX_VALUE }
                } else {
                    user.inventory.entries.filter { it.value > 0L }.map { it.key to it.value }
                }
                item {
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isVerifiedGod) "The Infinite God Vault" else "Scholar's Treasure Vault", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (isVerifiedGod) "Unlimited access to all stored chests, eggs, boosters and supplies."
                                    else "Avatar Frame: ${user.avatarFrame.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val boxes = user.itemCount("mystery_box")
                            if (boxes > 0L) {
                                RpgButton(
                                    text = "Open Chest ($boxes)",
                                    icon = Icons.Filled.CardGiftcard,
                                    containerColor = MutedGold,
                                    onClick = onOpenMysteryChest,
                                    testTag = "open_mystery_chest_button"
                                )
                            }
                        }
                    }
                }

                if (ownedEntries.isEmpty()) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.RABBIT,
                            title = "Vault is Empty",
                            subtitle = "Claim Daily Blessings, clear Dungeons, or visit the Market to fill your vault."
                        )
                    }
                } else {
                    items(ownedEntries, key = { it.first }) { (itemId, qty) ->
                        val catalogItem = storeItems.firstOrNull { it.id == itemId }
                        val label = catalogItem?.name ?: itemId.replace('_', ' ').replaceFirstChar { it.uppercase() }
                        val isEgg = itemId.matches(Regex("^egg_(common|uncommon|rare|epic|legendary)$"))
                        val isChest = itemId.matches(Regex("^chest_(common|uncommon|rare|epic|legendary)$"))
                        val isBooster = itemId == "hatching_booster"
                        val isPetConsumable = itemId != "mystery_box" && itemId != "frame_starlight" && !isEgg && !isChest && !isBooster
                        val shownQty = if (isVerifiedGod) "∞" else "x$qty"
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("$label  ($shownQty)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        catalogItem?.description ?: "Collected academy treasure.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (itemId == "mystery_box") {
                                    RpgButton(text = "Open", onClick = onOpenMysteryChest, testTag = "vault_open_chest")
                                } else if (isChest) {
                                    RpgButton(
                                        text = "Open Chest",
                                        icon = Icons.Filled.CardGiftcard,
                                        containerColor = MutedGold,
                                        onClick = { openingChestId = itemId; onOpenRarityChest(itemId) },
                                        enabled = isVerifiedGod || qty > 0L,
                                        testTag = "vault_open_$itemId"
                                    )
                                } else if (isEgg) {
                                    RpgButton(
                                        text = "Place in Nest",
                                        icon = Icons.Filled.AutoAwesome,
                                        onClick = { onBeginEggHatch(itemId) },
                                        enabled = isVerifiedGod || qty > 0L,
                                        testTag = "vault_incubate_$itemId"
                                    )
                                } else if (isBooster) {
                                    RpgButton(
                                        text = "Apply Booster",
                                        icon = Icons.Filled.Bolt,
                                        onClick = onUseHatchingBooster,
                                        enabled = user.activeHatchEggId.isNotBlank() && (isVerifiedGod || qty > 0L),
                                        testTag = "vault_use_hatching_booster"
                                    )
                                } else if (isPetConsumable) {
                                    RpgButton(
                                        text = "Use on Pet",
                                        enabled = activePet != null,
                                        onClick = { onUseVaultItemOnPet(itemId) },
                                        testTag = "vault_use_$itemId"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    openingChestId?.let { chestId ->
        val rarityKey = chestId.substringAfter("chest_", "").substringBefore("_").uppercase()
        val chestRarity = PetRarity.values().firstOrNull { it.name == rarityKey } ?: PetRarity.COMMON
        Dialog(onDismissRequest = { openingChestId = null }) {
            RpgCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color(0xFF211936),
                borderColor = chestRarity.color
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("TREASURE UNSEALED", style = MaterialTheme.typography.labelLarge, color = MutedGold, fontWeight = FontWeight.Black)
                    Text("A magical chest is opening…", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(176.dp).background(
                                Brush.radialGradient(listOf(chestRarity.color.copy(alpha = 0.48f), Color.Transparent)),
                                RoundedCornerShape(100)
                            )
                        )
                        ChestOpeningIllustration(
                            rarity = chestRarity,
                            openProgress = chestReveal,
                            modifier = Modifier.size(172.dp).graphicsLayer {
                                val bounce = kotlin.math.sin(chestReveal * Math.PI).toFloat()
                                scaleX = 0.88f + bounce * 0.10f
                                scaleY = 0.88f + bounce * 0.10f
                            }
                        )
                    }
                    LinearProgressIndicator(
                        progress = chestReveal.coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth(0.82f),
                        color = chestRarity.color,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )
                    Text("Your reward will appear in the Treasure Vault.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                    TextButton(onClick = { openingChestId = null }) { Text("Close", color = MutedGold) }
                }
            }
        }
    }

}


@Composable
private fun StorePromiseChip(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MutedGold.copy(alpha = 0.30f))
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
