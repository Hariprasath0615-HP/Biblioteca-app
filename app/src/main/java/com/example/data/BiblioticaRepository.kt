package com.example.data

import android.content.Context
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class BiblioticaRepository(
    val db: FirebaseFirestore,
    val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun isVerifiedGodSession(): Boolean {
        val u = auth.currentUser ?: return false
        return u.isEmailVerified && u.email.equals("hariprasath0615@gmail.com", ignoreCase = true)
    }

    fun isAnyBootstrapAccountSession(): Boolean = isVerifiedGodSession()

    private suspend fun ensureStudentOrGodPetAccess(uid: String): Boolean {
        if (isVerifiedGodSession()) return true
        val account = db.collection("users").document(uid).get().await()
        return account.getString("role") == UserRole.STUDENT.name
    }

    fun observeIsGodAccount(uid: String): Flow<Boolean> =
        db.collection("god_accounts").document(uid)
            .snapshots()
            .map { snap -> snap.exists() || isVerifiedGodSession() }
            .catch { emit(isVerifiedGodSession()) }

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeOwnedPets(uid: String): Flow<List<OwnedPet>> =
        db.collection("users").document(uid).collection("pets")
            .snapshots()
            .map { it.toObjects(OwnedPet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeInbox(uid: String): Flow<List<InboxMessage>> =
        db.collection("users").document(uid).collection("inbox")
            .snapshots()
            .map { snap ->
                snap.toObjects(InboxMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeMyPendingGifts(uid: String): Flow<List<GodGift>> =
        db.collection("god_gifts")
            .whereEqualTo("recipientUserId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GodGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAcademyProfiles(): Flow<List<AcademyProfile>> =
        db.collection("academy_profiles")
            .snapshots()
            .map { it.toObjects(AcademyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeHouses(): Flow<List<House>> =
        db.collection("houses")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(House::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultHouses }.sortedByDescending { it.totalPoints }
            }

    fun observeBooks(): Flow<List<Book>> =
        db.collection("books")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultBooks }.sortedBy { it.title }
            }

    fun observeMyBorrowRecords(uid: String): Flow<List<BorrowRecord>> =
        db.collection("borrow_records")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BorrowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllBorrowRecords(): Flow<List<BorrowRecord>> =
        db.collection("borrow_records")
            .snapshots()
            .map { snap ->
                snap.toObjects(BorrowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllUsersForStaff(): Flow<List<UserAccount>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName }
            }

    fun observeAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeStoreItems(): Flow<List<StoreItem>> =
        db.collection("store_items")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(StoreItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultStoreItems }
            }

    fun observeSparringMatches(uid: String): Flow<List<SparringMatch>> =
        db.collection("sparring_matches")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SparringMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeDungeonRooms(): Flow<List<DungeonRoom>> =
        db.collection("dungeon_rooms")
            .snapshots()
            .map { snap ->
                snap.toObjects(DungeonRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAssignments(): Flow<List<HouseAssignment>> =
        db.collection("assignments")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(HouseAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultAssignments }
            }

    fun observeCalendarEvents(): Flow<List<CalendarEvent>> =
        db.collection("calendar_events")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(CalendarEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                list.ifEmpty { BiblioticaSeedData.defaultEvents }
            }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("global")
            .snapshots()
            .map { it.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppConfig() }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
        db.collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    // --- REGISTRATION & UNIQUE IMMUTABLE UID ---
    suspend fun autoBootstrapInitialAccountIfNeeded(): Result<Unit> {
        val u = auth.currentUser ?: return Result.success(Unit)
        if (!isVerifiedGodSession()) return Result.success(Unit)
        return try {
            val snap = db.collection("users").document(u.uid).get().await()
            val targetRole = UserRole.GOD
            val targetHouse = "embercrest"
            if (!snap.exists()) {
                val defaultName = u.displayName?.takeIf { it.isNotBlank() } ?: "Academy Guardian"
                registerNewUser(
                    displayName = defaultName,
                    department = "Arcane Literature",
                    collegeId = "GOD-001"
                )
            } else {
                val resolvedHouse = snap.getString("houseId")?.takeIf { it.isNotBlank() } ?: targetHouse
                val academyRef = db.collection("academy_profiles").document(u.uid)
                val academySnap = academyRef.get().await()
                val batch = db.batch()
                val godGems = GemType.entries.associate { it.name to Long.MAX_VALUE }
                val godInventory = (snap.get("inventory") as? Map<*, *>)
                    ?.mapNotNull { (key, _) -> (key as? String)?.let { it to Long.MAX_VALUE } }
                    ?.toMap()?.toMutableMap() ?: mutableMapOf()
                listOf(
                    "food_normal", "food_premium", "potion_healing", "potion_energy", "potion_growth",
                    "potion_power", "potion_defence", "potion_dungeon", "antidote_elixir", "mystery_box",
                    "egg_common", "egg_uncommon", "egg_rare", "egg_epic", "egg_legendary",
                    "chest_common", "chest_uncommon", "chest_rare", "chest_epic", "chest_legendary",
                    "hatching_booster"
                ).forEach { godInventory[it] = Long.MAX_VALUE }
                batch.update(
                    db.collection("users").document(u.uid),
                    mapOf(
                        "role" to targetRole.name,
                        "approvalStatus" to ApprovalStatus.APPROVED.name,
                        "houseId" to resolvedHouse,
                        "hasInitialEgg" to true,
                        "goldCoins" to Long.MAX_VALUE,
                        "silverCoins" to Long.MAX_VALUE,
                        "gems" to godGems,
                        "inventory" to godInventory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                    if (academySnap.exists()) {
                        batch.update(
                            academyRef,
                            mapOf(
                                "role" to targetRole.name,
                                "approvalStatus" to ApprovalStatus.APPROVED.name,
                                "houseId" to resolvedHouse,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.set(
                            academyRef,
                            mapOf(
                                "authUid" to u.uid,
                                "appUid" to (snap.getString("appUid")?.takeIf { it.length >= 4 } ?: generateUniqueAppUid(u.uid)),
                                "displayName" to (snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: u.displayName ?: "Academy Guardian"),
                                "department" to (snap.getString("department") ?: "Arcane Literature"),
                                "role" to targetRole.name,
                                "approvalStatus" to ApprovalStatus.APPROVED.name,
                                "houseId" to resolvedHouse,
                                "housePoints" to (snap.getLong("housePoints") ?: 0L),
                                "sparringWins" to (snap.getLong("sparringWins") ?: 0L),
                                "sparringRating" to (snap.getLong("sparringRating") ?: 1000L),
                                "dungeonVictories" to (snap.getLong("dungeonVictories") ?: 0L),
                                "activePetStage" to PetStage.BABY.name,
                                "activePetStars" to 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            cleanNonStudentGameAccounts()
            // Keep new market catalogue entries available for existing verified God accounts too.
            seedAcademyCatalogIfNeeded()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${u.uid}")
            Result.failure(e)
        }
    }

    private suspend fun cleanNonStudentGameAccounts() {
        val nonPlayers = db.collection("users")
            .whereIn("role", listOf(UserRole.STAFF.name, UserRole.LIBRARIAN.name, UserRole.ADMIN.name))
            .get().await()

        for (account in nonPlayers.documents) {
            val petDocs = account.reference.collection("pets").get().await()
            val gems = account.get("gems") as? Map<*, *> ?: emptyMap<Any, Any>()
            val inventory = account.get("inventory") as? Map<*, *> ?: emptyMap<Any, Any>()
            val alreadyClean = (account.getLong("goldCoins") ?: 0L) == 0L &&
                (account.getLong("silverCoins") ?: 0L) == 0L &&
                gems.isEmpty() && inventory.isEmpty() &&
                account.getBoolean("hasInitialEgg") != true &&
                account.getBoolean("eggHatched") != true && petDocs.isEmpty()
            if (alreadyClean) continue

            var batch = db.batch()
            var writes = 0
            batch.update(account.reference, mapOf(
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
                "gamePrivilegesRemoved" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            writes++

            val profileRef = db.collection("academy_profiles").document(account.id)
            val profile = profileRef.get().await()
            if (profile.exists()) {
                batch.update(profileRef, mapOf(
                    "activePetName" to "",
                    "activeCreatureId" to 0L,
                    "activePetStage" to PetStage.BABY.name,
                    "activePetStars" to 1L,
                    "activePetPower" to 10L,
                    "activePetDefence" to 10L,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                writes++
            }

            for (pet in petDocs.documents) {
                if (writes >= 450) {
                    batch.commit().await()
                    batch = db.batch()
                    writes = 0
                }
                batch.delete(pet.reference)
                writes++
            }
            if (writes > 0) batch.commit().await()
        }
    }


    suspend fun registerNewUser(
        displayName: String,
        department: String,
        collegeId: String
    ): Result<String> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in."))

        val uid = currentUser.uid
        val email = currentUser.email.orEmpty()
        val isGodOwner = isVerifiedGodSession()
        val safeRole = if (isGodOwner) UserRole.GOD else UserRole.STUDENT
        val initialHouse = if (isGodOwner) "embercrest" else ""
        val initialStatus = if (isGodOwner) {
            ApprovalStatus.APPROVED.name
        } else {
            ApprovalStatus.PENDING.name
        }

        val cleanName = displayName.trim().take(80).ifBlank { "Academy Scholar" }
        val cleanDepartment = department.trim().take(80).ifBlank { "Arcane Literature" }
        val cleanCollegeId = collegeId.trim().take(40).ifBlank { "BIB-${Random.nextInt(1000, 10000)}" }
        val appUid = generateUniqueAppUid(uid)

        val userRef = db.collection("users").document(uid)
        val academyRef = db.collection("academy_profiles").document(uid)

        return try {
            val result = db.runTransaction { transaction ->
                val userSnapshot = transaction.get(userRef)
                val academySnapshot = transaction.get(academyRef)

                // Registration must never overwrite an existing account or its progress.
                if (userSnapshot.exists()) {
                    val existingAppUid = userSnapshot.getString("appUid")
                        ?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException(
                            "Your account already exists but its Bibliotica ID is missing. Please contact an administrator."
                        )
                    existingAppUid to false
                } else {
                    if (academySnapshot.exists()) {
                        throw IllegalStateException(
                            "An academy profile already exists for this account. Please contact an administrator."
                        )
                    }

                    val userPayload = mapOf(
                        "authUid" to uid,
                        "appUid" to appUid,
                        "email" to email,
                        "displayName" to cleanName,
                        "department" to cleanDepartment,
                        "collegeId" to cleanCollegeId,
                        "role" to safeRole.name,
                        "approvalStatus" to initialStatus,
                        "houseId" to initialHouse,
                        "housePoints" to 0L,
                        "goldCoins" to if (isGodOwner) 120L else 0L,
                        "silverCoins" to if (isGodOwner) 250L else 0L,
                        "gems" to emptyMap<String, Long>(),
                        "inventory" to mapOf("food_normal" to 2L),
                        "activeBorrowCount" to 0L,
                        "completedBorrowCycles" to 0L,
                        "consecOnTimeReturns" to 0L,
                        "fineDueInr" to 0L,
                        "finePaidInr" to 0L,
                        "hasInitialEgg" to isGodOwner,
                        "eggHatched" to false,
                        "eggTapCount" to 0L,
                        "dailyEggTapCount" to 0L,
                        "eggTapDays" to 0L,
                        "lastEggTapDay" to "",
                        "eggReadingDays" to 0L,
                        "lastReadingDay" to "",
                        "dailyStreak" to 0L,
                        "lastDailyClaimDay" to "",
                        "sparringWins" to 0L,
                        "sparringLosses" to 0L,
                        "sparringRating" to 1000L,
                        "dailySparCount" to 0L,
                        "lastSparDay" to "",
                        "dungeonVictories" to 0L,
                        "avatarId" to "scholar_owl",
                        "avatarFrame" to "frame_lavender",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    val publicPayload = mapOf(
                        "authUid" to uid,
                        "appUid" to appUid,
                        "displayName" to cleanName,
                        "department" to cleanDepartment,
                        "role" to safeRole.name,
                        "approvalStatus" to initialStatus,
                        "houseId" to initialHouse,
                        "housePoints" to 0L,
                        "sparringWins" to 0L,
                        "sparringRating" to 1000L,
                        "dungeonVictories" to 0L,
                        "activePetName" to "",
                        "activeCreatureId" to 0L,
                        "activePetStage" to PetStage.BABY.name,
                        "activePetStars" to 1L,
                        "activePetPower" to 10L,
                        "activePetDefence" to 10L,
                        "avatarFrame" to "frame_lavender",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    transaction.set(userRef, userPayload)
                    transaction.set(academyRef, publicPayload)
                    appUid to true
                }
            }.await()

            val (resolvedAppUid, wasCreated) = result
            if (wasCreated && isGodOwner) {
                seedAcademyCatalogIfNeeded()
                sendInboxMessage(
                    targetUid = uid,
                    category = MessageCategory.APP_UPDATE,
                    senderName = "Bibliotica Council",
                    animal = MessengerAnimal.OWL,
                    title = "Welcome to Bibliotica, Scholar!",
                    body = "Your Magical Monster Egg awaits in the Pet Sanctuary. Tap it up to 20 times a day until 140 taps to hatch!"
                )
            }
            Result.success(resolvedAppUid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun ensureDefaultHousesSeeded() {
        try {
            val housesSnap = db.collection("houses").limit(1).get().await()
            if (housesSnap.isEmpty) {
                val batch = db.batch()
                BiblioticaSeedData.defaultHouses.forEach { h ->
                    batch.set(
                        db.collection("houses").document(h.id),
                        mapOf(
                            "name" to h.name,
                            "motto" to h.motto,
                            "description" to h.description,
                            "colorHex" to h.colorHex,
                            "emblem" to h.emblem,
                            "totalPoints" to h.totalPoints,
                            "weeklyPoints" to h.weeklyPoints,
                            "monthlyPoints" to h.monthlyPoints,
                            "memberCount" to if (h.id == "thornvale" || h.id == "embercrest") 1L else h.memberCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal if already seeded concurrently
        }
    }


    // Firebase Authentication UIDs are unique within this Firebase project.
    // Keeping the complete UID avoids collisions from shortened hashes/random suffixes.
    private fun generateUniqueAppUid(authUid: String): String =
        "BIB-${authUid.trim()}"


    suspend fun seedAcademyCatalogIfNeeded(): Result<Unit> {
        return try {
            // Check each collection independently. A partially seeded database must
            // not leave the remaining catalogue collections permanently empty.
            val housesEmpty = db.collection("houses").limit(1).get().await().isEmpty
            val booksEmpty = db.collection("books").limit(1).get().await().isEmpty
            val storeEmpty = db.collection("store_items").limit(1).get().await().isEmpty
            val assignmentsEmpty = db.collection("assignments").limit(1).get().await().isEmpty
            val eventsEmpty = db.collection("calendar_events").limit(1).get().await().isEmpty
            val configRef = db.collection("app_config").document("global")
            val configMissing = !configRef.get().await().exists()

            if (housesEmpty || booksEmpty || storeEmpty || assignmentsEmpty || eventsEmpty || configMissing) {
                val batch = db.batch()

                if (housesEmpty) {
                    BiblioticaSeedData.defaultHouses.forEach { h ->
                        batch.set(db.collection("houses").document(h.id), mapOf(
                            "name" to h.name,
                            "motto" to h.motto,
                            "description" to h.description,
                            "colorHex" to h.colorHex,
                            "emblem" to h.emblem,
                            "totalPoints" to h.totalPoints,
                            "weeklyPoints" to h.weeklyPoints,
                            "monthlyPoints" to h.monthlyPoints,
                            "memberCount" to h.memberCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                }

                if (booksEmpty) {
                    BiblioticaSeedData.defaultBooks.forEach { b ->
                        batch.set(db.collection("books").document(b.id), mapOf(
                            "title" to b.title,
                            "author" to b.author,
                            "isbn" to b.isbn,
                            "department" to b.department,
                            "category" to b.category,
                            "subject" to b.subject,
                            "publicationYear" to b.publicationYear,
                            "language" to b.language,
                            "description" to b.description,
                            "coverColorHex" to b.coverColorHex,
                            "shelf" to b.shelf,
                            "rack" to b.rack,
                            "floor" to b.floor,
                            "totalCopies" to b.totalCopies,
                            "availableCopies" to b.availableCopies,
                            "reservedCopies" to b.reservedCopies,
                            "borrowedCopies" to b.borrowedCopies,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                }

                if (storeEmpty) {
                    BiblioticaSeedData.defaultStoreItems.forEach { item ->
                        batch.set(db.collection("store_items").document(item.id), mapOf(
                            "name" to item.name,
                            "category" to item.category,
                            "description" to item.description,
                            "rarity" to item.rarity,
                            "goldCost" to item.goldCost,
                            "silverCost" to item.silverCost,
                            "gemType" to item.gemType,
                            "gemCost" to item.gemCost,
                            "stock" to item.stock,
                            "effectType" to item.effectType,
                            "effectValue" to item.effectValue,
                            "enabled" to item.enabled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                }

                if (assignmentsEmpty) {
                    BiblioticaSeedData.defaultAssignments.forEach { assignment ->
                        batch.set(db.collection("assignments").document(assignment.id), mapOf(
                            "title" to assignment.title,
                            "description" to assignment.description,
                            "assignmentType" to assignment.assignmentType,
                            "houseId" to assignment.houseId,
                            "pointsReward" to assignment.pointsReward,
                            "dueDateLabel" to assignment.dueDateLabel,
                            "active" to assignment.active,
                            "createdAt" to FieldValue.serverTimestamp()
                        ))
                    }
                }

                if (eventsEmpty) {
                    BiblioticaSeedData.defaultEvents.forEach { event ->
                        batch.set(db.collection("calendar_events").document(event.id), mapOf(
                            "title" to event.title,
                            "description" to event.description,
                            "category" to event.category,
                            "dateIso" to event.dateIso,
                            "timeLabel" to event.timeLabel,
                            "createdAt" to FieldValue.serverTimestamp()
                        ))
                    }
                }

                if (configMissing) {
                    val config = AppConfig()
                    batch.set(configRef, mapOf(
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
                    ))
                }
                batch.commit().await()
            }

            // Always append newly introduced market products to an existing installation.
            // Existing store inventory, prices and stock are left untouched.
            val currentStoreIds = db.collection("store_items").get().await().documents.map { it.id }.toSet()
            val newlyAddedStoreItems = BiblioticaSeedData.defaultStoreItems.filter { it.id !in currentStoreIds }
            if (newlyAddedStoreItems.isNotEmpty()) {
                val storeBatch = db.batch()
                newlyAddedStoreItems.forEach { item ->
                    storeBatch.set(db.collection("store_items").document(item.id), mapOf(
                        "name" to item.name,
                        "category" to item.category,
                        "description" to item.description,
                        "rarity" to item.rarity,
                        "goldCost" to item.goldCost,
                        "silverCost" to item.silverCost,
                        "gemType" to item.gemType,
                        "gemCost" to item.gemCost,
                        "stock" to item.stock,
                        "effectType" to item.effectType,
                        "effectValue" to item.effectValue,
                        "enabled" to item.enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                storeBatch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_catalog")
            Result.failure(e)
        }
    }

    suspend fun sendInboxMessage(
        targetUid: String,
        category: MessageCategory,
        senderName: String,
        animal: MessengerAnimal,
        title: String,
        body: String,
        giftId: String? = null,
        giftSummary: String? = null,
        giftRarity: String? = null
    ): Result<Unit> {
        val msgRef = db.collection("users").document(targetUid).collection("inbox").document()
        return try {
            val payload = mapOf(
                "userId" to targetUid,
                "category" to category.name,
                "senderName" to senderName.take(80),
                "messengerAnimal" to animal.name,
                "title" to title.take(160),
                "body" to body.take(1500),
                "read" to false,
                "archived" to false,
                "giftId" to giftId,
                "giftSummary" to giftSummary,
                "giftRarity" to giftRarity,
                "giftClaimed" to if (giftId != null) false else null,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- LIBRARY BORROWING WORKFLOW (MAX 5 ACTIVE, 15 DAYS, ₹5/DAY FINE, 3-BOOK MILESTONE) ---
    

suspend fun requestBorrowBook(
    user: UserAccount,
    book: Book,
    maxLimit: Long
): Result<Unit> {
    val uid = requireUserId()

    val userRef = db.collection("users").document(uid)
    val bookRef = db.collection("books").document(book.id)
    val recRef = db.collection("borrow_records").document()

    return try {
        db.runTransaction { transaction ->

            val userSnapshot = transaction.get(userRef)
            val bookSnapshot = transaction.get(bookRef)

            if (!userSnapshot.exists()) {
                throw IllegalStateException("User account not found.")
            }

            if (!bookSnapshot.exists()) {
                throw IllegalStateException("This book is no longer available.")
            }

            val approvalStatus =
                userSnapshot.getString("approvalStatus")
                    ?: ApprovalStatus.PENDING.name

            if (approvalStatus != ApprovalStatus.APPROVED.name) {
                throw IllegalStateException(
                    "Your account is still pending librarian verification."
                )
            }

            val activeBorrowCount =
                userSnapshot.getLong("activeBorrowCount") ?: 0L

            if (activeBorrowCount >= maxLimit) {
                throw IllegalStateException(
                    "Borrowing limit reached ($activeBorrowCount / $maxLimit active books)."
                )
            }

            val availableCopies =
                bookSnapshot.getLong("availableCopies") ?: 0L

            if (availableCopies <= 0L) {
                throw IllegalStateException(
                    "No copies currently available. Join the Notify Me queue!"
                )
            }

            val bookTitle =
                bookSnapshot.getString("title") ?: book.title

            val isbn =
                bookSnapshot.getString("isbn") ?: book.isbn

            val displayName =
                userSnapshot.getString("displayName") ?: user.displayName

            val appUid =
                userSnapshot.getString("appUid") ?: user.appUid

            val payload = mapOf(
                "userId" to uid,
                "userAppUid" to appUid,
                "userName" to displayName,
                "bookId" to book.id,
                "bookTitle" to bookTitle,
                "copyCode" to "CP-${isbn.takeLast(4)}-${(10..99).random()}",
                "status" to BorrowStatus.REQUESTED.name,
                "fineAmountInr" to 0L,
                "finePaid" to false,
                "milestoneCounted" to false,
                "requestedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            transaction.set(recRef, payload)

            true
        }.await()

        Result.success(Unit)

    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, recRef.path)
        Result.failure(e)
    }
}



    
suspend fun joinBookWaitlist(
    user: UserAccount,
    book: Book
): Result<Unit> {
    val uid = requireUserId()

    val waitRef = db.collection("book_waitlist")
        .document("${book.id}_$uid")

    return try {
        db.runTransaction { transaction ->

            val existingSnapshot = transaction.get(waitRef)

            if (existingSnapshot.exists()) {
                throw IllegalStateException(
                    "You are already on the waiting list for this book."
                )
            }

            val payload = mapOf(
                "userId" to uid,
                "userName" to user.displayName,
                "bookId" to book.id,
                "bookTitle" to book.title,
                "notified" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )

            transaction.set(waitRef, payload)

            true
        }.await()

        Result.success(Unit)

    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, waitRef.path)
        Result.failure(e)
    }
}


    // --- EGG HATCHING (TAPPING ONLY: MAX 20/DAY, HATCHES AT 140 TAPS) ---
    
suspend fun tapEgg(user: UserAccount): Result<String> {
    if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Pet ownership is reserved for Students and God."))
    val uid = requireUserId()
    val today = todayIso()
    val userRef = db.collection("users").document(uid)
    val godSession = isVerifiedGodSession()
    return try {
        db.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            if (!snapshot.exists()) throw IllegalStateException("User account not found.")

            val activeHatchEggId = snapshot.getString("activeHatchEggId").orEmpty()
            if (activeHatchEggId.isNotBlank()) {
                val total = snapshot.getLong("activeHatchTapCount") ?: 0L
                val previousDay = snapshot.getString("activeHatchTapDay").orEmpty()
                val previousDaily = snapshot.getLong("activeHatchDailyTapCount") ?: 0L
                val boosters = snapshot.getLong("activeHatchBoosters") ?: 0L
                val required = maxOf(60L, 140L - boosters.coerceIn(0L, 4L) * 20L)
                if (total >= required) throw IllegalStateException("Your egg is ready to hatch!")
                val todayCount = if (previousDay == today) previousDaily else 0L
                if (todayCount >= 20L && !godSession) {
                    throw IllegalStateException("Daily tap limit reached (20 / 20 today). Come back tomorrow!")
                }
                val newTotal = total + 1L
                val newDaily = todayCount + 1L
                transaction.update(userRef, mapOf(
                    "activeHatchTapCount" to newTotal,
                    "activeHatchDailyTapCount" to newDaily,
                    "activeHatchTapDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                "Nest tap $newTotal / $required recorded! ($newDaily / 20 today)"
            } else {
                val eggHatched = snapshot.getBoolean("eggHatched") ?: false
                val totalTaps = snapshot.getLong("eggTapCount") ?: 0L
                val previousDay = snapshot.getString("lastEggTapDay") ?: ""
                val previousDailyTaps = snapshot.getLong("dailyEggTapCount") ?: 0L
                val eggTapDays = snapshot.getLong("eggTapDays") ?: 0L
                if (eggHatched) throw IllegalStateException("Place a purchased egg in the nest from your Vault before tapping.")
                if (totalTaps >= 140L && !godSession) throw IllegalStateException("Your initial egg is ready to hatch!")
                val currentTodayTaps = if (previousDay == today) previousDailyTaps else 0L
                if (currentTodayTaps >= 20L && !godSession) {
                    throw IllegalStateException("Daily tap limit reached (20 / 20 today). Come back tomorrow!")
                }
                val newTodayTaps = currentTodayTaps + 1L
                val newTotalTaps = totalTaps + 1L
                val newTapDays = if (previousDay == today) eggTapDays else eggTapDays + 1L
                transaction.update(userRef, mapOf(
                    "eggTapCount" to newTotalTaps,
                    "dailyEggTapCount" to newTodayTaps,
                    "eggTapDays" to newTapDays,
                    "lastEggTapDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                "Tap $newTotalTaps / 140 recorded! ($newTodayTaps / 20 today)"
            }
        }.await().let { Result.success(it) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }
}


suspend fun logVerifiedReadingSession(user: UserAccount, activePet: OwnedPet?): Result<String> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Game reading rewards are reserved for Students and God."))

        val uid = requireUserId()
        val today = todayIso()
        val userRef = db.collection("users").document(uid)
        val petRef = activePet?.let {
            userRef.collection("pets").document(it.id)
        }

        return try {
            val message = db.runTransaction { transaction ->
                val userSnapshot = transaction.get(userRef)
                if (!userSnapshot.exists()) {
                    throw IllegalStateException("User account not found.")
                }

                val freshHouseId = userSnapshot.getString("houseId").orEmpty()
                val freshHouseRef = freshHouseId.takeIf { it.isNotBlank() }
                    ?.let { db.collection("houses").document(it) }
                val houseSnapshot = freshHouseRef?.let { transaction.get(it) }
                val petSnapshot = petRef?.let { transaction.get(it) }

                val lastReadingDay = userSnapshot.getString("lastReadingDay").orEmpty()
                if (lastReadingDay == today) {
                    throw IllegalStateException("You have already recorded your reading session today!")
                }

                val freshPet = if (petSnapshot?.exists() == true) {
                    petSnapshot.toObject(OwnedPet::class.java)?.copy(id = activePet!!.id)
                } else null

                transaction.update(
                    userRef,
                    mapOf(
                        "eggReadingDays" to FieldValue.increment(1L),
                        "lastReadingDay" to today,
                        "housePoints" to FieldValue.increment(20L),
                        "silverCoins" to FieldValue.increment(15L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (freshHouseRef != null && houseSnapshot?.exists() == true) {
                    transaction.update(
                        freshHouseRef,
                        mapOf(
                            "totalPoints" to FieldValue.increment(20L),
                            "weeklyPoints" to FieldValue.increment(20L),
                            "monthlyPoints" to FieldValue.increment(20L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (freshPet != null && freshPet.activeCompanion && freshPet.hp > 0L) {
                    val updatedPet = computeProgression(
                        freshPet,
                        freshPet.xp + 25L,
                        min(100L, freshPet.hp + 10L),
                        freshPet.energy
                    )
                    transaction.update(petRef!!, updatedPet)
                }

                "Reading session recorded! +20 House Points, +15 Silver, +10 Pet HP & +25 XP."
            }.await()

            Result.success(message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

suspend fun hatchInitialEgg(
    user: UserAccount,
    speciesId: Int,
    nickname: String,
    overrideReady: Boolean = false
): Result<OwnedPet> {
    if (!ensureStudentOrGodPetAccess(requireUserId())) {
        return Result.failure(SecurityException("Pet ownership is reserved for Students and God."))
    }
    val uid = requireUserId()
    val cleanNick = nickname.trim().take(40)
    return try {
        // The callable selects the creature and writes the pet using server-side randomness.
        // speciesId and overrideReady are deliberately not trusted as hatch outcomes.
        val response = com.google.firebase.functions.FirebaseFunctions
            .getInstance("us-central1")
            .getHttpsCallable("hatchStarterEgg")
            .call(mapOf("nickname" to cleanNick))
            .await()
        val root = response.data as? Map<*, *>
            ?: throw IllegalStateException("The hatch service returned an invalid response.")
        val payload = root["pet"] as? Map<*, *>
            ?: throw IllegalStateException("The hatch service did not return your new companion.")
        val creatureId = (payload["creatureId"] as? Number)?.toLong()
            ?: throw IllegalStateException("The hatch result is missing its creature ID.")
        val species = CreatureCatalog.getById(creatureId.toInt())
        val pet = OwnedPet(
            id = payload["id"] as? String ?: "starter_pet",
            userId = uid,
            creatureId = creatureId,
            speciesName = species.name,
            nickname = payload["nickname"] as? String ?: cleanNick.ifBlank { species.name },
            category = species.category.name,
            rarity = payload["rarity"] as? String ?: species.rarity.name,
            stage = payload["stage"] as? String ?: PetStage.BABY.name,
            stars = (payload["stars"] as? Number)?.toLong() ?: 1L,
            hp = (payload["hp"] as? Number)?.toLong() ?: 100L,
            energy = (payload["energy"] as? Number)?.toLong() ?: 100L,
            power = (payload["power"] as? Number)?.toLong() ?: species.basePower.toLong(),
            defence = (payload["defence"] as? Number)?.toLong() ?: species.baseDefence.toLong(),
            xp = (payload["xp"] as? Number)?.toLong() ?: 0L,
            activeCompanion = payload["activeCompanion"] as? Boolean ?: true,
            abilityName = species.signatureAbility
        )
        Result.success(pet)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}


    suspend fun hatchPurchasedEgg(user: UserAccount, itemId: String): Result<OwnedPet> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) {
            return Result.failure(SecurityException("Pet ownership is reserved for Students and God."))
        }
        if (!itemId.matches(Regex("^egg_(common|uncommon|rare|epic|legendary)$"))) {
            return Result.failure(IllegalArgumentException("Only rarity-based eggs can be hatched."))
        }
        val uid = requireUserId()
        return try {
            val response = com.google.firebase.functions.FirebaseFunctions
                .getInstance("us-central1")
                .getHttpsCallable("hatchPurchasedEgg")
                .call(mapOf("itemId" to itemId))
                .await()
            val root = response.data as? Map<*, *>
                ?: throw IllegalStateException("The hatch service returned an invalid response.")
            val payload = root["pet"] as? Map<*, *>
                ?: throw IllegalStateException("The hatch service did not return your companion.")
            val creatureId = (payload["creatureId"] as? Number)?.toLong()
                ?: throw IllegalStateException("The hatch result is missing its creature ID.")
            val species = CreatureCatalog.getById(creatureId.toInt())
            Result.success(OwnedPet(
                id = payload["id"] as? String ?: "",
                userId = uid,
                creatureId = creatureId,
                speciesName = species.name,
                nickname = payload["nickname"] as? String ?: species.name,
                category = species.category.name,
                rarity = payload["rarity"] as? String ?: species.rarity.name,
                stage = payload["stage"] as? String ?: PetStage.BABY.name,
                stars = (payload["stars"] as? Number)?.toLong() ?: 1L,
                hp = (payload["hp"] as? Number)?.toLong() ?: 100L,
                energy = (payload["energy"] as? Number)?.toLong() ?: 100L,
                power = (payload["power"] as? Number)?.toLong() ?: species.basePower.toLong(),
                defence = (payload["defence"] as? Number)?.toLong() ?: species.baseDefence.toLong(),
                xp = (payload["xp"] as? Number)?.toLong() ?: 0L,
                activeCompanion = payload["activeCompanion"] as? Boolean ?: false,
                abilityName = species.signatureAbility
            ))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }



    suspend fun openRarityChest(user: UserAccount, chestId: String): Result<String> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Store access is reserved for Students and God."))
        if (!chestId.matches(Regex("^chest_(common|uncommon|rare|epic|legendary)$"))) {
            return Result.failure(IllegalArgumentException("Choose a valid rarity chest."))
        }
        return try {
            val response = com.google.firebase.functions.FirebaseFunctions.getInstance("us-central1")
                .getHttpsCallable("openRarityChest")
                .call(mapOf("chestId" to chestId))
                .await()
            val data = response.data as? Map<*, *> ?: throw IllegalStateException("The chest response was invalid.")
            val eggId = data["eggId"] as? String ?: throw IllegalStateException("The chest did not return an egg.")
            Result.success("Chest opened! A " + eggId.removePrefix("egg_").lowercase() + " creature egg is now in your Vault.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun beginPurchasedEggHatch(user: UserAccount, eggId: String): Result<String> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Pet ownership is reserved for Students and God."))
        if (!eggId.matches(Regex("^egg_(common|uncommon|rare|epic|legendary)$"))) {
            return Result.failure(IllegalArgumentException("Choose a valid creature egg."))
        }
        return try {
            val response = com.google.firebase.functions.FirebaseFunctions.getInstance("us-central1")
                .getHttpsCallable("beginPurchasedEggHatch")
                .call(mapOf("eggId" to eggId))
                .await()
            val data = response.data as? Map<*, *> ?: throw IllegalStateException("The incubation response was invalid.")
            val rarity = data["rarity"] as? String ?: eggId.removePrefix("egg_").uppercase()
            Result.success("Your " + rarity.lowercase() + " egg is resting in the bird nest. Begin tapping to hatch it!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun useHatchingBooster(user: UserAccount): Result<String> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Hatching boosters are reserved for Students and God."))
        return try {
            val response = com.google.firebase.functions.FirebaseFunctions.getInstance("us-central1")
                .getHttpsCallable("useHatchingBooster")
                .call(emptyMap<String, Any>())
                .await()
            val data = response.data as? Map<*, *> ?: throw IllegalStateException("The booster response was invalid.")
            val taps = (data["requiredTaps"] as? Number)?.toLong() ?: 140L
            val boosts = (data["boosters"] as? Number)?.toLong() ?: 1L
            Result.success("Hatching booster applied! " + taps + " taps required (" + boosts + "/4 boosters).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completePurchasedEggHatch(user: UserAccount, nickname: String): Result<OwnedPet> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Pet ownership is reserved for Students and God."))
        val uid = requireUserId()
        val cleanNick = nickname.trim().take(40)
        return try {
            val response = com.google.firebase.functions.FirebaseFunctions.getInstance("us-central1")
                .getHttpsCallable("completePurchasedEggHatch")
                .call(mapOf("nickname" to cleanNick))
                .await()
            val root = response.data as? Map<*, *> ?: throw IllegalStateException("The hatch service returned an invalid response.")
            val payload = root["pet"] as? Map<*, *> ?: throw IllegalStateException("The hatch service did not return your companion.")
            val creatureId = (payload["creatureId"] as? Number)?.toLong()
                ?: throw IllegalStateException("The hatch result is missing its creature ID.")
            val species = CreatureCatalog.getById(creatureId.toInt())
            Result.success(OwnedPet(
                id = payload["id"] as? String ?: "",
                userId = uid,
                creatureId = creatureId,
                speciesName = species.name,
                nickname = payload["nickname"] as? String ?: cleanNick.ifBlank { species.name },
                category = species.category.name,
                rarity = payload["rarity"] as? String ?: species.rarity.name,
                stage = payload["stage"] as? String ?: PetStage.BABY.name,
                stars = (payload["stars"] as? Number)?.toLong() ?: 1L,
                hp = (payload["hp"] as? Number)?.toLong() ?: 100L,
                energy = (payload["energy"] as? Number)?.toLong() ?: 100L,
                power = (payload["power"] as? Number)?.toLong() ?: species.basePower.toLong(),
                defence = (payload["defence"] as? Number)?.toLong() ?: species.baseDefence.toLong(),
                xp = (payload["xp"] as? Number)?.toLong() ?: 0L,
                activeCompanion = payload["activeCompanion"] as? Boolean ?: false,
                abilityName = species.signatureAbility
            ))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun switchActivePet(allPets: List<OwnedPet>, targetPet: OwnedPet): Result<Unit> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Pet ownership is reserved for Students and God."))

        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val academyRef = db.collection("academy_profiles").document(uid)
        return try {
            db.runTransaction { transaction ->
                val targetRef = userRef.collection("pets").document(targetPet.id)
                val targetSnapshot = transaction.get(targetRef)
                val petRefs = (allPets.map { it.id } + targetPet.id).distinct()
                    .map { userRef.collection("pets").document(it) }
                val petSnapshots = petRefs.map { ref -> ref to transaction.get(ref) }
                transaction.get(academyRef)

                if (!targetSnapshot.exists()) {
                    throw IllegalStateException("That creature does not belong to your account.")
                }
                val freshTarget = targetSnapshot.toObject(OwnedPet::class.java)
                    ?: throw IllegalStateException("Unable to load the selected creature.")

                petSnapshots.forEach { (ref, snapshot) ->
                    if (snapshot.exists()) {
                        val shouldBeActive = ref.id == targetPet.id
                        if ((snapshot.getBoolean("activeCompanion") ?: false) != shouldBeActive) {
                            transaction.update(ref, mapOf(
                                "activeCompanion" to shouldBeActive,
                                "updatedAt" to FieldValue.serverTimestamp()
                            ))
                        }
                    }
                }
                transaction.set(academyRef, mapOf(
                    "activePetName" to freshTarget.nickname,
                    "activeCreatureId" to freshTarget.creatureId,
                    "activePetStage" to freshTarget.stage,
                    "activePetStars" to freshTarget.stars,
                    "activePetPower" to freshTarget.power,
                    "activePetDefence" to freshTarget.defence,
                    "updatedAt" to FieldValue.serverTimestamp()
                ), com.google.firebase.firestore.SetOptions.merge())
                true
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets")
            Result.failure(e)
        }
    }


    suspend fun renamePet(pet: OwnedPet, newName: String): Result<Unit> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Pet ownership is reserved for Students and God."))

        val uid = requireUserId()
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty."))

        val petRef = db.collection("users").document(uid).collection("pets").document(pet.id)
        val academyRef = db.collection("academy_profiles").document(uid)
        return try {
            db.runTransaction { transaction ->
                val petSnapshot = transaction.get(petRef)
                val academySnapshot = transaction.get(academyRef)
                if (!petSnapshot.exists()) throw IllegalStateException("This creature is not in your collection.")
                val isActive = petSnapshot.getBoolean("activeCompanion") ?: false
                transaction.update(petRef, mapOf(
                    "nickname" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                if (isActive && academySnapshot.exists()) {
                    transaction.update(academyRef, mapOf(
                        "activePetName" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                true
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets/${pet.id}")
            Result.failure(e)
        }
    }


    suspend fun useConsumableOnPet(user: UserAccount, pet: OwnedPet, itemId: String): Result<String> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Pet items are reserved for Students and God."))

        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val petRef = userRef.collection("pets").document(pet.id)
        val academyRef = db.collection("academy_profiles").document(uid)
        val godSession = isVerifiedGodSession()

        return try {
            val message = db.runTransaction { transaction ->
                val userSnapshot = transaction.get(userRef)
                val petSnapshot = transaction.get(petRef)
                val academySnapshot = transaction.get(academyRef)

                if (!userSnapshot.exists()) throw IllegalStateException("User account not found.")
                if (!petSnapshot.exists()) throw IllegalStateException("This creature is not in your collection.")

                val freshUser = userSnapshot.toObject(UserAccount::class.java)
                    ?: throw IllegalStateException("Unable to load your account.")
                val freshPet = petSnapshot.toObject(OwnedPet::class.java)?.copy(id = pet.id)
                    ?: throw IllegalStateException("Unable to load this creature.")

                val ownedQty = if (godSession) Long.MAX_VALUE else (freshUser.inventory[itemId] ?: 0L)
                if (ownedQty <= 0L) throw IllegalStateException("You don't have any left in your vault!")
                if (freshPet.hp <= 0L && itemId != "antidote_elixir") {
                    throw IllegalStateException("Pet is in Zombie condition! Use a Phoenix Tear Antidote with a recent book issuance and reading session to restore 50 HP.")
                }

                var newHp = freshPet.hp
                var newEnergy = freshPet.energy
                var newXp = freshPet.xp
                var newPower = freshPet.power
                var newDef = freshPet.defence
                val messageText: String

                when (itemId) {
                    "food_normal" -> {
                        newHp = min(100L, freshPet.hp + 10L)
                        newEnergy = min(100L, freshPet.energy + 10L)
                        messageText = "${freshPet.nickname} munched Starberry Biscuits! +10 HP & +10 Energy."
                    }
                    "food_premium" -> {
                        newHp = min(100L, freshPet.hp + 20L)
                        newEnergy = min(100L, freshPet.energy + 25L)
                        messageText = "${freshPet.nickname} loved the Golden Honey Feast! +20 HP & +25 Energy."
                    }
                    "potion_healing" -> {
                        newHp = min(100L, freshPet.hp + 30L)
                        messageText = "Rosewater Potion healed ${freshPet.nickname} (+30 HP)!"
                    }
                    "potion_energy" -> {
                        newEnergy = min(100L, freshPet.energy + 40L)
                        messageText = "Aether Dew refreshed ${freshPet.nickname} (+40 Energy)!"
                    }
                    "potion_growth", "creature_token" -> {
                        val gain = if (itemId == "creature_token") 100L else 60L
                        newXp += gain
                        messageText = "${freshPet.nickname} absorbed +$gain XP!"
                    }
                    "potion_power" -> {
                        newPower += 4L
                        messageText = "${freshPet.nickname}'s Power permanently rose by +4!"
                    }
                    "potion_defence" -> {
                        newDef += 4L
                        messageText = "${freshPet.nickname}'s Defence permanently rose by +4!"
                    }
                    "potion_dungeon" -> {
                        newHp = min(100L, freshPet.hp + 50L)
                        newEnergy = min(100L, freshPet.energy + 50L)
                        messageText = "Dungeon Tonic restored ${freshPet.nickname} (+50 HP & Energy)!"
                    }
                    "antidote_elixir" -> {
                        if (freshPet.hp > 0L) {
                            newHp = min(100L, freshPet.hp + 50L)
                            messageText = "Antidote purified ${freshPet.nickname} (+50 HP)!"
                        } else {
                            if (freshUser.lastBookIssuedAt == null || freshUser.lastReadingDay.isBlank()) {
                                throw IllegalStateException("Zombie recovery requires a physical book issuance and a verified reading session before consuming Antidote.")
                            }
                            newHp = 50L
                            newEnergy = 60L
                            messageText = "${freshPet.nickname} recovered from Zombie state to 50 HP!"
                        }
                    }
                    "accessory_crown" -> {
                        newPower += 2L
                        newDef += 2L
                        messageText = "${freshPet.nickname} equipped the Velvet Scholar Ribbon (+2 PWR, +2 DEF)!"
                    }
                    else -> throw IllegalArgumentException("Item cannot be applied to a pet directly.")
                }

                val newInventory = freshUser.inventory.toMutableMap()
                if (!godSession) {
                    if (ownedQty <= 1L) newInventory.remove(itemId) else newInventory[itemId] = ownedQty - 1L
                }

                val petUpdates = computeProgression(
                    freshPet.copy(power = newPower, defence = newDef),
                    newXp,
                    newHp,
                    newEnergy
                ).toMutableMap()
                if (itemId == "accessory_crown") petUpdates["accessoryId"] = "accessory_crown"

                transaction.update(userRef, if (godSession) {
                    mapOf("updatedAt" to FieldValue.serverTimestamp())
                } else {
                    mapOf("inventory" to newInventory, "updatedAt" to FieldValue.serverTimestamp())
                })
                transaction.update(petRef, petUpdates)

                val isActive = petSnapshot.getBoolean("activeCompanion") ?: false
                if (isActive && academySnapshot.exists()) {
                    transaction.update(academyRef, mapOf(
                        "activePetStage" to (petUpdates["stage"] ?: freshPet.stage),
                        "activePetStars" to (petUpdates["stars"] ?: freshPet.stars),
                        "activePetPower" to (petUpdates["power"] ?: freshPet.power),
                        "activePetDefence" to (petUpdates["defence"] ?: freshPet.defence),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                messageText
            }.await()
            Result.success(message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets/${pet.id}")
            Result.failure(e)
        }
    }

    fun computeProgression(pet: OwnedPet, newXp: Long, newHp: Long, newEnergy: Long): Map<String, Any> {
        val stage = when {
            newXp >= 350L || pet.stage == PetStage.ADULT.name -> PetStage.ADULT
            newXp >= 120L || pet.stage == PetStage.TEEN.name -> PetStage.TEEN
            else -> PetStage.BABY
        }
        val stageBonusPwr = if (stage.name != pet.stage) 8L else 0L
        val stageBonusDef = if (stage.name != pet.stage) 6L else 0L
        val nextPower = pet.power + stageBonusPwr
        val nextDef = pet.defence + stageBonusDef

        val stars = when (stage) {
            PetStage.BABY -> 1L
            PetStage.TEEN -> if (nextPower >= 24L || newXp >= 220L) 3L else 2L
            PetStage.ADULT -> if (nextPower >= 40L || newXp >= 600L) 5L else 4L
        }.coerceAtLeast(pet.stars).coerceAtMost(5L)

        return mapOf(
            "hp" to newHp.coerceIn(0L, 100L),
            "energy" to newEnergy.coerceIn(0L, 100L),
            "xp" to newXp,
            "stage" to stage.name,
            "stars" to stars,
            "power" to nextPower,
            "defence" to nextDef,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }


    suspend fun syncElapsedPetHpDecay(user: UserAccount, pet: OwnedPet): Result<Unit> {
        if (!ensureStudentOrGodPetAccess(requireUserId())) return Result.failure(SecurityException("Pet care is reserved for Students and God."))

        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val petRef = userRef.collection("pets").document(pet.id)

        return try {
            db.runTransaction { transaction ->
                val userSnapshot = transaction.get(userRef)
                val petSnapshot = transaction.get(petRef)
                if (!petSnapshot.exists()) return@runTransaction false

                val freshPet = petSnapshot.toObject(OwnedPet::class.java)?.copy(id = pet.id)
                    ?: return@runTransaction false
                if (freshPet.hp <= 0L) return@runTransaction false

                val freshUser = userSnapshot.toObject(UserAccount::class.java)
                val referenceTimestamp = freshPet.lastHpCalcAt ?: freshUser?.lastBookIssuedAt
                    ?: return@runTransaction false

                val elapsedDays = (System.currentTimeMillis() - referenceTimestamp.toDate().time) /
                    86_400_000L
                if (elapsedDays < 4L) return@runTransaction false

                val periods = (elapsedDays - 2L) / 2L
                if (periods <= 0L) return@runTransaction false

                val newHp = max(0L, freshPet.hp - periods * 10L)
                if (newHp != freshPet.hp) {
                    transaction.update(petRef, mapOf(
                        "hp" to newHp,
                        "lastHpCalcAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    true
                } else {
                    false
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/pets/${pet.id}")
            Result.failure(e)
        }
    }


}
