package com.example.ui.screens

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

@Composable
fun PetArenaScreen(
    user: UserAccount,
    activePet: OwnedPet?,
    academyProfiles: List<AcademyProfile>,
    matches: List<SparringMatch>,
    config: AppConfig,
    onSendChallenge: (AcademyProfile) -> Unit,
    onRespondInvite: (SparringMatch, Boolean) -> Unit,
    onPerformMove: (SparringMatch, Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Matches & Battle, 1 = Challengers, 2 = Rankings
    val opponents = remember(academyProfiles, user.authUid) {
        academyProfiles.filter { it.authUid != user.authUid && it.approvalStatus == ApprovalStatus.APPROVED.name }
    }
    val rankedProfiles = remember(academyProfiles) {
        academyProfiles.filter { it.approvalStatus == ApprovalStatus.APPROVED.name }.sortedByDescending { it.sparringRating }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RpgCard(containerColor = BlushPink.copy(alpha = 0.45f), borderColor = RoseQuartz) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Friendly Battle Arena", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Temporary battle HP only — real pet health stays safe! Wins: ${user.sparringWins} • Rating: ${user.sparringRating}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Filled.SportsKabaddi, contentDescription = null, tint = RoseQuartz, modifier = Modifier.size(32.dp))
                }
            }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Matches (${matches.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Opponents") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Rankings") })
            }
        }

        when (selectedTab) {
            0 -> {
                if (matches.isEmpty()) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.FOX,
                            title = "No Active Sparring Matches",
                            subtitle = "Switch to Opponents to challenge another scholar's companion!"
                        )
                    }
                } else {
                    items(matches, key = { it.id }) { match ->
                        val chalSp = CreatureCatalog.getById(match.challengerCreatureId.toInt().coerceAtLeast(1))
                        val oppSp = CreatureCatalog.getById(match.opponentCreatureId.toInt().coerceAtLeast(1))
                        val isOpponent = user.authUid == match.opponentUid
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${match.challengerPetName} vs ${match.opponentPetName}", style = MaterialTheme.typography.titleMedium)
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(match.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    MonsterIllustration(chalSp, stage = PetStage.fromRaw(match.challengerStage), stars = match.challengerStars.toInt(), modifier = Modifier.size(72.dp))
                                    Text(match.challengerPetName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    StatMeterBar("HP", match.challengerHp.toInt(), match.challengerMaxHp.toInt(), ConditionActive)
                                }
                                Text("VS", style = MaterialTheme.typography.titleLarge, color = RoseQuartz, modifier = Modifier.padding(horizontal = 8.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    MonsterIllustration(oppSp, stage = PetStage.fromRaw(match.opponentStage), stars = match.opponentStars.toInt(), modifier = Modifier.size(72.dp))
                                    Text(match.opponentPetName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    StatMeterBar("HP", match.opponentHp.toInt(), match.opponentMaxHp.toInt(), ArcaneBlue)
                                }
                            }
                            if (match.battleLog.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(10.dp)) {
                                        match.battleLog.takeLast(3).forEach { line ->
                                            Text("• $line", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (match.status == "INVITED" && isOpponent) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RpgButton(text = "Accept", onClick = { onRespondInvite(match, true) }, modifier = Modifier.weight(1f), testTag = "accept_spar_${match.id}")
                                    OutlinedButton(onClick = { onRespondInvite(match, false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text("Decline")
                                    }
                                }
                            } else if (match.status == "ACTIVE" && !isOpponent) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RpgButton(
                                        text = "Basic Strike",
                                        icon = Icons.Filled.Bolt,
                                        onClick = { onPerformMove(match, false) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "spar_basic_${match.id}"
                                    )
                                    RpgButton(
                                        text = "Special Move",
                                        icon = Icons.Filled.AutoAwesome,
                                        containerColor = RoseQuartz,
                                        onClick = { onPerformMove(match, true) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "spar_special_${match.id}"
                                    )
                                }
                            } else if (match.status == "INVITED") {
                                Text(
                                    "Challenge sent — waiting for ${match.opponentName} to accept.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (match.status == "ACTIVE" && isOpponent) {
                                Text(
                                    "Battle is active. The challenger takes the next turn; your pet's health is protected outside this friendly match.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (match.status == "FINISHED") {
                                val won = match.winnerUid == user.authUid
                                Text(
                                    if (won) "Victory! +45 Silver, +5 Gold & +35 Pet XP" else "Good effort! +15 Silver & +15 Pet XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (won) ConditionActive else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                if (activePet == null) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.BABY_DRAGON,
                            title = "Hatch Your Companion First",
                            subtitle = "Visit the Pet Sanctuary to hatch your Magical Monster Egg before entering sparring."
                        )
                    }
                } else if (opponents.isEmpty()) {
                    item {
                        EmptyStateRpg(
                            animal = MessengerAnimal.OWL,
                            title = "No Other Approved Scholars Yet",
                            subtitle = "As more classmates join and receive Librarian approval, they will appear here for friendly sparring."
                        )
                    }
                } else {
                    items(opponents, key = { it.authUid }) { opp ->
                        RpgCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    val sp = CreatureCatalog.getById(opp.activeCreatureId.toInt().coerceAtLeast(1))
                                    MonsterIllustration(sp, stage = PetStage.fromRaw(opp.activePetStage), stars = opp.activePetStars.toInt(), modifier = Modifier.size(54.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(opp.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("${opp.activePetName.ifBlank { "Companion" }} • PWR ${opp.activePetPower} • Rating ${opp.sparringRating}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                RpgButton(
                                    text = "Challenge",
                                    onClick = { onSendChallenge(opp) },
                                    enabled = user.dailySparCount < config.dailySparLimit || user.lastSparDay.isBlank(),
                                    testTag = "challenge_${opp.appUid}"
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                items(rankedProfiles.take(30), key = { it.authUid }) { profile ->
                    RpgCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(profile.displayName, style = MaterialTheme.typography.titleSmall)
                                HouseCrestBadge(profile.houseId)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Rating ${profile.sparringRating}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text("${profile.sparringWins} Wins", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DungeonWorldScreen(
    user: UserAccount,
    activePet: OwnedPet?,
    rooms: List<DungeonRoom>,
    onCreateRoom: (DungeonRealm, BossMonster, String) -> Unit,
    onJoinRoom: (DungeonRoom) -> Unit,
    onStrikeBoss: (DungeonRoom, String) -> Unit,
    onClaimLoot: (DungeonRoom) -> Unit
) {
    var selectedRealm by remember { mutableStateOf(DungeonRealm.ENCHANTED_FOREST) }
    var selectedBoss by remember { mutableStateOf(BossCatalog.forRealm(DungeonRealm.ENCHANTED_FOREST).first()) }
    var difficulty by remember { mutableStateOf("Normal") }
    val activeSpecies = activePet?.let {
        CreatureCatalog.getById(it.creatureId.toInt().coerceIn(1, CreatureCatalog.TOTAL_CREATURES))
    }
    val abilityKit = activeSpecies?.abilityKit().orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_dungeon_realm),
                    contentDescription = "Bibliotica boss realm gate",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(selectedRealm.bgTop.copy(alpha = 0.34f), selectedRealm.bgBottom.copy(alpha = 0.93f))
                        )
                    )
                )
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("THE GRAND BOSS EXPEDITION", style = MaterialTheme.typography.labelSmall, color = selectedRealm.accent, fontWeight = FontWeight.ExtraBold)
                    Text(selectedRealm.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        "${selectedRealm.subtitle} • ${BossCatalog.BOSSES_PER_REALM} unique guardians in this realm",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        item {
            RpgCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("The Boss Compendium", style = MaterialTheme.typography.titleLarge)
                        Text("160 original encounters • 20 bosses in each of 8 realms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = MutedGold.copy(alpha = 0.18f), border = BorderStroke(1.dp, MutedGold.copy(alpha = 0.6f))) {
                        Text("160", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = MutedGold, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        item {
            Text("Choose Your Realm", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                DungeonRealm.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { realm ->
                            val picked = selectedRealm == realm
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 56.dp).clickable {
                                    selectedRealm = realm
                                    selectedBoss = BossCatalog.forRealm(realm).first()
                                },
                                shape = RoundedCornerShape(15.dp),
                                color = if (picked) realm.bgTop else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, if (picked) realm.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(realm.title, style = MaterialTheme.typography.labelMedium, color = if (picked) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                    Text(realm.subtitle, style = MaterialTheme.typography.labelSmall, color = if (picked) realm.accent else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Select a Guardian", style = MaterialTheme.typography.titleMedium)
            Text("Every guardian has its own element, weakness, combat stats and signature attack.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                items(BossCatalog.forRealm(selectedRealm), key = { it.id }) { boss ->
                    val chosen = selectedBoss.id == boss.id
                    Surface(
                        modifier = Modifier.width(158.dp).clickable { selectedBoss = boss },
                        shape = RoundedCornerShape(18.dp),
                        color = if (chosen) boss.element.color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) boss.element.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        tonalElevation = if (chosen) 5.dp else 1.dp
                    ) {
                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BossMonsterIllustration(boss, sizeDp = 86.dp)
                            Text(boss.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(boss.tier.label, style = MaterialTheme.typography.labelSmall, color = boss.tier.let { if (it == BossTier.SOVEREIGN) MutedGold else boss.element.color }, maxLines = 1)
                            Text("${boss.element.symbol} ${boss.element.label}", style = MaterialTheme.typography.labelSmall, color = boss.element.color)
                        }
                    }
                }
            }
        }

        item {
            RpgCard(modifier = Modifier.fillMaxWidth(), borderColor = selectedBoss.element.color) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BossMonsterIllustration(selectedBoss, sizeDp = 112.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(selectedBoss.title, style = MaterialTheme.typography.labelSmall, color = selectedBoss.element.color, fontWeight = FontWeight.ExtraBold)
                        Text(selectedBoss.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                        Text("${selectedBoss.element.symbol} ${selectedBoss.element.label}${selectedBoss.secondaryElement?.let { " + " + it.label } ?: ""}", style = MaterialTheme.typography.labelMedium)
                        Text("Weakness: ${selectedBoss.weakness.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("HP ${selectedBoss.baseHp} • ATK ${selectedBoss.baseAttack} • DEF ${selectedBoss.baseDefence}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(selectedBoss.description, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(7.dp))
                Text("Signature: ${selectedBoss.signatureAbility}", style = MaterialTheme.typography.labelMedium, color = selectedBoss.element.color, fontWeight = FontWeight.Bold)
                Text(selectedBoss.attacks.joinToString("  •  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Text("Encounter Difficulty", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Normal", "Heroic", "Mythic").forEach { diff ->
                        FilterChip(selected = difficulty == diff, onClick = { difficulty = diff }, label = { Text(diff) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                RpgButton(
                    text = if (activePet == null) "Hatch a Companion to Enter" else "Challenge ${selectedBoss.name}",
                    icon = Icons.Filled.Explore,
                    enabled = activePet != null,
                    onClick = { onCreateRoom(selectedRealm, selectedBoss, difficulty) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "create_dungeon_room_button"
                )
            }
        }

        item {
            Text("Active Expeditions (${rooms.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (rooms.isEmpty()) {
            item {
                EmptyStateRpg(
                    animal = MessengerAnimal.BABY_DRAGON,
                    title = "No Active Expeditions",
                    subtitle = "Choose one of the 160 guardians above and open a 2-4 scholar co-op encounter."
                )
            }
        } else {
            items(rooms, key = { it.id }) { room ->
                val realm = DungeonRealm.fromRaw(room.dungeonId)
                val bossType = MonsterType.fromRaw(room.monsterType)
                val roomBoss = BossCatalog.getById(room.bossId)
                val isMember = user.authUid in room.memberUids
                val claimed = user.authUid in room.rewardClaimedUids

                RpgCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = realm.bgBottom.copy(alpha = 0.94f),
                    borderColor = roomBoss?.element?.color ?: realm.accent
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${room.dungeonName} (${room.difficulty})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Boss: ${room.monsterName}${roomBoss?.let { " • ${it.title}" } ?: ""}", style = MaterialTheme.typography.labelSmall, color = roomBoss?.element?.color ?: realm.accent)
                        }
                        Surface(shape = RoundedCornerShape(50), color = realm.accent.copy(alpha = 0.25f)) {
                            Text("${room.memberUids.size}/4 Party", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (roomBoss != null) BossMonsterIllustration(roomBoss, sizeDp = 96.dp)
                        else DungeonMonsterIllustration(bossType, sizeDp = 76.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatMeterBar("Boss HP", room.monsterHp.toInt(), room.monsterMaxHp.toInt(), RoseQuartz)
                            Text("Phase: ${room.bossPhase.replace('_', ' ')}", style = MaterialTheme.typography.labelSmall, color = realm.accent)
                            Text("Element: ${roomBoss?.element?.label ?: room.bossElement.ifBlank { "Legacy" }}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                            Text(room.partyMembers.joinToString(", "), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    room.battleLog.lastOrNull()?.let { latestEntry ->
                        Spacer(Modifier.height(6.dp))
                        Text(latestEntry, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    }
                    Spacer(Modifier.height(10.dp))
                    if (!isMember) {
                        if (room.status == "WAITING") {
                            RpgButton(
                                text = "Join Expedition",
                                enabled = activePet != null && room.memberUids.size < 4,
                                onClick = { onJoinRoom(room) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "join_dungeon_${room.id}"
                            )
                        } else {
                            Text(
                                if (room.status == "VICTORY") "Expedition cleared — only party members can claim its treasure."
                                else "Expedition already in battle — new members cannot join.",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    } else if (room.status == "VICTORY") {
                        RpgButton(
                            text = if (claimed) "Loot Claimed" else "Claim Victory Treasure",
                            enabled = !claimed,
                            containerColor = MutedGold,
                            onClick = { onClaimLoot(room) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "claim_dungeon_${room.id}"
                        )
                    } else {
                        Text("Choose a companion skill. Element advantages increase damage; weaknesses reduce it.", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.82f))
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RpgButton(
                                text = "Basic",
                                icon = Icons.Filled.Bolt,
                                onClick = { onStrikeBoss(room, "basic") },
                                modifier = Modifier.weight(0.85f),
                                testTag = "strike_dungeon_${room.id}"
                            )
                            RpgButton(
                                text = abilityKit.firstOrNull { it.id == "elemental" }?.name ?: "Element",
                                icon = Icons.Filled.AutoAwesome,
                                containerColor = roomBoss?.element?.color ?: RoseQuartz,
                                onClick = { onStrikeBoss(room, "elemental") },
                                modifier = Modifier.weight(1.25f),
                                testTag = "elemental_dungeon_${room.id}"
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RpgButton(
                                text = abilityKit.firstOrNull { it.id == "technique" }?.name ?: "Technique",
                                icon = Icons.Filled.Shield,
                                containerColor = ArcaneBlue,
                                onClick = { onStrikeBoss(room, "technique") },
                                modifier = Modifier.weight(1f)
                            )
                            RpgButton(
                                text = abilityKit.firstOrNull { it.id == "ultimate" }?.name ?: "Ultimate",
                                icon = Icons.Filled.Whatshot,
                                containerColor = MutedGold,
                                onClick = { onStrikeBoss(room, "ultimate") },
                                modifier = Modifier.weight(1f),
                                testTag = "ultimate_dungeon_${room.id}"
                            )
                        }
                    }
                }
            }
        }
    }
}
