package com.example.data

import com.example.model.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class BiblioticaArenaAndGodRepo(private val base: BiblioticaRepository) {
    private val db = base.db

    private fun canUseGame(user: UserAccount): Boolean =
        base.isVerifiedGodSession() || user.roleEnum() == UserRole.STUDENT

    private fun longMap(snapshot: DocumentSnapshot, field: String): MutableMap<String, Long> {
        val raw = snapshot.get(field) as? Map<*, *> ?: emptyMap<Any, Any>()
        return raw.entries.mapNotNull { (key, value) ->
            val k = key as? String ?: return@mapNotNull null
            val v = (value as? Number)?.toLong() ?: return@mapNotNull null
            k to v
        }.toMap().toMutableMap()
    }

    // --- DAILY LOGIN REWARDS ---
    suspend fun claimDailyLoginReward(user: UserAccount): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Game rewards are available only to Students and God."))

        val uid = base.requireUserId()
        val today = base.todayIso()
        val userRef = db.collection("users").document(uid)
        return try {
            val summary = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Your scholar profile could not be found.")
                val lastClaim = snap.getString("lastDailyClaimDay").orEmpty()
                val godSession = base.isVerifiedGodSession()
                if (lastClaim == today && !godSession) throw IllegalStateException("Daily blessing already claimed today! Return tomorrow.")
                val previousStreak = snap.getLong("dailyStreak") ?: 0L
                val newStreak = if (lastClaim.isBlank()) 1L else {
                    // ISO yyyy-MM-dd dates: a non-consecutive claim restarts the streak.
                    val yesterday = java.time.LocalDate.parse(today).minusDays(1).toString()
                    if (lastClaim == yesterday) previousStreak + 1L else 1L
                }
                val gold = 15L + min(30L, newStreak * 3L)
                val silver = 40L + newStreak * 10L
                val gem = GemType.entries[(newStreak % GemType.entries.size).toInt()]
                val gems = longMap(snap, "gems")
                val inventory = longMap(snap, "inventory")
                val item = if (newStreak % 3L == 0L) "mystery_box" else "food_normal"
                gems[gem.name] = (gems[gem.name] ?: 0L) + 1L
                inventory[item] = (inventory[item] ?: 0L) + 1L
                if (godSession) {
                    GemType.entries.forEach { gems[it.name] = Long.MAX_VALUE }
                    listOf("food_normal", "food_premium", "potion_healing", "potion_energy", "potion_growth", "potion_power", "antidote_elixir", "mystery_box").forEach { inventory[it] = Long.MAX_VALUE }
                }
                val rewardUpdate = mutableMapOf<String, Any>(
                    "dailyStreak" to newStreak, "lastDailyClaimDay" to today,
                    "gems" to gems, "inventory" to inventory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!godSession) {
                    rewardUpdate["goldCoins"] = FieldValue.increment(gold)
                    rewardUpdate["silverCoins"] = FieldValue.increment(silver)
                }
                tx.update(userRef, rewardUpdate)
                "Day $newStreak Streak! +$gold Gold, +$silver Silver, +1 ${gem.label}, " +
                    if (item == "mystery_box") "1x Enchanted Mystery Chest" else "1x Starberry Pet Biscuits"
            }.await()
            base.sendInboxMessage(uid, MessageCategory.REWARD, "Moon Rabbit", MessengerAnimal.RABBIT,
                "Daily Blessing Claimed!", summary)
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- MAGICAL STORE & GEM EXCHANGE (NO PETS SOLD) ---
    suspend fun purchaseStoreItem(user: UserAccount, item: StoreItem): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Store access is available only to Students and God."))
        val uid = base.requireUserId()
        if (item.id.isBlank()) return Result.failure(IllegalArgumentException("Choose a valid market item."))
        val godSession = base.isVerifiedGodSession()
        val userRef = db.collection("users").document(uid)
        val storeRef = db.collection("store_items").document(item.id)

        return try {
            val receipt = db.runTransaction { tx ->
                val account = tx.get(userRef)
                val product = tx.get(storeRef)
                if (!account.exists()) throw IllegalStateException("Your scholar account could not be found.")
                if (!godSession && account.getString("role") != UserRole.STUDENT.name) {
                    throw SecurityException("Only Students can purchase market items.")
                }
                if (!product.exists()) throw IllegalStateException("This item is no longer available.")

                val effectType = product.getString("effectType").orEmpty()
                val validProduct = effectType.matches(Regex("^(EGG|CHEST)_(COMMON|UNCOMMON|RARE|EPIC|LEGENDARY)$")) ||
                    effectType == "HATCH_BOOSTER"
                if (!validProduct) {
                    throw SecurityException("The market only sells rarity chests and hatching boosters. Individual pets are never sold.")
                }
                val enabled = product.getBoolean("enabled") ?: true
                val stock = product.getLong("stock") ?: 0L
                if (!godSession && (!enabled || stock <= 0L)) {
                    throw IllegalStateException("This item is currently out of stock.")
                }

                val goldCost = product.getLong("goldCost") ?: 0L
                val silverCost = product.getLong("silverCost") ?: 0L
                val gemCost = product.getLong("gemCost") ?: 0L
                val gemType = product.getString("gemType").orEmpty()
                if (goldCost < 0L || silverCost < 0L || gemCost < 0L) {
                    throw IllegalStateException("This item has an invalid price configuration.")
                }

                val gold = account.getLong("goldCoins") ?: 0L
                val silver = account.getLong("silverCoins") ?: 0L
                val gems = longMap(account, "gems")
                val inventory = longMap(account, "inventory")
                if (!godSession && gold < goldCost) throw IllegalStateException("Need $goldCost Gold Coins.")
                if (!godSession && silver < silverCost) throw IllegalStateException("Need $silverCost Silver Coins.")
                if (!godSession && gemCost > 0L) {
                    val owned = gems[gemType] ?: 0L
                    if (gemType.isBlank() || owned < gemCost) {
                        throw IllegalStateException("You do not have enough ${GemType.fromRaw(gemType)?.label ?: "gems"}.")
                    }
                    if (owned == gemCost) gems.remove(gemType) else gems[gemType] = owned - gemCost
                }

                inventory[item.id] = if (godSession) Long.MAX_VALUE else (inventory[item.id] ?: 0L) + 1L
                tx.update(userRef, mapOf(
                    "inventory" to inventory,
                    "gems" to gems,
                    "goldCoins" to if (godSession) Long.MAX_VALUE else gold - goldCost,
                    "silverCoins" to if (godSession) Long.MAX_VALUE else silver - silverCost,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                if (!godSession) {
                    tx.update(storeRef, mapOf("stock" to stock - 1L, "updatedAt" to FieldValue.serverTimestamp()))
                }
                product.getString("name") ?: "Creature Chest"
            }.await()
            Result.success("Purchased $receipt! Open it from your Vault.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }


    suspend fun godSaveStoreItem(item: StoreItem): Result<Unit> {
        if (!base.isVerifiedGodSession()) return Result.failure(SecurityException("Only verified God can manage the store catalogue."))
        val cleanId = item.id.trim().lowercase()
        if (!cleanId.matches(Regex("^egg_(common|uncommon|rare|epic|legendary)$"))) {
            return Result.failure(IllegalArgumentException("Store products must use a valid rarity egg ID."))
        }
        val rarity = cleanId.removePrefix("egg_").uppercase()
        val cleanItem = item.copy(
            id = cleanId,
            name = item.name.trim().take(60).ifBlank { "$rarity Egg" },
            category = "Eggs",
            description = item.description.trim().take(240),
            rarity = rarity,
            goldCost = item.goldCost.coerceAtLeast(0L),
            silverCost = item.silverCost.coerceAtLeast(0L),
            gemCost = item.gemCost.coerceAtLeast(0L),
            stock = item.stock.coerceAtLeast(0L),
            effectType = "EGG_$rarity",
            effectValue = 1L
        )
        return try {
            db.collection("store_items").document(cleanId)
                .set(cleanItem.copy(updatedAt = null)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun godDeleteStoreItem(item: StoreItem): Result<Unit> {
        if (!base.isVerifiedGodSession()) return Result.failure(SecurityException("Only verified God can manage the store catalogue."))
        if (!item.id.matches(Regex("^egg_(common|uncommon|rare|epic|legendary)$"))) {
            return Result.failure(IllegalArgumentException("Only rarity egg products can be removed."))
        }
        return try {
            db.collection("store_items").document(item.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exchangeGemForCoins(user: UserAccount, gem: GemType, qty: Long = 1L): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Game currency is available only to Students and God."))
        val uid = base.requireUserId()
        if (qty <= 0L || qty > 100000L) return Result.failure(IllegalArgumentException("Choose a valid exchange quantity."))
        val godSession = base.isVerifiedGodSession()
        val goldGain = (gem.rarity.ordinal + 1L) * 12L * qty
        val silverGain = (gem.rarity.ordinal + 1L) * 35L * qty
        val ref = db.collection("users").document(uid)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Your scholar profile could not be found.")
                if (godSession) {
                    // The God Vault is inexhaustible: exchanging gems never consumes them
                    // and currencies remain saturated rather than overflowing Long.MAX_VALUE.
                    tx.update(ref, mapOf(
                        "goldCoins" to Long.MAX_VALUE,
                        "silverCoins" to Long.MAX_VALUE,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                } else {
                    val gems = longMap(snap, "gems")
                    val owned = gems[gem.name] ?: 0L
                    if (owned < qty) throw IllegalStateException("Not enough ${gem.label} to exchange.")
                    if (owned == qty) gems.remove(gem.name) else gems[gem.name] = owned - qty
                    tx.update(ref, mapOf(
                        "gems" to gems,
                        "goldCoins" to FieldValue.increment(goldGain),
                        "silverCoins" to FieldValue.increment(silverGain),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                true
            }.await()
            Result.success(
                if (godSession) "Infinite God Vault exchange: ${gem.label} preserved; Gold and Silver remain unlimited."
                else "Exchanged ${qty}x ${gem.label} for +$goldGain Gold & +$silverGain Silver!"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun openMysteryChest(user: UserAccount): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Game items are available only to Students and God."))
        val uid = base.requireUserId()
        val godSession = base.isVerifiedGodSession()
        val gem = GemType.entries.random()
        val gold = Random.nextLong(20L, 55L)
        val silver = Random.nextLong(40L, 120L)
        val potion = listOf("potion_healing", "potion_growth", "potion_energy", "food_premium").random()
        val ref = db.collection("users").document(uid)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Your scholar profile could not be found.")
                val inventory = longMap(snap, "inventory")
                val boxes = inventory["mystery_box"] ?: 0L
                if (!godSession && boxes <= 0L) throw IllegalStateException("No Enchanted Mystery Chests in your vault.")
                if (!godSession) {
                    if (boxes == 1L) inventory.remove("mystery_box") else inventory["mystery_box"] = boxes - 1L
                    inventory[potion] = (inventory[potion] ?: 0L) + 1L
                } else {
                    inventory["mystery_box"] = Long.MAX_VALUE
                    inventory[potion] = Long.MAX_VALUE
                }
                val gems = longMap(snap, "gems")
                gems[gem.name] = if (godSession) Long.MAX_VALUE else (gems[gem.name] ?: 0L) + 1L
                val updates = mutableMapOf<String, Any>(
                    "inventory" to inventory,
                    "gems" to gems,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (godSession) {
                    updates["goldCoins"] = Long.MAX_VALUE
                    updates["silverCoins"] = Long.MAX_VALUE
                } else {
                    updates["goldCoins"] = FieldValue.increment(gold)
                    updates["silverCoins"] = FieldValue.increment(silver)
                }
                tx.update(ref, updates)
                true
            }.await()
            Result.success(
                if (godSession) "Infinite God Vault chest opened! The chest, gems and supplies remain unlimited."
                else "Mystery Chest opened! Found +$gold Gold, +$silver Silver, 1x ${gem.label}, and a rare supply!"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- PET SPARRING ARENA ---
    suspend fun sendSparringChallenge(user: UserAccount, myPet: OwnedPet, opponent: AcademyProfile, dailyLimit: Long): Result<Unit> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Pet Arena is available only to Students and God."))

        val uid = base.requireUserId()
        if (opponent.authUid.isBlank() || opponent.authUid == uid) {
            return Result.failure(IllegalArgumentException("Choose another valid academy scholar."))
        }
        val today = base.todayIso()
        val todayCount = if (user.lastSparDay == today) user.dailySparCount else 0L
        if (!base.isVerifiedGodSession() && todayCount >= dailyLimit) {
            return Result.failure(IllegalStateException("Daily sparring limit reached ($dailyLimit / $dailyLimit). Rest until tomorrow!"))
        }
        val matchRef = db.collection("sparring_matches").document()
        val oppPower = max(10L, opponent.activePetPower)
        val oppDef = max(8L, opponent.activePetDefence)
        return try {
            matchRef.set(
                mapOf(
                    "challengerUid" to uid,
                    "challengerName" to user.displayName,
                    "challengerPetName" to myPet.nickname,
                    "challengerCreatureId" to myPet.creatureId,
                    "challengerStage" to myPet.stage,
                    "challengerStars" to myPet.stars,
                    "challengerPower" to myPet.power,
                    "challengerDefence" to myPet.defence,
                    "challengerHp" to 100L,
                    "challengerMaxHp" to 100L,
                    "opponentUid" to opponent.authUid,
                    "opponentName" to opponent.displayName,
                    "opponentPetName" to opponent.activePetName.ifBlank { "Academy Spirit" },
                    "opponentCreatureId" to max(1L, opponent.activeCreatureId),
                    "opponentStage" to opponent.activePetStage,
                    "opponentStars" to max(1L, opponent.activePetStars),
                    "opponentPower" to oppPower,
                    "opponentDefence" to oppDef,
                    "opponentHp" to 100L,
                    "opponentMaxHp" to 100L,
                    "memberUids" to listOf(uid, opponent.authUid),
                    "status" to "INVITED",
                    "turnUid" to uid,
                    "winnerUid" to "",
                    "battleLog" to listOf("${user.displayName}'s ${myPet.nickname} challenged ${opponent.displayName}!"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, matchRef.path)
            Result.failure(e)
        }
    }

    suspend fun respondSparringInvite(match: SparringMatch, accept: Boolean): Result<Unit> {
        val uid = base.requireUserId()
        return try {
            val matchRef = db.collection("sparring_matches").document(match.id)
            db.runTransaction { tx ->
                val snap = tx.get(matchRef)
                if (!snap.exists()) throw IllegalStateException("This invitation is no longer available.")
                val opponentUid = snap.getString("opponentUid").orEmpty()
                val challengerUid = snap.getString("challengerUid").orEmpty()
                val status = snap.getString("status").orEmpty()
                if (uid != opponentUid) throw SecurityException("You are not the invited opponent.")
                if (status != "INVITED") throw IllegalStateException("This invitation has already been answered.")
                val logs = (snap.get("battleLog") as? List<*>)?.filterIsInstance<String>().orEmpty()
                tx.update(matchRef, mapOf(
                    "status" to if (accept) "ACTIVE" else "REJECTED",
                    "turnUid" to challengerUid,
                    "battleLog" to (logs + if (accept) "Challenge accepted! Battle begins." else "Challenge declined.").takeLast(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                true
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sparring_matches/${match.id}")
            Result.failure(e)
        }
    }

    suspend fun performSparringMove(user: UserAccount, myPet: OwnedPet?, match: SparringMatch, specialAbility: Boolean): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Pet Arena is available only to Students and God."))
        val uid = base.requireUserId()
        if (uid != match.challengerUid) return Result.failure(SecurityException("Only the challenger can perform moves in this friendly spar."))

        // Roll outside the transaction so Firestore retries cannot change the same move's damage.
        val attackRoll = Random.nextLong(4L, 12L)
        val counterRoll = Random.nextLong(2L, 9L)
        val today = base.todayIso()
        return try {
            val matchRef = db.collection("sparring_matches").document(match.id)
            val userRef = db.collection("users").document(uid)
            val profileRef = db.collection("academy_profiles").document(uid)
            val petRef = myPet?.let { db.collection("users").document(uid).collection("pets").document(it.id) }
            val result = db.runTransaction { tx ->
                val fresh = tx.get(matchRef)
                val account = tx.get(userRef)
                val profile = tx.get(profileRef)
                val petSnap = petRef?.let { tx.get(it) }
                if (!fresh.exists()) throw IllegalStateException("This spar no longer exists.")
                if (!account.exists()) throw IllegalStateException("Your scholar account could not be found.")
                if (fresh.getString("challengerUid") != uid) throw SecurityException("Only the challenger can perform moves in this friendly spar.")
                if (fresh.getString("status") != "ACTIVE") throw IllegalStateException("This spar is not active or has already finished.")

                val challengerHp = fresh.getLong("challengerHp") ?: 0L
                val opponentHp = fresh.getLong("opponentHp") ?: 0L
                if (challengerHp <= 0L || opponentHp <= 0L) throw IllegalStateException("This spar has already ended.")
                val challengerPower = fresh.getLong("challengerPower") ?: 0L
                val opponentPower = fresh.getLong("opponentPower") ?: 0L
                val challengerDefence = fresh.getLong("challengerDefence") ?: 0L
                val opponentDefence = fresh.getLong("opponentDefence") ?: 0L
                val challengerPetName = fresh.getString("challengerPetName").orEmpty()
                val opponentPetName = fresh.getString("opponentPetName").orEmpty()
                val rawDamage = max(12L, (challengerPower * (if (specialAbility) 2L else 1L)) - (opponentDefence / 2L) + attackRoll)
                var nextChallengerHp = challengerHp
                val nextOpponentHp = max(0L, opponentHp - rawDamage)
                val logs = ((fresh.get("battleLog") as? List<*>)?.filterIsInstance<String>().orEmpty() +
                    "$challengerPetName used ${if (specialAbility) "Special Ability" else "Basic Strike"} for $rawDamage dmg!").toMutableList()
                var status = "ACTIVE"
                var winnerUid = ""
                if (nextOpponentHp <= 0L) {
                    status = "FINISHED"
                    winnerUid = uid
                    logs.add("$challengerPetName wins the friendly spar!")
                } else {
                    val counterDamage = max(8L, opponentPower - (challengerDefence / 2L) + counterRoll)
                    nextChallengerHp = max(0L, challengerHp - counterDamage)
                    logs.add("$opponentPetName countered for $counterDamage dmg!")
                    if (nextChallengerHp <= 0L) {
                        status = "FINISHED"
                        winnerUid = fresh.getString("opponentUid").orEmpty()
                        logs.add("$opponentPetName wins the friendly spar!")
                    }
                }

                val updates = mutableMapOf<String, Any>(
                    "challengerHp" to nextChallengerHp,
                    "opponentHp" to nextOpponentHp,
                    "status" to status,
                    "winnerUid" to winnerUid,
                    "turnUid" to uid,
                    "battleLog" to logs.takeLast(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(matchRef, updates)
                if (status == "FINISHED") {
                    val won = winnerUid == uid
                    val silverGain = if (won) 45L else 15L
                    val goldGain = if (won) 5L else 0L
                    val xpGain = if (won) 35L else 15L
                    val lastSparDay = account.getString("lastSparDay").orEmpty()
                    val count = if (lastSparDay == today) (account.getLong("dailySparCount") ?: 0L) + 1L else 1L
                    tx.update(userRef, mapOf(
                        "silverCoins" to FieldValue.increment(silverGain),
                        "goldCoins" to FieldValue.increment(goldGain),
                        "sparringWins" to FieldValue.increment(if (won) 1L else 0L),
                        "sparringLosses" to FieldValue.increment(if (won) 0L else 1L),
                        "sparringRating" to FieldValue.increment(if (won) 15L else -5L),
                        "dailySparCount" to count,
                        "lastSparDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    if (profile.exists()) tx.update(profileRef, mapOf(
                        "sparringWins" to FieldValue.increment(if (won) 1L else 0L),
                        "sparringRating" to FieldValue.increment(if (won) 15L else -5L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    if (petRef != null && petSnap?.exists() == true && myPet != null) {
                        val freshPet = petSnap.toObject(OwnedPet::class.java) ?: myPet
                        tx.update(petRef, base.computeProgression(freshPet, freshPet.xp + xpGain, freshPet.hp, freshPet.energy))
                    }
                }
                if (status == "FINISHED") "Sparring complete! Earned rewards & XP." else "Dealt $rawDamage damage; opponent countered!"
            }.await()
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sparring_matches/${match.id}")
            Result.failure(e)
        }
    }

    suspend fun createDungeonRoom(user: UserAccount, myPet: OwnedPet, realm: DungeonRealm, boss: BossMonster, difficulty: String): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Dungeon World is available only to Students and God."))

        val uid = base.requireUserId()
        if (difficulty !in setOf("Normal", "Heroic", "Mythic")) {
            return Result.failure(IllegalArgumentException("Difficulty must be Normal, Heroic, or Mythic."))
        }
        if (boss.realm != realm) {
            return Result.failure(IllegalArgumentException("Choose a guardian belonging to the selected realm."))
        }
        val mult = when (difficulty) {
            "Heroic" -> 1.5
            "Mythic" -> 2.1
            else -> 1.0
        }
        val maxHp = (boss.baseHp * mult).toLong()
        val roomRef = db.collection("dungeon_rooms").document()
        return try {
            roomRef.set(
                mapOf(
                    "hostUid" to uid,
                    "dungeonId" to realm.name,
                    "dungeonName" to realm.title,
                    "difficulty" to difficulty,
                    "monsterName" to boss.name,
                    "bossId" to boss.id,
                    "bossElement" to boss.element.name,
                    "bossPhase" to "AWAKENED",
                    "monsterType" to boss.legacyMonsterType.name,
                    "monsterLevel" to (if (difficulty == "Mythic") 15L else if (difficulty == "Heroic") 8L else 3L),
                    "monsterHp" to maxHp,
                    "monsterMaxHp" to maxHp,
                    "monsterAttack" to (boss.baseAttack * mult).toLong(),
                    "monsterDefence" to (boss.baseDefence * mult).toLong(),
                    "memberUids" to listOf(uid),
                    "partyMembers" to listOf("${user.displayName} (${myPet.nickname} ★${myPet.stars})"),
                    "rewardClaimedUids" to emptyList<String>(),
                    "status" to "WAITING",
                    "turnIndex" to 0L,
                    "battleLog" to listOf("${boss.name}, ${boss.title}, has awakened in ${realm.title}! ${boss.signatureAbility} is its signature attack. Seeking 2-4 companions."),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(roomRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinDungeonRoom(user: UserAccount, myPet: OwnedPet, room: DungeonRoom): Result<Unit> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Dungeon World is available only to Students and God."))

        val uid = base.requireUserId()
        return try {
            val roomRef = db.collection("dungeon_rooms").document(room.id)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("This expedition is no longer available.")
                val status = snap.getString("status").orEmpty()
                val members = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (uid in members) return@runTransaction true
                if (status != "WAITING") throw IllegalStateException("This expedition has already started; new members cannot join.")
                if (members.size >= 4) throw IllegalStateException("Party is full (4/4).")
                val names = (snap.get("partyMembers") as? List<*>)?.filterIsInstance<String>().orEmpty()
                val logs = (snap.get("battleLog") as? List<*>)?.filterIsInstance<String>().orEmpty()
                tx.update(roomRef, mapOf(
                    "memberUids" to (members + uid),
                    "partyMembers" to (names + "${user.displayName} (${myPet.nickname} ★${myPet.stars})"),
                    "battleLog" to (logs + "${user.displayName} joined the expedition!").takeLast(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                true
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "dungeon_rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun startOrStrikeDungeon(user: UserAccount, myPet: OwnedPet, room: DungeonRoom, abilityId: String): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Dungeon World is available only to Students and God."))
        if (abilityId !in setOf("basic", "elemental", "technique", "ultimate")) {
            return Result.failure(IllegalArgumentException("Unknown companion ability."))
        }
        val uid = base.requireUserId()
        return try {
            val roomRef = db.collection("dungeon_rooms").document(room.id)
            val result = db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) throw IllegalStateException("This expedition no longer exists.")
                val members = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (uid !in members) throw SecurityException("Join this expedition before attacking its guardian.")
                val status = snap.getString("status").orEmpty()
                if (status != "WAITING" && status != "IN_BATTLE") {
                    throw IllegalStateException("This guardian can no longer be attacked.")
                }
                val bossHp = snap.getLong("monsterHp") ?: 0L
                val bossDefence = snap.getLong("monsterDefence") ?: 0L
                val bossMaxHp = (snap.getLong("monsterMaxHp") ?: bossHp).coerceAtLeast(1L)
                if (bossHp <= 0L) throw IllegalStateException("This guardian has already been defeated.")

                val species = CreatureCatalog.getById(myPet.creatureId.toInt().coerceIn(1, CreatureCatalog.TOTAL_CREATURES))
                val selectedAbility = species.abilityKit().firstOrNull { it.id == abilityId }
                val abilityMultiplier = when (abilityId) {
                    "basic" -> 0.95
                    else -> selectedAbility?.powerMultiplier ?: 1.25
                }
                val abilityName = when (abilityId) {
                    "basic" -> "Basic Strike"
                    else -> selectedAbility?.name ?: "Elemental Strike"
                }
                val bossId = snap.getString("bossId").orEmpty()
                val boss = BossCatalog.getById(bossId)
                val petElement = species.primaryElement()
                val elementalFactor = when {
                    boss == null -> 1.0
                    petElement.isStrongAgainst(boss.element) -> 1.22
                    boss.element.isStrongAgainst(petElement) -> 0.84
                    else -> 1.0
                }
                val partySize = max(1, members.size)
                val teamFactor = if (partySize >= 2) partySize else 2
                val rawStrike = max(
                    18L,
                    ((myPet.power.toDouble() * 2.0 * abilityMultiplier + teamFactor * 6.0 - bossDefence / 3.0) * elementalFactor).toLong()
                )
                val nextHp = max(0L, bossHp - rawStrike)
                val logs = (snap.get("battleLog") as? List<*>)?.filterIsInstance<String>().orEmpty().toMutableList()
                val matchupNote = when {
                    elementalFactor > 1.0 -> " Elemental advantage!"
                    elementalFactor < 1.0 -> " The guardian resists this element."
                    else -> ""
                }
                logs.add("${myPet.nickname} used $abilityName (${petElement.label}) and dealt $rawStrike damage!$matchupNote")

                var nextPhase = snap.getString("bossPhase").orEmpty().ifBlank { "AWAKENED" }
                if (bossMaxHp > 1L && bossHp * 100L > bossMaxHp * 70L && nextHp * 100L <= bossMaxHp * 70L) {
                    nextPhase = "RAMPAGE"
                    logs.add("${room.monsterName} enters its RAMPAGE phase! Its elemental aura surges and its attacks grow more dangerous.")
                }
                if (bossMaxHp > 1L && bossHp * 100L > bossMaxHp * 30L && nextHp * 100L <= bossMaxHp * 30L) {
                    nextPhase = "LAST_STAND"
                    logs.add("${room.monsterName} begins its LAST STAND! The arena fractures around its signature power.")
                }

                val nextStatus = if (nextHp <= 0L) "VICTORY" else "IN_BATTLE"
                val updates = mutableMapOf<String, Any>(
                    "monsterHp" to nextHp,
                    "bossPhase" to nextPhase,
                    "status" to nextStatus,
                    "turnIndex" to ((snap.getLong("turnIndex") ?: 0L) + 1L),
                    "battleLog" to (if (nextStatus == "VICTORY") logs + "Victory! ${room.monsterName} was vanquished!" else logs).takeLast(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(roomRef, updates)
                if (nextStatus == "VICTORY") "Boss defeated! Claim your treasure!" else "Dealt $rawStrike damage with $abilityName."
            }.await()
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "dungeon_rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun claimDungeonVictoryRewards(user: UserAccount, myPet: OwnedPet?, room: DungeonRoom): Result<String> {
        if (!canUseGame(user)) return Result.failure(SecurityException("Dungeon rewards are available only to Students and God."))

        val uid = base.requireUserId()
        val roomRef = db.collection("dungeon_rooms").document(room.id)
        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection("academy_profiles").document(uid)
        val petRef = myPet?.let { userRef.collection("pets").document(it.id) }

        val mult = when (room.difficulty) {
            "Heroic" -> 2L
            "Mythic" -> 3L
            else -> 1L
        }
        val goldGain = 20L * mult
        val silverGain = 65L * mult
        val xpGain = 45L * mult
        // Keep the reward stable if Firestore retries the transaction callback.
        val gemReward = GemType.entries.random()

        return try {
            db.runTransaction { tx ->
                // Read every document before writing; all eligibility checks use fresh server state.
                val roomSnap = tx.get(roomRef)
                val accountSnap = tx.get(userRef)
                val profileSnap = tx.get(profileRef)
                val petSnap = petRef?.let { tx.get(it) }

                if (!roomSnap.exists()) throw IllegalStateException("This expedition could not be found.")
                if (!accountSnap.exists()) throw IllegalStateException("Your scholar profile could not be found.")
                if (roomSnap.getString("status") != "VICTORY") {
                    throw IllegalStateException("Dungeon not yet cleared.")
                }
                val members = roomSnap.get("memberUids") as? List<*> ?: emptyList<Any>()
                if (uid !in members.filterIsInstance<String>()) {
                    throw SecurityException("Only expedition members can claim its treasure.")
                }
                val claimed = roomSnap.get("rewardClaimedUids") as? List<*> ?: emptyList<Any>()
                val claimedUids = claimed.filterIsInstance<String>()
                if (uid in claimedUids) {
                    throw IllegalStateException("Rewards already claimed for this expedition.")
                }

                val gems = longMap(accountSnap, "gems")
                val inventory = longMap(accountSnap, "inventory")
                val defeatedBossIds = ((accountSnap.get("defeatedBossIds") as? List<*>)?.filterIsInstance<String>().orEmpty() +
                    roomSnap.getString("bossId").orEmpty().takeIf { it.isNotBlank() }.orEmpty()).distinct().take(160)
                gems[gemReward.name] = (gems[gemReward.name] ?: 0L) + 1L
                inventory["potion_healing"] = (inventory["potion_healing"] ?: 0L) + 1L

                tx.update(roomRef, mapOf(
                    "rewardClaimedUids" to (claimedUids + uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                val userUpdates = mutableMapOf<String, Any>(
                    "goldCoins" to FieldValue.increment(goldGain),
                    "silverCoins" to FieldValue.increment(silverGain),
                    "dungeonVictories" to FieldValue.increment(1L),
                    "gems" to gems,
                    "inventory" to inventory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (defeatedBossIds.isNotEmpty()) userUpdates["defeatedBossIds"] = defeatedBossIds
                tx.update(userRef, userUpdates)
                if (profileSnap.exists()) {
                    tx.update(profileRef, mapOf(
                        "dungeonVictories" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                if (petRef != null && petSnap != null && petSnap.exists()) {
                    val freshPet = petSnap.toObject(OwnedPet::class.java)?.copy(id = petRef.id)
                        ?: throw IllegalStateException("Your companion could not be loaded.")
                    tx.update(
                        petRef,
                        base.computeProgression(
                            freshPet,
                            freshPet.xp + xpGain,
                            freshPet.hp,
                            max(10L, freshPet.energy - 10L)
                        )
                    )
                }
                true
            }.await()
            Result.success("Loot claimed: +$goldGain Gold, +$silverGain Silver, 1x ${gemReward.label}, 1x Healing Potion & +$xpGain Pet XP!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "dungeon_rooms/${room.id}")
            Result.failure(e)
        }
    }

    // --- INBOX & GOD GIFT CLAIMING ---
    suspend fun markInboxRead(msgId: String, archived: Boolean? = null): Result<Unit> {
        val uid = base.requireUserId()
        if (msgId.isBlank()) return Result.failure(IllegalArgumentException("Message ID is required."))
        val updates = mutableMapOf<String, Any>("read" to true)
        if (archived != null) updates["archived"] = archived
        return try {
            db.collection("users").document(uid).collection("inbox").document(msgId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/inbox/$msgId")
            Result.failure(e)
        }
    }

    suspend fun claimGodGift(user: UserAccount, gift: GodGift, inboxMsgId: String? = null): Result<String> {
        val uid = base.requireUserId()
        if (gift.status != "PENDING") return Result.failure(IllegalStateException("This gift has already been claimed or revoked."))
        if (gift.recipientUserId != uid) return Result.failure(IllegalStateException("This gift belongs to another scholar."))
        if (!base.isVerifiedGodSession() && user.roleEnum() != UserRole.STUDENT) {
            return Result.failure(SecurityException("Only Students can claim pets, currency, gems or consumable gifts."))
        }

        return try {
            val batch = db.batch()
            val newGems = user.gems.toMutableMap()
            val newInv = user.inventory.toMutableMap()
            var goldInc = 0L
            var silverInc = 0L

            when (GiftType.fromRaw(gift.giftType)) {
                GiftType.PET -> {
                    val species = CreatureCatalog.getById(gift.petCreatureId.toInt().coerceAtLeast(1))
                    val petDoc = db.collection("users").document(uid).collection("pets").document("gift_${gift.id}")
                    val stage = PetStage.fromRaw(gift.petStage)
                    val stageBonus = stage.ordinal * 10L
                    batch.set(
                        petDoc,
                        mapOf(
                            "userId" to uid,
                            "creatureId" to species.id.toLong(),
                            "speciesName" to species.stageDisplayName(stage),
                            "nickname" to gift.itemName.ifBlank { species.stageDisplayName(stage) },
                            "category" to species.category.name,
                            "rarity" to gift.rarity,
                            "stage" to stage.name,
                            "stars" to gift.petStars.coerceIn(1L, 5L),
                            "hp" to 100L,
                            "energy" to 100L,
                            "power" to (species.basePower + stageBonus + gift.petStars * 4L),
                            "defence" to (species.baseDefence + stageBonus + gift.petStars * 3L),
                            "xp" to (if (stage == PetStage.ADULT) 400L else if (stage == PetStage.TEEN) 150L else 0L),
                            "activeCompanion" to false,
                            "giftOrigin" to "GOD",
                            "giftId" to gift.id,
                            "namingAllowed" to gift.namingAllowed,
                            "abilityName" to species.signatureAbility,
                            "lastHpCalcAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                GiftType.CURRENCY -> {
                    if (gift.itemId == "silver") silverInc += gift.quantity else goldInc += gift.quantity
                }
                GiftType.GEM -> {
                    val gemKey = GemType.fromRaw(gift.itemId)?.name ?: GemType.DIAMOND.name
                    newGems[gemKey] = (newGems[gemKey] ?: 0L) + gift.quantity
                }
                GiftType.CONSUMABLE, GiftType.TREASURE -> {
                    val itemKey = gift.itemId.ifBlank { "mystery_box" }
                    newInv[itemKey] = (newInv[itemKey] ?: 0L) + gift.quantity
                }
                GiftType.BUNDLE -> {
                    goldInc += 100L * gift.quantity
                    silverInc += 250L * gift.quantity
                    newGems[GemType.DIAMOND.name] = (newGems[GemType.DIAMOND.name] ?: 0L) + gift.quantity
                    newInv["food_premium"] = (newInv["food_premium"] ?: 0L) + gift.quantity
                    newInv["mystery_box"] = (newInv["mystery_box"] ?: 0L) + gift.quantity
                }
            }

            val userUpdates = mutableMapOf<String, Any>(
                "gems" to newGems,
                "inventory" to newInv,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (goldInc > 0L) userUpdates["goldCoins"] = FieldValue.increment(goldInc)
            if (silverInc > 0L) userUpdates["silverCoins"] = FieldValue.increment(silverInc)
            batch.update(db.collection("users").document(uid), userUpdates)

            batch.update(
                db.collection("god_gifts").document(gift.id),
                mapOf(
                    "status" to "CLAIMED",
                    "claimedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (inboxMsgId != null) {
                batch.update(
                    db.collection("users").document(uid).collection("inbox").document(inboxMsgId),
                    mapOf("read" to true, "giftClaimed" to true)
                )
            }
            batch.commit().await()
            Result.success("Received ${gift.quantity}x ${gift.itemName} from God!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "god_gifts/${gift.id}")
            Result.failure(e)
        }
    }

    // --- WEEKLY HOUSE ASSIGNMENTS ---
    suspend fun submitAssignment(user: UserAccount, assignment: HouseAssignment, content: String): Result<Unit> {
        val uid = base.requireUserId()
        val subRef = db.collection("assignments").document(assignment.id).collection("submissions").document(uid)
        return try {
            val existing = subRef.get().await()
            if (existing.exists()) return Result.failure(IllegalStateException("You have already submitted this assignment."))
            subRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName,
                    "houseId" to user.houseId,
                    "content" to content.trim().take(1000),
                    "status" to "SUBMITTED",
                    "pointsAwarded" to assignment.pointsReward,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Award participation points
            if (user.houseId.isNotBlank()) {
                val batch = db.batch()
                batch.update(
                    db.collection("users").document(uid),
                    mapOf("housePoints" to FieldValue.increment(assignment.pointsReward), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    db.collection("houses").document(user.houseId),
                    mapOf(
                        "totalPoints" to FieldValue.increment(assignment.pointsReward),
                        "weeklyPoints" to FieldValue.increment(assignment.pointsReward),
                        "monthlyPoints" to FieldValue.increment(assignment.pointsReward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, subRef.path)
            Result.failure(e)
        }
    }

    // --- LIBRARIAN & ADMIN OPERATIONS ---
    suspend fun approveOrRejectRegistration(target: UserAccount, approve: Boolean, houses: List<House>): Result<String> {
        val actorUid = base.requireUserId()
        val assignedHouse = if (approve) {
            houses.minByOrNull { it.memberCount }?.id ?: "embercrest"
        } else ""
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.authUid),
                mapOf(
                    "approvalStatus" to if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name,
                    "houseId" to assignedHouse,
                    "hasInitialEgg" to approve,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("academy_profiles").document(target.authUid),
                mapOf(
                    "approvalStatus" to if (approve) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name,
                    "houseId" to assignedHouse,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve && assignedHouse.isNotBlank()) {
                batch.update(
                    db.collection("houses").document(assignedHouse),
                    mapOf("memberCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to if (approve) "APPROVE_USER" else "REJECT_USER",
                    "details" to "${target.displayName} (${target.appUid}) -> $assignedHouse",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            if (approve) {
                base.sendInboxMessage(
                    targetUid = target.authUid,
                    category = MessageCategory.HOUSE_ANNOUNCEMENT,
                    senderName = "Head Librarian",
                    animal = MessengerAnimal.OWL,
                    title = "Welcome to House ${assignedHouse.replaceFirstChar { it.uppercase() }}!",
                    body = "Your registration is approved! Your Magical Monster Egg is waiting in the Pet Sanctuary."
                )
            }
            Result.success(if (approve) "Approved & placed in $assignedHouse" else "Registration rejected")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }

    suspend fun advanceBorrowRecord(record: BorrowRecord, nextStatus: BorrowStatus, book: Book?, targetUser: UserAccount?, config: AppConfig): Result<String> {
        val actorUid = base.requireUserId()
        return try {
            val batch = db.batch()
            val recUpdates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            var resultMsg = "Updated to ${nextStatus.label}"

            when (nextStatus) {
                BorrowStatus.APPROVED -> {
                    recUpdates["approvedAt"] = FieldValue.serverTimestamp()
                    if (book != null && book.availableCopies > 0L) {
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to max(0L, book.availableCopies - 1L),
                                "reservedCopies" to book.reservedCopies + 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    base.sendInboxMessage(
                        targetUid = record.userId,
                        category = MessageCategory.LIBRARY_ANNOUNCEMENT,
                        senderName = "Messenger Crow",
                        animal = MessengerAnimal.CROW,
                        title = "Book Ready for Pickup!",
                        body = "\"${record.bookTitle}\" (${record.copyCode}) is reserved for you at the Grand Library desk."
                    )
                }
                BorrowStatus.ISSUED -> {
                    if ((targetUser?.activeBorrowCount ?: 0L) >= config.maxActiveBorrows) {
                        return Result.failure(IllegalStateException("User already has ${config.maxActiveBorrows}/${config.maxActiveBorrows} active books."))
                    }
                    val dueMillis = System.currentTimeMillis() + config.borrowDays * 86_400_000L
                    recUpdates["issuedAt"] = FieldValue.serverTimestamp()
                    recUpdates["dueAt"] = Timestamp(Date(dueMillis))
                    if (book != null) {
                        val availDec = if (record.status == BorrowStatus.REQUESTED.name) 1L else 0L
                        val resDec = if (record.status == BorrowStatus.APPROVED.name) 1L else 0L
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to max(0L, book.availableCopies - availDec),
                                "reservedCopies" to max(0L, book.reservedCopies - resDec),
                                "borrowedCopies" to book.borrowedCopies + 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.update(
                        db.collection("users").document(record.userId),
                        mapOf(
                            "activeBorrowCount" to FieldValue.increment(1L),
                            "housePoints" to FieldValue.increment(config.pointsBorrow),
                            "lastBookIssuedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (targetUser != null && targetUser.houseId.isNotBlank()) {
                        batch.update(
                            db.collection("houses").document(targetUser.houseId),
                            mapOf(
                                "totalPoints" to FieldValue.increment(config.pointsBorrow),
                                "weeklyPoints" to FieldValue.increment(config.pointsBorrow),
                                "monthlyPoints" to FieldValue.increment(config.pointsBorrow),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    resultMsg = "Physically issued! 15-day period started."
                }
                BorrowStatus.RETURNED -> {
                    val nowMs = System.currentTimeMillis()
                    val dueMs = record.dueAt?.toDate()?.time ?: nowMs
                    val overdueDays = max(0L, (nowMs - dueMs) / 86_400_000L)
                    val fineInr = overdueDays * config.finePerDayInr
                    recUpdates["returnedAt"] = FieldValue.serverTimestamp()
                    recUpdates["fineAmountInr"] = fineInr
                    recUpdates["milestoneCounted"] = true

                    if (book != null) {
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to min(book.totalCopies, book.availableCopies + 1L),
                                "borrowedCopies" to max(0L, book.borrowedCopies - 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    val newCycles = (targetUser?.completedBorrowCycles ?: 0L) + 1L
                    val onTime = overdueDays == 0L
                    val newConsec = if (onTime) (targetUser?.consecOnTimeReturns ?: 0L) + 1L else 0L
                    val pointsGain = config.pointsCompletedCycle +
                        (if (onTime) config.pointsOnTimeReturn else 0L) +
                        (if (newConsec > 0L && newConsec % 5L == 0L) config.pointsFiveStreak else 0L)

                    val userUpdates = mutableMapOf<String, Any>(
                        "activeBorrowCount" to FieldValue.increment(-1L),
                        "completedBorrowCycles" to FieldValue.increment(1L),
                        "consecOnTimeReturns" to newConsec,
                        "fineDueInr" to FieldValue.increment(fineInr),
                        "housePoints" to FieldValue.increment(pointsGain),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    // Every 3 completed borrowing cycles -> Common Milestone Reward!
                    if (newCycles % 3L == 0L) {
                        val commonPool = listOf(
                            "food_normal" to "2x Starberry Pet Biscuits",
                            "potion_healing" to "1x Rosewater Healing Potion",
                            "potion_energy" to "1x Aether Dew Energy Potion",
                            "creature_token" to "1x Scholar's Creature Token"
                        )
                        val picked = commonPool.random()
                        val newInv = (targetUser?.inventory ?: emptyMap()).toMutableMap()
                        newInv[picked.first] = (newInv[picked.first] ?: 0L) + 1L
                        userUpdates["inventory"] = newInv
                        userUpdates["silverCoins"] = FieldValue.increment(50L)
                        base.sendInboxMessage(
                            targetUid = record.userId,
                            category = MessageCategory.REWARD,
                            senderName = "Moon Rabbit",
                            animal = MessengerAnimal.RABBIT,
                            title = "3-Book Milestone Reward ($newCycles Cycles)!",
                            body = "You earned +50 Silver Coins and ${picked.second} for completing $newCycles borrowing cycles!"
                        )
                    }
                    batch.update(db.collection("users").document(record.userId), userUpdates)
                    if (targetUser != null && targetUser.houseId.isNotBlank()) {
                        batch.update(
                            db.collection("houses").document(targetUser.houseId),
                            mapOf(
                                "totalPoints" to FieldValue.increment(pointsGain),
                                "weeklyPoints" to FieldValue.increment(pointsGain),
                                "monthlyPoints" to FieldValue.increment(pointsGain),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    resultMsg = if (fineInr > 0L) "Returned with ₹$fineInr overdue fine ($overdueDays days)." else "Returned on time! +$pointsGain House Points."
                }
                BorrowStatus.REJECTED -> {
                    if (book != null && record.status == BorrowStatus.APPROVED.name) {
                        batch.update(
                            db.collection("books").document(book.id),
                            mapOf(
                                "availableCopies" to min(book.totalCopies, book.availableCopies + 1L),
                                "reservedCopies" to max(0L, book.reservedCopies - 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                else -> {}
            }

            batch.update(db.collection("borrow_records").document(record.id), recUpdates)
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to "BORROW_${nextStatus.name}",
                    "details" to "${record.userName}: ${record.bookTitle}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(resultMsg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "borrow_records/${record.id}")
            Result.failure(e)
        }
    }

    suspend fun verifyFinePayment(target: UserAccount, amountPaid: Long): Result<Unit> {
        val actorUid = base.requireUserId()
        if (amountPaid <= 0L) return Result.failure(IllegalArgumentException("Payment amount must be greater than zero."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.authUid),
                mapOf(
                    "fineDueInr" to max(0L, target.fineDueInr - amountPaid),
                    "finePaidInr" to (target.finePaidInr + amountPaid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to "VERIFY_FINE_PAYMENT",
                    "details" to "Verified ₹$amountPaid from ${target.displayName} (${target.appUid})",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }

    suspend fun addOrUpdateBook(book: Book): Result<Unit> {
        val actorUid = base.requireUserId()
        val id = book.id.ifBlank { "book_${System.currentTimeMillis()}" }
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("books").document(id),
                mapOf(
                    "title" to book.title.take(160),
                    "author" to book.author.take(120),
                    "isbn" to book.isbn.take(40),
                    "department" to book.department.take(80),
                    "category" to book.category.take(80),
                    "subject" to book.subject,
                    "publicationYear" to book.publicationYear,
                    "language" to book.language,
                    "description" to book.description.take(1000),
                    "coverColorHex" to book.coverColorHex,
                    "shelf" to book.shelf.take(40),
                    "rack" to book.rack.take(40),
                    "floor" to book.floor.take(40),
                    "totalCopies" to book.totalCopies,
                    "availableCopies" to book.availableCopies.coerceAtMost(book.totalCopies),
                    "reservedCopies" to book.reservedCopies,
                    "borrowedCopies" to book.borrowedCopies,
                    "createdAt" to (book.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Librarian"),
                    "action" to "UPSERT_BOOK",
                    "details" to book.title,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "books/$id")
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(title: String, body: String, category: MessageCategory, targetAudience: String): Result<Unit> {
        base.requireUserId()
        return try {
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.take(160),
                    "body" to body.take(1500),
                    "category" to category.name,
                    "senderName" to (base.auth.currentUser?.displayName ?: "Academy Council"),
                    "senderRole" to "Official Notice",
                    "messengerAnimal" to category.defaultAnimal.name,
                    "targetAudience" to targetAudience,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }

    suspend fun staffUpdateUserRoleAndHouse(target: UserAccount, newRole: UserRole, newHouseId: String): Result<Unit> {
        val actorUid = base.requireUserId()
        if (!base.isVerifiedGodSession() && newRole != UserRole.STUDENT && newRole != UserRole.STAFF) {
            return Result.failure(SecurityException("Only the verified God account can assign privileged roles."))
        }
        if (newRole == UserRole.GOD && !base.isVerifiedGodSession()) {
            return Result.failure(
                SecurityException("Only the verified God account can assign the God role.")
            )
        }
        if (target.email.equals("hariprasath0615@gmail.com", ignoreCase = true) && !base.isVerifiedGodSession()) {
            return Result.failure(SecurityException("Only God can modify the God account."))
        }
        return try {
            val resolvedHouse = newHouseId.ifBlank { target.houseId.ifBlank { "embercrest" } }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.authUid),
                mapOf(
                    "role" to newRole.name,
                    "houseId" to resolvedHouse,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val profileUpdates = mutableMapOf<String, Any>(
                "role" to newRole.name,
                "houseId" to resolvedHouse,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newRole == UserRole.STAFF || newRole == UserRole.LIBRARIAN || newRole == UserRole.ADMIN) {
                profileUpdates.putAll(mapOf(
                    "activePetName" to "",
                    "activeCreatureId" to 0L,
                    "activePetStage" to PetStage.BABY.name,
                    "activePetStars" to 1L,
                    "activePetPower" to 10L,
                    "activePetDefence" to 10L
                ))
            }
            batch.update(db.collection("academy_profiles").document(target.authUid), profileUpdates)
            // Role-marker collections are privileged. Only the verified God flow
            // may create or remove these documents; librarian verification only
            // approves STUDENT/STAFF accounts and never writes role markers.
            if (base.isVerifiedGodSession()) {
                val adminRef = db.collection("admins").document(target.authUid)
                val libRef = db.collection("librarians").document(target.authUid)
                when (newRole) {
                    UserRole.ADMIN -> {
                        batch.set(adminRef, mapOf("active" to true))
                        batch.delete(libRef)
                    }
                    UserRole.LIBRARIAN -> {
                        batch.set(libRef, mapOf("active" to true))
                        batch.delete(adminRef)
                    }
                    UserRole.STUDENT, UserRole.STAFF, UserRole.GOD -> {
                        batch.delete(adminRef)
                        batch.delete(libRef)
                    }
                }
            }
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to (base.auth.currentUser?.displayName ?: "Council Staff"),
                    "action" to "UPDATE_ROLE_OR_HOUSE",
                    "details" to "${target.displayName} (${target.appUid}): ${target.role} -> ${newRole.name} / $resolvedHouse",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }

    suspend fun updateAppConfig(config: AppConfig): Result<Unit> {
        base.requireUserId()
        return try {
            db.collection("app_config").document("global").set(
                mapOf(
                    "maxActiveBorrows" to config.maxActiveBorrows,
                    "borrowDays" to config.borrowDays,
                    "finePerDayInr" to config.finePerDayInr,
                    "babyToTeenXp" to config.babyToTeenXp,
                    "teenToAdultXp" to config.teenToAdultXp,
                    "dailySparLimit" to config.dailySparLimit,
                    "pointsBorrow" to config.pointsBorrow,
                    "pointsOnTimeReturn" to config.pointsOnTimeReturn,
                    "pointsCompletedCycle" to config.pointsCompletedCycle,
                    "pointsReadingVerified" to config.pointsReadingVerified,
                    "pointsFiveStreak" to config.pointsFiveStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }

    // --- SECRET GOD OPERATIONS (PROTECTED BY SERVER RULES & VERIFIED GOD SESSION) ---
    fun observeAllGodGifts(): Flow<List<GodGift>> =
        db.collection("god_gifts")
            .snapshots()
            .map { snap ->
                snap.toObjects(GodGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeGodAuditLogs(): Flow<List<AuditLogEntry>> =
        db.collection("god_audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun godSendGift(
        recipient: AcademyProfile,
        giftType: GiftType,
        itemId: String,
        itemName: String,
        rarity: PetRarity,
        quantity: Long,
        petCreatureId: Long = 0L,
        petStage: PetStage = PetStage.BABY,
        petStars: Long = 1L,
        namingAllowed: Boolean = true,
        personalMessage: String = ""
    ): Result<String> {
        val actorUid = base.requireUserId()
        if (!base.isVerifiedGodSession()) return Result.failure(SecurityException("Only the verified God account can perform this action."))
        if (recipient.authUid.isBlank() || itemName.isBlank() || quantity <= 0L) {
            return Result.failure(IllegalArgumentException("Recipient, item name, and a positive quantity are required."))
        }
        if (recipient.role != UserRole.STUDENT.name && recipient.role != UserRole.GOD.name) {
            return Result.failure(SecurityException("Game gifts can only be sent to Student accounts."))
        }
        if (giftType == GiftType.PET && petCreatureId <= 0L) {
            return Result.failure(IllegalArgumentException("Select a valid creature for a pet gift."))
        }
        val giftRef = db.collection("god_gifts").document()
        val summary = when (giftType) {
            GiftType.PET -> "${petStage.label} $itemName (${petStars}★ ${rarity.label})"
            else -> "${quantity}x $itemName (${rarity.label})"
        }
        return try {
            val batch = db.batch()
            batch.set(
                giftRef,
                mapOf(
                    "recipientUserId" to recipient.authUid,
                    "recipientAppUid" to recipient.appUid,
                    "recipientName" to recipient.displayName,
                    "giftType" to giftType.name,
                    "itemId" to itemId,
                    "itemName" to itemName.take(120),
                    "rarity" to rarity.name,
                    "quantity" to quantity.coerceAtLeast(1L),
                    "petCreatureId" to petCreatureId,
                    "petStage" to petStage.name,
                    "petStars" to petStars.coerceIn(1L, 5L),
                    "namingAllowed" to namingAllowed,
                    "personalMessage" to personalMessage.take(500),
                    "bundleItems" to emptyList<String>(),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Send private gift envelope with sender displayed exclusively as "God"
            val msgRef = db.collection("users").document(recipient.authUid).collection("inbox").document()
            batch.set(
                msgRef,
                mapOf(
                    "userId" to recipient.authUid,
                    "category" to MessageCategory.GOD_GIFT.name,
                    "senderName" to "God",
                    "messengerAnimal" to MessengerAnimal.BABY_DRAGON.name,
                    "title" to "A Mysterious Gift from God!",
                    "body" to (personalMessage.ifBlank { "A celestial blessing has arrived for you: $summary." }),
                    "read" to false,
                    "archived" to false,
                    "giftId" to giftRef.id,
                    "giftSummary" to summary,
                    "giftRarity" to rarity.name,
                    "giftClaimed" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("god_audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to "God",
                    "action" to "SEND_GIFT_${giftType.name}",
                    "details" to "To ${recipient.displayName} (${recipient.appUid}): $summary",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success("Gift delivered to ${recipient.displayName} (${recipient.appUid})!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, giftRef.path)
            Result.failure(e)
        }
    }

    suspend fun godRevokeGift(gift: GodGift): Result<Unit> {
        val actorUid = base.requireUserId()
        if (!base.isVerifiedGodSession()) return Result.failure(SecurityException("Only the verified God account can perform this action."))
        if (gift.status != "PENDING") return Result.failure(IllegalStateException("Only PENDING gifts can be revoked."))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("god_gifts").document(gift.id),
                mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("god_audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to "God",
                    "action" to "REVOKE_GIFT",
                    "details" to "Revoked ${gift.itemName} from ${gift.recipientAppUid}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "god_gifts/${gift.id}")
            Result.failure(e)
        }
    }

    suspend fun godAdjustUserBalances(target: UserAccount, goldDelta: Long, silverDelta: Long, housePointsDelta: Long): Result<Unit> {
        val actorUid = base.requireUserId()
        if (!base.isVerifiedGodSession()) return Result.failure(SecurityException("Only the verified God account can perform this action."))
        return try {
            val batch = db.batch()
            val balanceUpdates = mutableMapOf<String, Any>(
                "housePoints" to max(0L, target.housePoints + housePointsDelta),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (target.roleEnum() == UserRole.STUDENT || target.roleEnum() == UserRole.GOD) {
                balanceUpdates["goldCoins"] = max(0L, target.goldCoins + goldDelta)
                balanceUpdates["silverCoins"] = max(0L, target.silverCoins + silverDelta)
            } else {
                balanceUpdates["goldCoins"] = 0L
                balanceUpdates["silverCoins"] = 0L
                balanceUpdates["gems"] = emptyMap<String, Long>()
                balanceUpdates["inventory"] = emptyMap<String, Long>()
                balanceUpdates["hasInitialEgg"] = false
            }
            batch.update(db.collection("users").document(target.authUid), balanceUpdates)
            batch.update(
                db.collection("academy_profiles").document(target.authUid),
                mapOf(
                    "housePoints" to max(0L, target.housePoints + housePointsDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("god_audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to "God",
                    "action" to "GLOBAL_BALANCE_OVERRIDE",
                    "details" to "${target.appUid}: Gold $goldDelta, Silver $silverDelta, HousePts $housePointsDelta",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }

    suspend fun godUpdateUserRole(target: UserAccount, newRole: UserRole, newHouseId: String): Result<Unit> {
        val actorUid = base.requireUserId()
        if (!base.isVerifiedGodSession()) return Result.failure(SecurityException("Only the verified God account can perform this action."))
        if (newRole == UserRole.GOD && !base.isVerifiedGodSession()) {
            return Result.failure(SecurityException("Only the verified God account can assign the God role."))
        }
        if (!base.isVerifiedGodSession()) {
            return Result.failure(SecurityException("Only God can change user roles."))
        }
        return try {
            val batch = db.batch()
            val resolvedHouse = newHouseId.ifBlank { target.houseId.ifBlank { "embercrest" } }
            val roleUpdates = mutableMapOf<String, Any>(
                "role" to newRole.name,
                "houseId" to resolvedHouse,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newRole == UserRole.STUDENT) {
                roleUpdates.putAll(mapOf(
                    "goldCoins" to 0L,
                    "silverCoins" to 0L,
                    "gems" to emptyMap<String, Long>(),
                    "inventory" to mapOf("food_normal" to 2L),
                    "hasInitialEgg" to true,
                    "eggHatched" to false,
                    "eggTapCount" to 0L,
                    "dailyEggTapCount" to 0L,
                    "gamePrivilegesRemoved" to false
                ))
            } else if (newRole == UserRole.STAFF || newRole == UserRole.LIBRARIAN || newRole == UserRole.ADMIN) {
                roleUpdates.putAll(mapOf(
                    "goldCoins" to 0L,
                    "silverCoins" to 0L,
                    "gems" to emptyMap<String, Long>(),
                    "inventory" to emptyMap<String, Long>(),
                    "hasInitialEgg" to false,
                    "eggHatched" to false,
                    "eggTapCount" to 0L,
                    "dailyEggTapCount" to 0L,
                    "eggTapDays" to 0L,
                    "lastEggTapDay" to "",
                    "eggReadingDays" to 0L,
                    "lastReadingDay" to "",
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to "",
                    "gamePrivilegesRemoved" to true
                ))
            }
            batch.update(db.collection("users").document(target.authUid), roleUpdates)
            val profileUpdates = mutableMapOf<String, Any>(
                "role" to newRole.name,
                "houseId" to resolvedHouse,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newRole == UserRole.STAFF || newRole == UserRole.LIBRARIAN || newRole == UserRole.ADMIN) {
                profileUpdates.putAll(mapOf(
                    "activePetName" to "",
                    "activeCreatureId" to 0L,
                    "activePetStage" to PetStage.BABY.name,
                    "activePetStars" to 1L,
                    "activePetPower" to 10L,
                    "activePetDefence" to 10L
                ))
            }
            batch.update(db.collection("academy_profiles").document(target.authUid), profileUpdates)
            val adminRef = db.collection("admins").document(target.authUid)
            val libRef = db.collection("librarians").document(target.authUid)
            when (newRole) {
                UserRole.ADMIN -> {
                    batch.set(adminRef, mapOf("active" to true))
                    batch.delete(libRef)
                }
                UserRole.LIBRARIAN -> {
                    batch.set(libRef, mapOf("active" to true))
                    batch.delete(adminRef)
                }
                UserRole.STUDENT, UserRole.STAFF -> {
                    batch.delete(adminRef)
                    batch.delete(libRef)
                }
                UserRole.GOD -> {
                    batch.delete(adminRef)
                    batch.delete(libRef)
                }
            }
            batch.set(
                db.collection("god_audit_logs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to "God",
                    "action" to "CHANGE_USER_ROLE",
                    "details" to "${target.displayName} (${target.appUid}): ${target.role} -> ${newRole.name} (House: $resolvedHouse)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            if (newRole == UserRole.STAFF || newRole == UserRole.LIBRARIAN || newRole == UserRole.ADMIN) {
                val pets = db.collection("users").document(target.authUid).collection("pets").get().await()
                pets.documents.forEach { it.reference.delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.authUid}")
            Result.failure(e)
        }
    }
}
