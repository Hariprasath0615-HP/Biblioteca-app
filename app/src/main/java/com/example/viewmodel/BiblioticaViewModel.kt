package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BiblioticaArenaAndGodRepo
import com.example.data.BiblioticaRepository
import com.example.data.ThemePrefs
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BiblioticaViewModel(
    val repo: BiblioticaRepository,
    val arenaRepo: BiblioticaArenaAndGodRepo,
    val currentUserId: String,
    private val themePrefs: ThemePrefs
) : ViewModel() {

    private val _bannerMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val bannerMessage: StateFlow<Pair<Boolean, String>?> = _bannerMessage.asStateFlow()

    val favouriteCreatures: StateFlow<Set<Int>> = themePrefs.favouriteCreaturesFlow(currentUserId)
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Unable to load saved creature favourites", err)
            emit(setOf(1, 7, 25))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), setOf(1, 7, 25))

    val isVerifiedGod: StateFlow<Boolean> = repo.observeIsGodAccount(currentUserId)
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Unable to observe verified God status; using current session state", err)
            emit(repo.isVerifiedGodSession())
        }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            repo.isVerifiedGodSession()
        )

    val userState: StateFlow<UiState<UserAccount?>> = repo.observeUserAccount(currentUserId)
        .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
        .catch { err ->
            if (err is CancellationException) throw err
            val cause = unwrapFirestore(err) ?: err
            Log.w(TAG, "Error observing user", cause)
            emit(UiState.Error(cause.message ?: "Unable to load scholar profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pets: StateFlow<List<OwnedPet>> = repo.observeOwnedPets(currentUserId)
        .withListFallback("owned pets")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val inbox: StateFlow<List<InboxMessage>> = repo.observeInbox(currentUserId)
        .withListFallback("inbox")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myGodGifts: StateFlow<List<GodGift>> = repo.observeMyPendingGifts(currentUserId)
        .withListFallback("pending God gifts")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val houses: StateFlow<List<House>> = repo.observeHouses()
        .withListFallback("houses")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val academyProfiles: StateFlow<List<AcademyProfile>> = repo.observeAcademyProfiles()
        .withListFallback("academy profiles")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val books: StateFlow<List<Book>> = repo.observeBooks()
        .withListFallback("books")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myBorrows: StateFlow<List<BorrowRecord>> = repo.observeMyBorrowRecords(currentUserId)
        .withListFallback("borrow records")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val announcements: StateFlow<List<Announcement>> = repo.observeAnnouncements()
        .withListFallback("announcements")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val storeItems: StateFlow<List<StoreItem>> = repo.observeStoreItems()
        .withListFallback("store items")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sparringMatches: StateFlow<List<SparringMatch>> = repo.observeSparringMatches(currentUserId)
        .withListFallback("sparring matches")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dungeonRooms: StateFlow<List<DungeonRoom>> = repo.observeDungeonRooms()
        .withListFallback("dungeon rooms")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val assignments: StateFlow<List<HouseAssignment>> = repo.observeAssignments()
        .withListFallback("house assignments")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val calendarEvents: StateFlow<List<CalendarEvent>> = repo.observeCalendarEvents()
        .withListFallback("calendar events")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appConfig: StateFlow<AppConfig> = repo.observeAppConfig()
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Unable to observe app configuration; using defaults", err)
            emit(AppConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    private val isPrivilegedStaffFlow: Flow<Boolean> = combine(userState, isVerifiedGod) { uState, god ->
        val role = (uState as? UiState.Success)?.data?.roleEnum()
        god || role == UserRole.LIBRARIAN || role == UserRole.ADMIN
    }.distinctUntilChanged()

    val staffAllUsers: StateFlow<List<UserAccount>> = isPrivilegedStaffFlow
        .flatMapLatest { allowed ->
            if (allowed) repo.observeAllUsersForStaff().withListFallback("staff user directory")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val staffAllBorrows: StateFlow<List<BorrowRecord>> = isPrivilegedStaffFlow
        .flatMapLatest { allowed ->
            if (allowed) repo.observeAllBorrowRecords().withListFallback("staff borrow records")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntry>> = isPrivilegedStaffFlow
        .flatMapLatest { allowed ->
            if (allowed) repo.observeAuditLogs().withListFallback("staff audit logs")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Secret God streams remain isolated: they are subscribed to only for a verified God session.
    val godAllGifts: StateFlow<List<GodGift>> = isVerifiedGod
        .flatMapLatest { god ->
            if (god) arenaRepo.observeAllGodGifts().withListFallback("God gift directory")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val godAuditLogs: StateFlow<List<AuditLogEntry>> = isVerifiedGod
        .flatMapLatest { god ->
            if (god) arenaRepo.observeGodAuditLogs().withListFallback("God audit logs")
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(success: Boolean, text: String) {
        _bannerMessage.value = success to text
    }

    fun toggleFavouriteCreature(id: Int) {
        if (id <= 0) return
        viewModelScope.launch {
            runCatching { themePrefs.toggleFavouriteCreature(currentUserId, id) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Unable to save creature favourite", error)
                    showBanner(false, "Could not save this favourite. Please try again.")
                }
        }
    }

    fun runAction(
        block: suspend () -> Result<Any>,
        successFallback: String = "Done!"
    ) {
        viewModelScope.launch {
            val result = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error in runAction", e)
                Result.failure(e)
            }

            result.onSuccess { value ->
                val message = (value as? String)
                    ?.takeIf { it.isNotBlank() }
                    ?: successFallback
                _bannerMessage.value = true to message
            }.onFailure { error ->
                Log.e(TAG, "Bibliotica action failed", error)
                _bannerMessage.value = false to (
                    error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Action failed. Please try again."
                    )
            }
        }
    }

    private fun <T> Flow<List<T>>.withListFallback(streamName: String): Flow<List<T>> =
        catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Unable to observe $streamName", err)
            emit(emptyList())
        }

    private fun unwrapFirestore(err: Throwable): FirebaseFirestoreException? =
        generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "BiblioticaVM"
    }
}
