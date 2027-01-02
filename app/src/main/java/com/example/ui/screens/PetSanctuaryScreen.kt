package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PetSanctuaryScreen(
    user: UserAccount,
    pets: List<OwnedPet>,
    config: AppConfig,
    isVerifiedGod: Boolean,
    onTapEgg: () -> Unit,
    onHatchEgg: (speciesId: Int, nickname: String, overrideReady: Boolean) -> Unit,
    onHatchPurchasedEgg: (nickname: String) -> Unit,
    onUseHatchingBooster: () -> Unit,
    onSwitchPet: (OwnedPet) -> Unit,
    onRenamePet: (OwnedPet, String) -> Unit,
    onUseConsumable: (OwnedPet, String) -> Unit
) {
    if (!isVerifiedGod && user.roleEnum() != UserRole.STUDENT) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Pet ownership is reserved for Students and God.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }
    val activePet = pets.firstOrNull { it.activeCompanion } ?: pets.firstOrNull()
    val purchasedEggIncubating = user.activeHatchEggId.isNotBlank()
    val initialEggIncubating = !user.eggHatched
    val isIncubating = purchasedEggIncubating || initialEggIncubating
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val boosterCount = if (purchasedEggIncubating) user.activeHatchBoosters.coerceIn(0L, 4L) else 0L
    val requiredTaps = if (purchasedEggIncubating) maxOf(60L, 140L - boosterCount * 20L) else 140L
    val hatchTapCount = if (purchasedEggIncubating) user.activeHatchTapCount else user.eggTapCount
    val hatchTapsToday = if (purchasedEggIncubating) {
        if (user.activeHatchTapDay == todayIso) user.activeHatchDailyTapCount.toInt() else 0
    } else {
        if (user.lastEggTapDay == todayIso) user.dailyEggTapCount.toInt() else 0
    }
    val hatchReady = hatchTapCount >= requiredTaps
    val canTapEgg = !hatchReady && (isVerifiedGod || hatchTapsToday < 20)
    val hatchProgress = (hatchTapCount.toFloat() / requiredTaps.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val hatchRarity = if (purchasedEggIncubating) PetRarity.fromRaw(user.activeHatchRarity) else PetRarity.COMMON
    val hatchSpecies = user.activeHatchCreatureId.takeIf { purchasedEggIncubating && it in 1L..CreatureCatalog.TOTAL_CREATURES.toLong() }
        ?.let { CreatureCatalog.getById(it.toInt()) }
    var reaction by remember { mutableStateOf(PetReaction.IDLE) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var nicknameDraft by remember { mutableStateOf("") }
    var newlyHatchedPet by remember { mutableStateOf<OwnedPet?>(null) }
    var revealAnimationReady by remember { mutableStateOf(false) }
    var knownPetIds by remember { mutableStateOf(pets.map { it.id }.toSet()) }
    var hasInitializedPetSnapshot by remember { mutableStateOf(pets.isNotEmpty()) }
    val reducedMotion = LocalReducedMotion.current
    val revealScale by animateFloatAsState(
        targetValue = if (revealAnimationReady || reducedMotion) 1f else 0.86f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "hatch_reveal_scale"
    )

    LaunchedEffect(pets.map { it.id }) {
        val currentIds = pets.map { it.id }.toSet()
        // The first non-empty snapshot may be Firestore's initial load, not a hatch.
        // Establish a baseline before watching for genuinely newly-created companions.
        if (!hasInitializedPetSnapshot) {
            knownPetIds = currentIds
            hasInitializedPetSnapshot = true
            return@LaunchedEffect
        }
        val newPet = pets.firstOrNull { it.id !in knownPetIds && it.giftOrigin != "GOD" && it.id.isNotBlank() }
        knownPetIds = currentIds
        if (newPet != null) {
            newlyHatchedPet = newPet
            revealAnimationReady = false
            if (!reducedMotion) {
                delay(70)
                revealAnimationReady = true
            } else {
                revealAnimationReady = true
            }
        }
    }

    LaunchedEffect(reaction) {
        if (reaction != PetReaction.IDLE) {
            delay(900)
            reaction = PetReaction.IDLE
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Sanctuary 2D Environment Stage
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.8.dp, MutedGold.copy(alpha = 0.82f), RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_sanctuary_meadow),
                    contentDescription = "Pet Sanctuary Meadow",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x220B1020),
                                    Color(0x110B1020),
                                    Color(0x660B1020)
                                )
                            )
                        )
                )

                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    shape = RoundedCornerShape(50),
                    color = Color(0xD9211A3A),
                    border = BorderStroke(1.dp, Color(0xFFB9F3D0).copy(alpha = 0.72f))
                ) {
                    Text(
                        "✦  LIVING HABITAT",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD5FFE1),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                    shape = RoundedCornerShape(50),
                    color = Color(0xD9211A3A),
                    border = BorderStroke(1.dp, MutedGold.copy(alpha = 0.72f))
                ) {
                    Text(
                        if (isIncubating) "NEST • INCUBATION" else "SANCTUARY • COMPANION GROVE",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (isIncubating || activePet == null) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isIncubating) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xEEFAF6FF),
                                border = BorderStroke(1.dp, hatchRarity.color.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    if (purchasedEggIncubating) "${hatchRarity.label} Creature Egg • Nest Incubation" else "Academy Starter Egg • Nest Incubation",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF231D36),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            if (hatchSpecies != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    MonsterIllustration(
                                        species = hatchSpecies,
                                        isSilhouette = true,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Text("A creature stirs inside...", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${hatchSpecies.primaryElement().symbol} ${hatchSpecies.primaryElement().label} resonance • ${hatchSpecies.category.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }
                            if (purchasedEggIncubating) {
                                EggRarityIllustration(
                                    rarity = hatchRarity,
                                    modifier = Modifier.size(132.dp).clickable(enabled = canTapEgg) { onTapEgg() }.testTag("egg_tap_target"),
                                    element = hatchSpecies?.primaryElement(),
                                    species = hatchSpecies
                                )
                            } else {
                                MagicalEggIllustration(
                                    progressFraction = hatchProgress,
                                    wobble = true,
                                    modifier = Modifier.size(132.dp).clickable(enabled = canTapEgg) { onTapEgg() }.testTag("egg_tap_target")
                                )
                            }
                            BirdNestIllustration(modifier = Modifier.size(width = 178.dp, height = 48.dp))
                            Surface(shape = RoundedCornerShape(50), color = Color(0xEEFAF6FF)) {
                                Text(
                                    if (hatchReady) "Ready to Hatch! ($hatchTapCount/$requiredTaps)"
                                    else if (!canTapEgg) "Today's Limit Reached (20/20)"
                                    else "Tap Egg to Warm • $hatchTapCount/$requiredTaps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF231D36),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            MessengerAnimalIllustration(MessengerAnimal.BABY_DRAGON, sizeDp = 58.dp)
                            Text("Your nest is waiting", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Visit the Creature Chest Market to bring home an egg.", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                } else {
                    val species = CreatureCatalog.getById(activePet.creatureId.toInt())
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Color(0xEEFAF6FF), shape = RoundedCornerShape(50)) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(activePet.nickname, style = MaterialTheme.typography.titleSmall, color = Color(0xFF231D36))
                                    Spacer(Modifier.width(6.dp))
                                    StarRatingRow(activePet.stars.toInt())
                                }
                            }
                            RarityBadge(activePet.rarityEnum())
                        }

                        MonsterIllustration(
                            species = species,
                            stage = activePet.stageEnum(),
                            stars = activePet.stars.toInt(),
                            condition = activePet.conditionEnum(),
                            reaction = reaction,
                            hasAccessory = activePet.accessoryId.isNotBlank(),
                            modifier = Modifier
                                .size(165.dp)
                                .clickable { reaction = PetReaction.HAPPY }
                                .testTag("active_pet_canvas")
                        )

                        if (reaction != PetReaction.IDLE) {
                            Surface(
                                color = Color(0xFFFDF7FF),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color(0xFFD8B7F2))
                            ) {
                                Text(
                                    when (reaction) {
                                        PetReaction.HAPPY -> "${activePet.nickname} is happy to see you! ✨"
                                        PetReaction.HEAL -> "${activePet.nickname} feels better! 💚"
                                        PetReaction.LEVEL_UP -> "${activePet.nickname} is growing stronger! ⭐"
                                        PetReaction.IDLE -> ""
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF39264D),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }

                        Surface(color = Color(0xEEFAF6FF), shape = RoundedCornerShape(50)) {
                            Text(
                                "${species.stageDisplayName(activePet.stageEnum())} • ${activePet.stageEnum().label} Stage • ${activePet.conditionEnum().label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = activePet.conditionEnum().color,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (activePet != null) {
            item {
                val previewSpecies = CreatureCatalog.getById(activePet.creatureId.toInt())
                RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = MutedGold.copy(alpha = 0.72f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("3D COMPANION STUDIO", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Live Filament rendering • physically based materials • studio image lighting",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilamentCreaturePreview(species = previewSpecies)
                        Text(
                            "This is the first real-time 3D preview. The illustrated companion above remains the main pet artwork while custom animated GLB creatures are prepared.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Egg Hatching Controls (Tapping Only: 20/day, 140 total) OR Active Pet Stats & Care
        if (isIncubating) {
            item {
                RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = hatchRarity.color) {
                    Text(
                        if (purchasedEggIncubating) "Creature Egg Incubation" else "Academy Starter Egg",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(9.dp))
                    StatMeterBar(
                        "Hatch Taps ($requiredTaps required)",
                        hatchTapCount.toInt().coerceAtMost(requiredTaps.toInt()),
                        requiredTaps.toInt(),
                        hatchRarity.color
                    )
                    Spacer(Modifier.height(8.dp))
                    StatMeterBar("Today's Taps (20 maximum)", hatchTapsToday.coerceAtMost(20), 20, RoseQuartz)
                    if (purchasedEggIncubating) {
                        Text("Nestkeeper boosters: $boosterCount / 4 • Each removes 20 taps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        hatchSpecies?.let { species ->
                            Text(
                                "Egg shell details: ${species.primaryElement().label} resonance • ${species.category.label}. The creature's identity stays hidden until hatching.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text("Active Tap Days: ${user.eggTapDays}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(12.dp))

                    RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = MutedGold) {
                        Text("A New Companion Awaits", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (purchasedEggIncubating)
                                "Your egg is resting in its bird nest. Keep tapping to warm the shell. Its elemental markings hint at the creature inside, but the full reveal waits until the hatch."
                            else
                                "Warm your academy starter egg with daily taps. When it reaches the target, the creature is revealed in a hatch celebration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nicknameDraft,
                        onValueChange = { nicknameDraft = it },
                        label = { Text("Companion Nickname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RpgButton(
                            text = when {
                                hatchReady -> "Ready ($hatchTapCount/$requiredTaps)"
                                !canTapEgg -> "20/20 Today"
                                else -> "Tap Egg ($hatchTapsToday/20)"
                            },
                            icon = Icons.Filled.TouchApp,
                            enabled = canTapEgg,
                            onClick = onTapEgg,
                            modifier = Modifier.weight(1f),
                            testTag = "tap_egg_button"
                        )
                        RpgButton(
                            text = "Hatch Egg",
                            icon = Icons.Filled.AutoAwesome,
                            enabled = if (purchasedEggIncubating) hatchReady else (hatchReady || isVerifiedGod),
                            onClick = {
                                if (purchasedEggIncubating) onHatchPurchasedEgg(nicknameDraft)
                                else onHatchEgg(0, nicknameDraft, isVerifiedGod)
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = ForestSage,
                            testTag = "hatch_egg_button"
                        )
                    }
                    if (purchasedEggIncubating) {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Nestkeeper's Booster", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("Remove 20 taps • maximum four per egg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            RpgButton(
                                text = if (boosterCount >= 4L) "Max Boosters" else "Use Booster",
                                icon = Icons.Filled.Bolt,
                                enabled = boosterCount < 4L && (isVerifiedGod || user.itemCount("hatching_booster") > 0L),
                                onClick = onUseHatchingBooster,
                                containerColor = MutedGold,
                                testTag = "use_hatching_booster"
                            )
                        }
                    } else if (!hatchReady && !isVerifiedGod) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap your Magical Egg up to 20 times per day. At 140 taps, your starter companion is ready to hatch!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (activePet == null) {
            item {
                EmptyStateRpg(
                    animal = MessengerAnimal.BABY_DRAGON,
                    title = "Your Nest Is Empty",
                    subtitle = "Visit the Creature Chest Market, open a rarity chest, and place its egg in the sanctuary nest."
                )
            }
        } else {
            item {
                val nextStageXp = when (activePet.stageEnum()) {
                    PetStage.BABY -> config.babyToTeenXp.toInt()
                    PetStage.TEEN -> config.teenToAdultXp.toInt()
                    PetStage.ADULT -> 600
                }
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${activePet.nickname} (${activePet.speciesName})", style = MaterialTheme.typography.titleLarge)
                            Text("Ability: ${activePet.abilityName} • Power ${activePet.power} • Def ${activePet.defence}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            nicknameDraft = activePet.nickname
                            showRenameDialog = true
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename pet", modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    StatMeterBar("Health (${activePet.conditionEnum().label})", activePet.hp.toInt(), 100, activePet.conditionEnum().color)
                    Spacer(Modifier.height(8.dp))
                    StatMeterBar("Energy", activePet.energy.toInt(), 100, ArcaneBlue)
                    Spacer(Modifier.height(8.dp))
                    StatMeterBar("Evolution XP (${activePet.stageEnum().label})", activePet.xp.toInt(), nextStageXp, MutedGold)

                    if (activePet.conditionEnum() == PetCondition.ZOMBIE) {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = ConditionZombie.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                            Text(
                                "Zombie Condition! Recovery steps: 1) Obtain Antidote, 2) Physical Book Issuance, 3) Verified Reading Session, 4) Consume Antidote to restore 50 HP.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Quick Feed & Potions (From Treasure Vault)", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    val quickSupplies = listOf(
                        "food_normal" to "Biscuits (+10 HP)",
                        "food_premium" to "Honey Feast (+20 HP)",
                        "potion_healing" to "Heal Potion (+30 HP)",
                        "potion_energy" to "Energy Tonic (+40)",
                        "potion_growth" to "Growth (+60 XP)",
                        "potion_power" to "Power (+4)",
                        "antidote_elixir" to "Antidote"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickSupplies) { (itemId, label) ->
                            val qty = user.itemCount(itemId)
                            FilledTonalButton(
                                onClick = {
                                    reaction = if (itemId.contains("growth")) PetReaction.LEVEL_UP else PetReaction.HEAL
                                    onUseConsumable(activePet, itemId)
                                },
                                enabled = qty > 0L,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("$label ($qty)")
                            }
                        }
                    }
                }
            }

            // My Pets Storage & Switching (Preserves all owned pets; extra pets come strictly from God gifts)
            item {
                RpgCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("My Pets (${pets.size})", style = MaterialTheme.typography.titleLarge)
                        Text("Only God can gift additional pets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    pets.forEach { pet ->
                        val sp = CreatureCatalog.getById(pet.creatureId.toInt())
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = if (pet.activeCompanion) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.2.dp, if (pet.activeCompanion) MaterialTheme.colorScheme.primary else Color.Transparent)
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                MonsterIllustration(sp, pet.stageEnum(), pet.stars.toInt(), pet.conditionEnum(), modifier = Modifier.size(56.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(pet.nickname, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        RarityBadge(pet.rarityEnum())
                                    }
                                    StarRatingRow(pet.stars.toInt())
                                    Text("${pet.stageEnum().label} • HP ${pet.hp}/100 • PWR ${pet.power}", style = MaterialTheme.typography.labelSmall)
                                    if (pet.giftOrigin == "GOD") {
                                        Text("Special Gift from God", style = MaterialTheme.typography.labelSmall, color = MutedGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (pet.activeCompanion) {
                                    AssistChip(onClick = {}, label = { Text("Active") })
                                } else {
                                    Button(onClick = { onSwitchPet(pet) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Set Active")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    
if (newlyHatchedPet != null) {
    val revealPet = newlyHatchedPet!!
    val revealSpecies = CreatureCatalog.getById(revealPet.creatureId.toInt())
    Dialog(onDismissRequest = { newlyHatchedPet = null }) {
        RpgCard(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = revealScale
                    scaleY = revealScale
                },
            borderColor = revealPet.rarityEnum().color,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = revealPet.rarityEnum().color,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    "A NEW COMPANION!",
                    style = MaterialTheme.typography.labelLarge,
                    color = revealPet.rarityEnum().color,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    revealPet.nickname.ifBlank { revealPet.speciesName },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                MonsterIllustration(
                    species = revealSpecies,
                    stage = revealPet.stageEnum(),
                    stars = revealPet.stars.toInt(),
                    condition = revealPet.conditionEnum(),
                    reaction = PetReaction.HAPPY,
                    hasAccessory = revealPet.accessoryId.isNotBlank(),
                    modifier = Modifier.size(190.dp)
                )
                RarityBadge(revealPet.rarityEnum())
                Text(
                    revealPet.speciesName.ifBlank { revealSpecies.stageDisplayName(revealPet.stageEnum()) },
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = revealPet.rarityEnum().color.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, revealPet.rarityEnum().color.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("COMPANION STATS", style = MaterialTheme.typography.labelSmall, color = revealPet.rarityEnum().color, fontWeight = FontWeight.Bold)
                        Text("HP ${revealPet.hp}/100   •   Power ${revealPet.power}   •   Defence ${revealPet.defence}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Ability: ${revealPet.abilityName}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(
                    "Your academy adventure just found a new friend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RpgButton(
                    text = "Meet My Companion",
                    icon = Icons.Filled.Favorite,
                    onClick = { newlyHatchedPet = null },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = revealPet.rarityEnum().color,
                    testTag = "dismiss_hatch_reveal"
                )
            }
        }
    }
}

if (showRenameDialog && activePet != null) {
    AlertDialog(
        onDismissRequest = {
            showRenameDialog = false
        },
        title = {
            Text("Rename ${activePet.nickname}")
        },
        text = {
            OutlinedTextField(
                value = nicknameDraft,
                onValueChange = { nicknameDraft = it },
                label = { Text("New Nickname") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                enabled = nicknameDraft.trim().isNotEmpty(),
                onClick = {
                    onRenamePet(activePet, nicknameDraft.trim())
                    showRenameDialog = false
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    showRenameDialog = false
                }
            ) {
                Text("Cancel")
            }
        }
    )
}
}
