package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CarRecognitionEngine
import com.example.ai.RecognitionResult
import com.example.ai.RecognitionStatus
import com.example.data.DailySnapLimitReachedException
import com.example.data.FirestoreCollectionService
import java.io.File
import com.example.model.AntiCheatResult
import com.example.model.CarSpot
import com.example.model.FriendActivity
import com.example.model.FriendRelationStatus
import com.example.model.FriendRequest
import com.example.model.LeaderboardCategory
import com.example.model.LeaderboardEntry
import com.example.model.LeaderboardTimeframe
import com.example.model.PlayerSearchResult
import com.example.model.RadarSighting
import com.example.model.RarityTier
import com.example.model.SnapBoosterPack
import com.example.model.SpotEconomyConfig
import com.example.model.SpotterProfile
import com.example.model.UserProfile
import com.example.model.UserWallet
import com.example.util.LocationHelper
import com.example.util.SpotCoordinates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class TabDestination(val label: String) {
    COLLECTION("Garage"),
    MAP("Radar"),
    SPOT("Spot"),
    FRIENDS("Friends"),
    COMMUNITY("Community")
}

enum class CommunitySection(val label: String) {
    STANDINGS("Leaderboard"),
    SEARCH("Search Accounts")
}

enum class FriendsSection(val label: String) {
    FEED("Friends"),
    REQUESTS("Requests")
}

enum class SortOrder(val label: String) {
    POINTS_DESC("Highest Points"),
    DATE_DESC("Newest Spots"),
    HORSEPOWER_DESC("Max Horsepower"),
    SPEED_DESC("Top Speed")
}

private const val TAG = "CarSpotterViewModel"
private const val CAPTURE_COOLDOWN_MS = 6_000L
private const val AI_BACKOFF_BASE_MS = 5_000L
private const val AI_BACKOFF_MAX_MS = 60_000L

class CarSpotterViewModel(
    private val appContext: Context,
    private val recognitionEngine: CarRecognitionEngine,
    private val firestoreService: FirestoreCollectionService,
    val currentUserId: String,
    val userDisplayName: String?,
    val userAvatarUrl: String?
) : ViewModel() {

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _showPassShopSheet = MutableStateFlow(false)
    val showPassShopSheet: StateFlow<Boolean> = _showPassShopSheet.asStateFlow()

    private val _shopActionBusy = MutableStateFlow(false)
    val shopActionBusy: StateFlow<Boolean> = _shopActionBusy.asStateFlow()

    private val _shopMessage = MutableStateFlow<String?>(null)
    val shopMessage: StateFlow<String?> = _shopMessage.asStateFlow()

    // Privacy preference: round public sighting coordinates to ~1.1 km neighborhood precision (ON by default)
    private val privacyPrefs = appContext.getSharedPreferences("carspotter_privacy_prefs", Context.MODE_PRIVATE)
    private val _approximatePublicLocation = MutableStateFlow(
        privacyPrefs.getBoolean("approximate_public_location_$currentUserId", true)
    )
    val approximatePublicLocation: StateFlow<Boolean> = _approximatePublicLocation.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    fun setApproximatePublicLocation(enabled: Boolean) {
        _approximatePublicLocation.value = enabled
        privacyPrefs.edit()
            .putBoolean("approximate_public_location_$currentUserId", enabled)
            .apply()
    }

    // Live GPS coordinates for current user's Radar position and geotagging new spots
    private val _currentUserLocation = MutableStateFlow<SpotCoordinates?>(null)
    val currentUserLocation: StateFlow<SpotCoordinates?> = _currentUserLocation.asStateFlow()

    // Current navigation tab
    private val _currentTab = MutableStateFlow(TabDestination.SPOT)
    val currentTab: StateFlow<TabDestination> = _currentTab.asStateFlow()

    // Community sub-section (Leaderboard vs Cross-Account Search)
    private val _communitySection = MutableStateFlow(CommunitySection.STANDINGS)
    val communitySection: StateFlow<CommunitySection> = _communitySection.asStateFlow()

    // Friends sub-section (Friends Feed vs Incoming/Sent Requests)
    private val _friendsSection = MutableStateFlow(FriendsSection.FEED)
    val friendsSection: StateFlow<FriendsSection> = _friendsSection.asStateFlow()

    // Leaderboard category & timeframe filters
    private val _leaderboardCategory = MutableStateFlow(LeaderboardCategory.POINTS)
    val leaderboardCategory: StateFlow<LeaderboardCategory> = _leaderboardCategory.asStateFlow()

    private val _leaderboardTimeframe = MutableStateFlow(LeaderboardTimeframe.ALL_TIME)
    val leaderboardTimeframe: StateFlow<LeaderboardTimeframe> = _leaderboardTimeframe.asStateFlow()

    private val _isCommunityLoading = MutableStateFlow(true)
    val isCommunityLoading: StateFlow<Boolean> = _isCommunityLoading.asStateFlow()

    private val _communityRefreshTick = MutableStateFlow(0)
    private var hasActiveSpottersStream = false

    private fun <T> Flow<T>.retryTransient(maxRetries: Int = 3): Flow<T> =
        retryWhen { cause, attempt ->
            if (cause is CancellationException) throw cause
            Log.w(TAG, "Firestore stream retry #$attempt: ${cause.message}")
            if (attempt < maxRetries) {
                delay(1200L * (attempt + 1))
                true
            } else {
                false
            }
        }

    // Player Search State
    private val _playerSearchQuery = MutableStateFlow("")
    val playerSearchQuery: StateFlow<String> = _playerSearchQuery.asStateFlow()

    // Live User Wallet, Tier & Daily Snap Quota scoped to currentUserId
    val userWallet: StateFlow<UserWallet> = firestoreService.observeUserWallet(currentUserId)
        .retryTransient()
        .catch { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "Wallet listener error: ${e.message}", e)
            emit(UserWallet(userId = currentUserId, quotaDate = SpotEconomyConfig.currentQuotaDate()))
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            UserWallet(userId = currentUserId, quotaDate = SpotEconomyConfig.currentQuotaDate())
        )

    // Live Cloud Garage scoped strictly to currentUserId
    val allSpots: StateFlow<List<CarSpot>> = firestoreService.observeUserGarage(currentUserId)
        .retryTransient()
        .catch { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "Garage listener error: ${e.message}", e)
            if (isSessionStillActive()) {
                _syncError.value = e.localizedMessage ?: "Failed syncing garage"
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live Public Sightings across ALL accounts for the Esri ArcGIS / OSM Radar
    private val publicSightings: StateFlow<List<RadarSighting>> = firestoreService.observePublicSightings(currentUserId)
        .retryTransient()
        .catch { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "Public sightings listener error: ${e.message}", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Merged Radar Sightings (yours with local photo support + other accounts' public sightings)
    val radarSightings: StateFlow<List<RadarSighting>> = combine(
        allSpots,
        publicSightings
    ) { mySpots, pubSightings ->
        val myName = FirestoreCollectionService.sanitizeDisplayName(userDisplayName)
        val myHandle = FirestoreCollectionService.buildPublicHandle(myName, currentUserId)
        val merged = LinkedHashMap<String, RadarSighting>()
        pubSightings.forEach { sighting ->
            merged[sighting.carSpot.id] = sighting
        }
        mySpots.forEach { spot ->
            merged[spot.id] = RadarSighting(
                carSpot = spot,
                spotterUserId = currentUserId,
                spotterName = myName,
                spotterHandle = myHandle,
                spotterAvatarUrl = userAvatarUrl,
                isOwnSpot = true
            )
        }
        merged.values.sortedByDescending { it.carSpot.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live Public Spotters Directory (auto-retries transient failures & supports manual refresh)
    @OptIn(ExperimentalCoroutinesApi::class)
    val publicSpotters: StateFlow<List<SpotterProfile>> = _communityRefreshTick
        .flatMapLatest {
            firestoreService.observePublicSpotters()
                .onEach {
                    hasActiveSpottersStream = true
                    _isCommunityLoading.value = false
                }
                .retryWhen { cause, attempt ->
                    if (cause is CancellationException) throw cause
                    Log.w(TAG, "Public spotters listener retry #$attempt: ${cause.message}")
                    if (attempt < 3) {
                        delay(1200L * (attempt + 1))
                        true
                    } else {
                        false
                    }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    hasActiveSpottersStream = false
                    Log.e(TAG, "Public spotters listener error: ${e.message}", e)
                    _isCommunityLoading.value = false
                    if (isSessionStillActive()) {
                        _syncError.value = e.localizedMessage ?: "Failed loading community spotters"
                    }
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live Accepted Mutual Friends UIDs scoped to currentUserId
    val friendIds: StateFlow<Set<String>> = firestoreService.observeFriendIds(currentUserId)
        .retryTransient()
        .catch { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "Friends listener error: ${e.message}", e)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Live Incoming Friend Requests addressed to currentUserId
    val incomingFriendRequests: StateFlow<List<FriendRequest>> =
        firestoreService.observeIncomingFriendRequests(currentUserId)
            .retryTransient()
            .catch { e ->
                if (e is CancellationException) throw e
                Log.e(TAG, "Incoming friend requests listener error: ${e.message}", e)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live Outgoing Friend Requests sent by currentUserId
    val outgoingFriendRequests: StateFlow<List<FriendRequest>> =
        firestoreService.observeOutgoingFriendRequests(currentUserId)
            .retryTransient()
            .catch { e ->
                if (e is CancellationException) throw e
                Log.e(TAG, "Outgoing friend requests listener error: ${e.message}", e)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtering & Sorting state for Garage / Collection
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedBrandFilter = MutableStateFlow("All")
    val selectedBrandFilter = _selectedBrandFilter.asStateFlow()

    private val _selectedTierFilter = MutableStateFlow<RarityTier?>(null)
    val selectedTierFilter = _selectedTierFilter.asStateFlow()

    private val _selectedSortOrder = MutableStateFlow(SortOrder.POINTS_DESC)
    val selectedSortOrder = _selectedSortOrder.asStateFlow()

    val filteredSpots: StateFlow<List<CarSpot>> = combine(
        allSpots,
        _searchQuery,
        _selectedBrandFilter,
        _selectedTierFilter,
        _selectedSortOrder
    ) { spots, query, brand, tier, sort ->
        spots.filter { spot ->
            val matchesQuery = query.isBlank() ||
                spot.make.contains(query, ignoreCase = true) ||
                spot.model.contains(query, ignoreCase = true) ||
                spot.locationName.contains(query, ignoreCase = true)
            val matchesBrand = brand == "All" || spot.make.equals(brand, ignoreCase = true)
            val matchesTier = tier == null || spot.rarityTier == tier
            matchesQuery && matchesBrand && matchesTier
        }.sortedWith { a, b ->
            when (sort) {
                SortOrder.POINTS_DESC -> b.pointsAwarded.compareTo(a.pointsAwarded)
                SortOrder.DATE_DESC -> b.timestamp.compareTo(a.timestamp)
                SortOrder.HORSEPOWER_DESC -> b.horsepower.compareTo(a.horsepower)
                SortOrder.SPEED_DESC -> b.topSpeedMph.compareTo(a.topSpeedMph)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Camera Scanning & AI State
    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _scanningStepText = MutableStateFlow("Aligning optical targeting...")
    val scanningStepText: StateFlow<String> = _scanningStepText.asStateFlow()

    private val _latestRecognitionResult = MutableStateFlow<RecognitionResult?>(null)
    val latestRecognitionResult: StateFlow<RecognitionResult?> = _latestRecognitionResult.asStateFlow()

    private val _latestCapturedBitmap = MutableStateFlow<Bitmap?>(null)
    val latestCapturedBitmap: StateFlow<Bitmap?> = _latestCapturedBitmap.asStateFlow()

    private var latestCapturedPhotoUri: String? = null

    private val _showTrophyRevealDialog = MutableStateFlow(false)
    val showTrophyRevealDialog: StateFlow<Boolean> = _showTrophyRevealDialog.asStateFlow()

    private val _inspectedSighting = MutableStateFlow<RadarSighting?>(null)
    val inspectedSighting: StateFlow<RadarSighting?> = _inspectedSighting.asStateFlow()

    val totalScore: StateFlow<Int> = allSpots
        .map { spots -> spots.sumOf { it.pointsAwarded } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val leaderboard: StateFlow<List<LeaderboardEntry>> = combine(
        combine(publicSpotters, publicSightings, allSpots) { spotters, sightings, mySpots ->
            Triple(spotters, sightings, mySpots)
        },
        _leaderboardCategory,
        _leaderboardTimeframe
    ) { (spotters, pubSightings, mySpots), category, timeframe ->
        val windowStartMs = computeTimeframeStartMillis(timeframe)
        val myName = FirestoreCollectionService.sanitizeDisplayName(userDisplayName)
        val myHandle = FirestoreCollectionService.buildPublicHandle(myName, currentUserId)

        val otherSightingsByUser = pubSightings
            .filter { it.spotterUserId != currentUserId }
            .groupBy { it.spotterUserId }

        val entriesMap = LinkedHashMap<String, LeaderboardEntry>()

        // Real other accounts
        spotters
            .filter { it.userId != currentUserId }
            .forEach { sp ->
                val userWindowSpots = otherSightingsByUser[sp.userId]
                    .orEmpty()
                    .filter { it.carSpot.timestamp >= windowStartMs }

                val score: Int
                val carsCount: Int
                val uniqueCount: Int
                val topHp: Int
                val topCarName: String

                if (timeframe == LeaderboardTimeframe.ALL_TIME) {
                    score = sp.totalScore
                    carsCount = sp.totalSpotsCount
                    uniqueCount = sp.uniqueSpotsCount
                    topHp = sp.topHorsepower
                    topCarName = sp.topCar.ifBlank { "No Spots Yet" }
                } else {
                    score = userWindowSpots.sumOf { it.carSpot.pointsAwarded }
                    carsCount = userWindowSpots.size
                    uniqueCount = userWindowSpots
                        .map { "${it.carSpot.make.lowercase()}_${it.carSpot.model.lowercase()}" }
                        .distinct()
                        .size
                    val topVehicle = userWindowSpots.maxByOrNull { it.carSpot.horsepower }
                        ?: userWindowSpots.maxByOrNull { it.carSpot.pointsAwarded }
                    topHp = topVehicle?.carSpot?.horsepower ?: 0
                    topCarName = topVehicle?.let {
                        "${it.carSpot.year} ${it.carSpot.make} ${it.carSpot.model}".trim()
                    } ?: "No Spots Yet"
                }

                entriesMap[sp.userId] = LeaderboardEntry(
                    userId = sp.userId,
                    rank = 0,
                    username = sp.username,
                    handle = sp.handle,
                    totalScore = score,
                    totalCars = carsCount,
                    uniqueSpots = uniqueCount,
                    topHorsepower = topHp,
                    topCar = topCarName,
                    isCurrentUser = false,
                    badge = FirestoreCollectionService.computeRankTitle(sp.totalScore),
                    avatarUrl = sp.avatarUrl
                )
            }

        // Current authenticated user computed directly from live garage
        val myWindowSpots = mySpots.filter { it.timestamp >= windowStartMs }
        val myWindowScore = myWindowSpots.sumOf { it.pointsAwarded }
        val myWindowCars = myWindowSpots.size
        val myWindowUnique = myWindowSpots
            .map { "${it.make.lowercase()}_${it.model.lowercase()}" }
            .distinct()
            .size
        val myTopVehicle = myWindowSpots.maxByOrNull { it.horsepower }
            ?: myWindowSpots.maxByOrNull { it.pointsAwarded }
        val myTopHp = myTopVehicle?.horsepower ?: 0
        val myTopCarName = myTopVehicle?.let { "${it.year} ${it.make} ${it.model}".trim() } ?: "No Spots Yet"

        entriesMap[currentUserId] = LeaderboardEntry(
            userId = currentUserId,
            rank = 0,
            username = myName,
            handle = myHandle,
            totalScore = myWindowScore,
            totalCars = myWindowCars,
            uniqueSpots = myWindowUnique,
            topHorsepower = myTopHp,
            topCar = myTopCarName,
            isCurrentUser = true,
            badge = FirestoreCollectionService.computeRankTitle(mySpots.sumOf { it.pointsAwarded }),
            avatarUrl = userAvatarUrl
        )

        val comparator = when (category) {
            LeaderboardCategory.POINTS ->
                compareByDescending<LeaderboardEntry> { it.totalScore }
                    .thenByDescending { it.totalCars }
                    .thenByDescending { it.uniqueSpots }
            LeaderboardCategory.CARS_SNAPPED ->
                compareByDescending<LeaderboardEntry> { it.totalCars }
                    .thenByDescending { it.totalScore }
                    .thenByDescending { it.uniqueSpots }
            LeaderboardCategory.UNIQUE_MODELS ->
                compareByDescending<LeaderboardEntry> { it.uniqueSpots }
                    .thenByDescending { it.totalScore }
                    .thenByDescending { it.totalCars }
            LeaderboardCategory.MAX_HORSEPOWER ->
                compareByDescending<LeaderboardEntry> { it.topHorsepower }
                    .thenByDescending { it.totalScore }
                    .thenByDescending { it.totalCars }
        }

        entriesMap.values
            .sortedWith(comparator)
            .mapIndexed { index, entry -> entry.copy(rank = index + 1) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfile: StateFlow<UserProfile> = combine(
        publicSpotters,
        allSpots,
        totalScore
    ) { spotters, spots, score ->
        val name = FirestoreCollectionService.sanitizeDisplayName(userDisplayName)
        val handle = FirestoreCollectionService.buildPublicHandle(name, currentUserId)
        val uniqueModels = spots.map { "${it.make}_${it.model}" }.distinct().size
        val globalStandings = buildMap<String, Int> {
            spotters.forEach { put(it.userId, it.totalScore) }
            put(currentUserId, score)
        }
        val rankPosition = globalStandings.entries
            .sortedByDescending { it.value }
            .indexOfFirst { it.key == currentUserId }
            .let { if (it >= 0) it + 1 else 1 }
        UserProfile(
            id = currentUserId,
            username = name,
            handle = handle,
            avatarUrl = userAvatarUrl,
            totalScore = score,
            rankTitle = FirestoreCollectionService.computeRankTitle(score),
            uniqueSpotsCount = uniqueModels,
            totalSpotsCount = spots.size,
            globalRank = rankPosition
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserProfile(
            id = currentUserId,
            username = FirestoreCollectionService.sanitizeDisplayName(userDisplayName),
            handle = FirestoreCollectionService.buildPublicHandle(
                FirestoreCollectionService.sanitizeDisplayName(userDisplayName),
                currentUserId
            ),
            avatarUrl = userAvatarUrl
        )
    )

    val searchResults: StateFlow<List<PlayerSearchResult>> = combine(
        combine(publicSpotters, friendIds, incomingFriendRequests, outgoingFriendRequests) { spotters, friends, incoming, outgoing ->
            Quadruple(spotters, friends, incoming, outgoing)
        },
        radarSightings,
        _playerSearchQuery
    ) { (spotters, myFriends, incoming, outgoing), sightings, rawQuery ->
        val query = rawQuery.trim()
        val normalizedQuery = query.removePrefix("@").trim()
        val sightingsByUser = sightings.groupBy { it.spotterUserId }
        val incomingSenderIds = incoming.map { it.senderId }.toSet()
        val outgoingReceiverIds = outgoing.map { it.receiverId }.toSet()

        spotters
            .filter { it.userId != currentUserId }
            .filter { sp ->
                if (query.isBlank()) {
                    true
                } else {
                    val handleBody = sp.handle.removePrefix("@")
                    val userSightings = sightingsByUser[sp.userId].orEmpty()
                    sp.username.contains(query, ignoreCase = true) ||
                        sp.handle.contains(query, ignoreCase = true) ||
                        (normalizedQuery.isNotEmpty() && handleBody.contains(normalizedQuery, ignoreCase = true)) ||
                        sp.topCar.contains(query, ignoreCase = true) ||
                        sp.rankTitle.contains(query, ignoreCase = true) ||
                        sp.recentSpots.any { it.carName.contains(query, ignoreCase = true) } ||
                        userSightings.any { s ->
                            "${s.carSpot.year} ${s.carSpot.make} ${s.carSpot.model}".contains(query, ignoreCase = true)
                        }
                }
            }
            .map { sp ->
                val status = when {
                    myFriends.contains(sp.userId) -> FriendRelationStatus.FRIENDS
                    incomingSenderIds.contains(sp.userId) -> FriendRelationStatus.REQUEST_RECEIVED
                    outgoingReceiverIds.contains(sp.userId) -> FriendRelationStatus.REQUEST_SENT
                    else -> FriendRelationStatus.NONE
                }
                PlayerSearchResult(
                    id = sp.userId,
                    username = sp.username,
                    handle = sp.handle,
                    avatarUrl = sp.avatarUrl,
                    rankTitle = sp.rankTitle,
                    totalScore = sp.totalScore,
                    spotsCount = sp.totalSpotsCount,
                    topCar = sp.topCar.ifBlank { "No Spots Yet" },
                    topHorsepower = sp.topHorsepower,
                    topSpeedMph = sp.topSpeedMph,
                    friendStatus = status,
                    isFriend = status == FriendRelationStatus.FRIENDS
                )
            }
            .sortedWith(
                compareByDescending<PlayerSearchResult> { it.friendStatus == FriendRelationStatus.REQUEST_RECEIVED }
                    .thenByDescending { it.isFriend }
                    .thenByDescending { it.totalScore }
            )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val addedFriends: StateFlow<List<SpotterProfile>> = combine(
        publicSpotters,
        friendIds
    ) { spotters, myFriends ->
        spotters.filter { myFriends.contains(it.userId) }
            .sortedByDescending { it.totalScore }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendsFeed: StateFlow<List<FriendActivity>> = combine(
        publicSpotters,
        friendIds
    ) { spotters, myFriends ->
        spotters
            .filter { myFriends.contains(it.userId) }
            .flatMap { friend ->
                friend.recentSpots.map { spot ->
                    FriendActivity(
                        id = "${friend.userId}_${spot.id}",
                        friendId = friend.userId,
                        username = friend.username,
                        handle = friend.handle,
                        avatarUrl = friend.avatarUrl,
                        carName = spot.carName,
                        rarityTier = spot.rarityTier,
                        pointsEarned = spot.pointsEarned,
                        location = spot.locationName.ifBlank { "Location Private" },
                        timeAgo = formatRelativeTime(spot.timestamp),
                        friendTopCar = friend.topCar.ifBlank { spot.carName },
                        friendTopHorsepower = if (friend.topHorsepower > 0) friend.topHorsepower else spot.horsepower,
                        friendTopSpeedMph = if (friend.topSpeedMph > 0) friend.topSpeedMph else spot.topSpeedMph,
                        isVerified = spot.isVerified
                    ) to spot.timestamp
                }
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshCommunity()
        viewModelScope.launch {
            firestoreService.ensureUserWallet(currentUserId)
        }
        viewModelScope.launch {
            // Defer non-visual startup IPC so the first window frame completes SurfaceSyncGroup cleanly
            delay(400L)
            warmUpAi()
            refreshUserLocation()
        }
    }

    fun openPassShop() {
        _showPassShopSheet.value = true
    }

    fun dismissPassShop() {
        _showPassShopSheet.value = false
    }

    fun clearShopMessage() {
        _shopMessage.value = null
    }

    fun buySnapBoosterWithCoins(pack: SnapBoosterPack) {
        if (_shopActionBusy.value) return
        viewModelScope.launch {
            _shopActionBusy.value = true
            val result = firestoreService.purchaseSnapBoosterWithCoins(currentUserId, pack)
            _shopActionBusy.value = false
            result.onSuccess {
                _shopMessage.value = "Unlocked +${pack.extraSnaps} extra ${if (pack.extraSnaps == 1) "snap" else "snaps"} for today!"
            }.onFailure { e ->
                _shopMessage.value = e.localizedMessage ?: "Not enough Spot Coins"
            }
        }
    }

    fun refreshCommunity() {
        viewModelScope.launch {
            if (!hasActiveSpottersStream && publicSpotters.value.isEmpty()) {
                _isCommunityLoading.value = true
            }
            try {
                firestoreService.ensureSpotterProfile(
                    userId = currentUserId,
                    displayName = userDisplayName,
                    avatarUrl = userAvatarUrl
                )
                if (!hasActiveSpottersStream) {
                    _communityRefreshTick.value += 1
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed syncing spotter profile: ${e.message}", e)
                if (isSessionStillActive()) {
                    _syncError.value = e.localizedMessage ?: "Failed syncing community profile"
                }
            } finally {
                _isCommunityLoading.value = false
            }
        }
    }

    fun refreshUserLocation() {
        viewModelScope.launch {
            val coords = LocationHelper.getCurrentSpotLocation(appContext)
            if (coords != null) {
                _currentUserLocation.value = coords
            }
        }
    }

    fun clearSyncError() {
        _syncError.value = null
    }

    fun setTab(tab: TabDestination) {
        _currentTab.value = tab
    }

    fun setCommunitySection(section: CommunitySection) {
        _communitySection.value = section
    }

    fun setFriendsSection(section: FriendsSection) {
        _friendsSection.value = section
    }

    fun setLeaderboardCategory(category: LeaderboardCategory) {
        _leaderboardCategory.value = category
    }

    fun setLeaderboardTimeframe(timeframe: LeaderboardTimeframe) {
        _leaderboardTimeframe.value = timeframe
    }

    fun navigateToCommunitySearch() {
        _communitySection.value = CommunitySection.SEARCH
        _currentTab.value = TabDestination.COMMUNITY
    }

    fun navigateToFriendRequests() {
        _friendsSection.value = FriendsSection.REQUESTS
        _currentTab.value = TabDestination.FRIENDS
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setBrandFilter(brand: String) {
        _selectedBrandFilter.value = brand
    }

    fun setTierFilter(tier: RarityTier?) {
        _selectedTierFilter.value = tier
    }

    fun setSortOrder(order: SortOrder) {
        _selectedSortOrder.value = order
    }

    fun setPlayerSearchQuery(query: String) {
        _playerSearchQuery.value = query
    }

    private val pendingFriendUpdates = mutableSetOf<String>()

    fun sendFriendRequest(playerId: String) {
        if (playerId.isBlank() || playerId == currentUserId) return
        if (!pendingFriendUpdates.add(playerId)) return
        val targetProfile = publicSpotters.value.firstOrNull { it.userId == playerId }
        viewModelScope.launch {
            try {
                firestoreService.sendFriendRequest(
                    senderId = currentUserId,
                    receiverId = playerId,
                    senderName = userDisplayName,
                    senderAvatarUrl = userAvatarUrl,
                    receiverName = targetProfile?.username,
                    receiverHandle = targetProfile?.handle,
                    receiverAvatarUrl = targetProfile?.avatarUrl
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed sending friend request to $playerId: ${e.message}", e)
                if (isSessionStillActive()) {
                    _syncError.value = e.localizedMessage ?: "Failed sending friend request"
                }
            } finally {
                pendingFriendUpdates.remove(playerId)
            }
        }
    }

    fun cancelFriendRequest(playerId: String) {
        if (playerId.isBlank() || playerId == currentUserId) return
        if (!pendingFriendUpdates.add(playerId)) return
        viewModelScope.launch {
            try {
                firestoreService.cancelFriendRequest(currentUserId, playerId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed cancelling friend request to $playerId: ${e.message}", e)
                if (isSessionStillActive()) {
                    _syncError.value = e.localizedMessage ?: "Failed cancelling friend request"
                }
            } finally {
                pendingFriendUpdates.remove(playerId)
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        val senderId = request.senderId
        if (request.id.isBlank() || senderId.isBlank() || senderId == currentUserId) return
        if (!pendingFriendUpdates.add(senderId)) return
        viewModelScope.launch {
            try {
                firestoreService.acceptFriendRequest(
                    requestId = request.id,
                    currentUserId = currentUserId,
                    senderId = senderId
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed accepting friend request ${request.id}: ${e.message}", e)
                if (isSessionStillActive()) {
                    _syncError.value = e.localizedMessage ?: "Failed accepting friend request"
                }
            } finally {
                pendingFriendUpdates.remove(senderId)
            }
        }
    }

    fun acceptFriendRequestFromUser(senderId: String) {
        val req = incomingFriendRequests.value.firstOrNull { it.senderId == senderId } ?: return
        acceptFriendRequest(req)
    }

    fun declineFriendRequest(request: FriendRequest) {
        if (request.id.isBlank()) return
        if (!pendingFriendUpdates.add(request.senderId)) return
        viewModelScope.launch {
            try {
                firestoreService.declineFriendRequest(
                    requestId = request.id,
                    currentUserId = currentUserId
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed declining friend request ${request.id}: ${e.message}", e)
                if (isSessionStillActive()) {
                    _syncError.value = e.localizedMessage ?: "Failed declining friend request"
                }
            } finally {
                pendingFriendUpdates.remove(request.senderId)
            }
        }
    }

    fun removeFriend(friendId: String) {
        if (friendId.isBlank() || friendId == currentUserId) return
        if (!pendingFriendUpdates.add(friendId)) return
        viewModelScope.launch {
            try {
                firestoreService.removeFriend(currentUserId, friendId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed removing friend $friendId: ${e.message}", e)
                if (isSessionStillActive()) {
                    _syncError.value = e.localizedMessage ?: "Failed removing friend"
                }
            } finally {
                pendingFriendUpdates.remove(friendId)
            }
        }
    }

    private fun isSessionStillActive(): Boolean {
        return try {
            if (com.google.firebase.FirebaseApp.getApps(appContext).isEmpty()) {
                true
            } else {
                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid == currentUserId
            }
        } catch (_: Exception) {
            true
        }
    }

    fun inspectCar(car: CarSpot?) {
        if (car == null) {
            _inspectedSighting.value = null
        } else {
            val myName = FirestoreCollectionService.sanitizeDisplayName(userDisplayName)
            val myHandle = FirestoreCollectionService.buildPublicHandle(myName, currentUserId)
            _inspectedSighting.value = RadarSighting(
                carSpot = car,
                spotterUserId = currentUserId,
                spotterName = myName,
                spotterHandle = myHandle,
                spotterAvatarUrl = userAvatarUrl,
                isOwnSpot = true
            )
        }
    }

    fun inspectSighting(sighting: RadarSighting?) {
        _inspectedSighting.value = sighting
    }

    private fun deleteLocalPhotoIfInternal(photoUri: String?) {
        if (photoUri.isNullOrBlank() || photoUri.startsWith("res:") || photoUri.startsWith("content://")) return
        try {
            val rawPath = if (photoUri.startsWith("file://")) android.net.Uri.parse(photoUri).path else photoUri
            if (rawPath.isNullOrBlank()) return
            val file = File(rawPath).canonicalFile
            val internalDir = appContext.filesDir.canonicalFile
            if (file.path.startsWith(internalDir.path + File.separator) &&
                file.name.startsWith("carspot_") &&
                file.name.endsWith(".jpg") &&
                file.exists()
            ) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting local photo file: ${e.message}")
        }
    }

    private fun deleteAllLocalCarPhotos() {
        try {
            appContext.filesDir.listFiles()?.forEach { file ->
                if (file.isFile && file.name.startsWith("carspot_") && file.name.endsWith(".jpg")) {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed cleaning local car photos: ${e.message}")
        }
    }

    fun deleteAccountData(onReadyForAuthDeletion: () -> Unit, onError: (String) -> Unit) {
        if (_isDeletingAccount.value) return
        _isDeletingAccount.value = true
        viewModelScope.launch {
            val result = firestoreService.deleteAllUserData(currentUserId)
            deleteAllLocalCarPhotos()
            _isDeletingAccount.value = false
            result
                .onSuccess { onReadyForAuthDeletion() }
                .onFailure { e ->
                    onError(e.localizedMessage ?: "Failed deleting cloud account data")
                }
        }
    }

    fun finishAccountDeletionAttempt() {
        _isDeletingAccount.value = false
    }

    fun dismissTrophyDialog() {
        val lastResult = _latestRecognitionResult.value
        val lastUri = latestCapturedPhotoUri
        if (lastResult != null && !lastResult.isSuccess) {
            deleteLocalPhotoIfInternal(lastUri)
        }
        _showTrophyRevealDialog.value = false
        _latestRecognitionResult.value = null
        _latestCapturedBitmap.value = null
        latestCapturedPhotoUri = null
    }

    fun deleteCar(car: CarSpot) {
        viewModelScope.launch {
            runCatching {
                firestoreService.deleteCarSpotFromFirestore(
                    userId = currentUserId,
                    spotId = car.id,
                    displayName = userDisplayName,
                    avatarUrl = userAvatarUrl
                )
            }.onSuccess {
                deleteLocalPhotoIfInternal(car.photoUri)
            }.onFailure { e ->
                Log.e(TAG, "Failed deleting car ${car.id}: ${e.message}", e)
                _syncError.value = e.localizedMessage ?: "Failed removing vehicle"
            }
            if (_inspectedSighting.value?.carSpot?.id == car.id) {
                _inspectedSighting.value = null
            }
        }
    }

    private var isCaptureInProgress = false
    private var lastCaptureAttemptMs: Long = 0L
    private var consecutiveAiFailures: Int = 0
    private var aiBackoffUntilMs: Long = 0L

    private fun checkScanRateLimit(): String? {
        val now = System.currentTimeMillis()
        if (now < aiBackoffUntilMs) {
            val secondsLeft = ((aiBackoffUntilMs - now) + 999L) / 1000L
            return "Service busy — please wait ${secondsLeft}s before scanning again."
        }
        val cooldownRemaining = (lastCaptureAttemptMs + CAPTURE_COOLDOWN_MS) - now
        if (lastCaptureAttemptMs > 0L && cooldownRemaining > 0L) {
            val secondsLeft = (cooldownRemaining + 999L) / 1000L
            return "Please wait ${secondsLeft}s before scanning another car."
        }
        return null
    }

    fun warmUpAi() {
        viewModelScope.launch {
            recognitionEngine.warmUp()
        }
    }

    fun beginCapture(): Boolean {
        if (isCaptureInProgress || _isAnalyzing.value) return false
        val rateLimitMsg = checkScanRateLimit()
        if (rateLimitMsg != null) {
            _syncError.value = rateLimitMsg
            return false
        }
        if (userWallet.value.remainingSnapsToday <= 0) {
            _shopMessage.value = "Daily snap limit reached! Unlock extra snaps with earned Spot Coins or come back tomorrow."
            _showPassShopSheet.value = true
            return false
        }
        isCaptureInProgress = true
        _isAnalyzing.value = true
        _scanningStepText.value = "Capturing optical frame..."
        return true
    }

    fun snapCar(photoUri: String? = null, bitmap: Bitmap? = null, captureError: String? = null) {
        if (_isAnalyzing.value && !isCaptureInProgress) return
        isCaptureInProgress = false
        if (captureError == null && userWallet.value.remainingSnapsToday <= 0) {
            _isAnalyzing.value = false
            _shopMessage.value = "Daily snap limit reached! Unlock extra snaps with earned Spot Coins or come back tomorrow."
            _showPassShopSheet.value = true
            return
        }
        _latestCapturedBitmap.value = bitmap
        latestCapturedPhotoUri = photoUri
        viewModelScope.launch {
            if (captureError != null && photoUri == null && bitmap == null) {
                _isAnalyzing.value = false
                _latestRecognitionResult.value = RecognitionResult(
                    carSpot = null,
                    antiCheatResult = AntiCheatResult(
                        isAuthentic = false,
                        confidence = 1.0f,
                        verdict = "CAMERA CAPTURE ERROR",
                        details = captureError,
                        detectionFlags = listOf("Hardware Shutter Glitch")
                    ),
                    isSuccess = false,
                    status = RecognitionStatus.AI_SERVICE_ERROR,
                    errorMessage = captureError
                )
                _showTrophyRevealDialog.value = true
                return@launch
            }

            runVehicleAnalysis(photoUri = photoUri, bitmap = bitmap)
        }
    }

    fun retryLastAnalysis() {
        if (_isAnalyzing.value) return
        val rateLimitMsg = checkScanRateLimit()
        if (rateLimitMsg != null) {
            _syncError.value = rateLimitMsg
            return
        }
        if (userWallet.value.remainingSnapsToday <= 0) {
            _showPassShopSheet.value = true
            return
        }
        val uri = latestCapturedPhotoUri
        val bmp = _latestCapturedBitmap.value
        if (uri == null && bmp == null) {
            dismissTrophyDialog()
            return
        }
        _showTrophyRevealDialog.value = false
        viewModelScope.launch {
            runVehicleAnalysis(photoUri = uri, bitmap = bmp)
        }
    }

    private suspend fun runVehicleAnalysis(photoUri: String?, bitmap: Bitmap?) {
        lastCaptureAttemptMs = System.currentTimeMillis()
        _isAnalyzing.value = true
        _scanningStepText.value = "Identifying vehicle with Gemini AI..."

        val locationDeferred = viewModelScope.async {
            LocationHelper.getCurrentSpotLocation(appContext) ?: _currentUserLocation.value
        }

        val statusUpdater = viewModelScope.launch {
            delay(4_500L)
            _scanningStepText.value = "Verifying authenticity & trim specs..."
            delay(10_000L)
            _scanningStepText.value = "Still working — waiting on network response..."
        }

        val rawResult = try {
            recognitionEngine.analyzeVehicleImage(
                photoUri = photoUri,
                capturedBitmap = bitmap
            )
        } finally {
            statusUpdater.cancel()
        }

        val coords = locationDeferred.await()
        if (coords != null) {
            _currentUserLocation.value = coords
        }

        val validCoords = coords?.takeIf { it.latitude != 0.0 || it.longitude != 0.0 }
        val hasGpsCoords = validCoords != null
        val spotToSave = if (rawResult.isSuccess && rawResult.carSpot != null) {
            if (validCoords != null) {
                rawResult.carSpot.copy(
                    latitude = validCoords.latitude,
                    longitude = validCoords.longitude,
                    locationName = validCoords.locationName
                )
            } else {
                rawResult.carSpot.copy(
                    latitude = 0.0,
                    longitude = 0.0,
                    locationName = if (LocationHelper.hasLocationPermission(appContext)) "GPS Unavailable" else "Location Off"
                )
            }
        } else {
            null
        }

        if (rawResult.isSuccess && spotToSave != null) {
            consecutiveAiFailures = 0
            aiBackoffUntilMs = 0L
            _scanningStepText.value = "Saving spot & updating rewards..."
            val consumeOutcome = firestoreService.consumeSnapAndAwardCoins(currentUserId, spotToSave.rarityTier)
            if (consumeOutcome.isFailure) {
                val err = consumeOutcome.exceptionOrNull()
                _isAnalyzing.value = false
                if (err is DailySnapLimitReachedException) {
                    deleteLocalPhotoIfInternal(photoUri)
                    latestCapturedPhotoUri = null
                    _latestCapturedBitmap.value = null
                    _shopMessage.value = err.message
                    _showPassShopSheet.value = true
                    return
                }
                Log.e(TAG, "Failed updating snap quota & coins: ${err?.message}", err)
                val warnMsg = "Could not sync snap quota or coins right now. Check your connection and retry."
                _syncError.value = warnMsg
                _latestRecognitionResult.value = rawResult.copy(
                    carSpot = spotToSave,
                    coinsAwarded = 0,
                    saveWarningMessage = warnMsg
                )
                _showTrophyRevealDialog.value = true
                return
            }

            val earnedCoins = consumeOutcome.getOrThrow().coinsEarned
            var saveWarning: String? = null
            val saveResult = runCatching {
                firestoreService.saveCarSpotToFirestore(
                    userId = currentUserId,
                    car = spotToSave,
                    displayName = userDisplayName,
                    avatarUrl = userAvatarUrl,
                    approximatePublicLocation = _approximatePublicLocation.value
                )
            }
            if (saveResult.isFailure) {
                val saveErr = saveResult.exceptionOrNull()
                Log.e(TAG, "Failed saving spotted car to user garage: ${saveErr?.message}", saveErr)
                saveWarning = "Snap recorded, but syncing to your cloud garage failed: ${saveErr?.localizedMessage ?: "Network error"}."
                _syncError.value = saveWarning
            } else if (!hasGpsCoords) {
                saveWarning = "Saved to your Garage without GPS — this spot won't appear on the Radar map until location is enabled."
                _syncError.value = saveWarning
            }

            _latestRecognitionResult.value = rawResult.copy(
                carSpot = spotToSave,
                coinsAwarded = earnedCoins,
                saveWarningMessage = saveWarning
            )
            _isAnalyzing.value = false
            _showTrophyRevealDialog.value = true
        } else {
            if (rawResult.status == RecognitionStatus.NETWORK_OR_TIMEOUT ||
                rawResult.status == RecognitionStatus.AI_SERVICE_ERROR
            ) {
                consecutiveAiFailures += 1
                val shift = (consecutiveAiFailures - 1).coerceIn(0, 4)
                val backoffMs = minOf(AI_BACKOFF_MAX_MS, AI_BACKOFF_BASE_MS * (1L shl shift))
                aiBackoffUntilMs = System.currentTimeMillis() + backoffMs
            } else {
                consecutiveAiFailures = 0
                aiBackoffUntilMs = 0L
            }
            // Immediately remove rejected / non-vehicle JPEGs; keep photo on network/service errors so Retry works
            if (rawResult.status == RecognitionStatus.REJECTED_CHEAT ||
                rawResult.status == RecognitionStatus.NO_VEHICLE
            ) {
                deleteLocalPhotoIfInternal(photoUri)
                latestCapturedPhotoUri = null
            }
            _latestRecognitionResult.value = rawResult
            _isAnalyzing.value = false
            _showTrophyRevealDialog.value = true
        }
    }

    private fun formatRelativeTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Recently"
        val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> "${days / 7}w ago"
        }
    }

    private fun computeTimeframeStartMillis(timeframe: LeaderboardTimeframe): Long {
        if (timeframe == LeaderboardTimeframe.ALL_TIME) return 0L
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        when (timeframe) {
            LeaderboardTimeframe.MONTHLY -> cal.set(Calendar.DAY_OF_MONTH, 1)
            LeaderboardTimeframe.YEARLY -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
            }
            LeaderboardTimeframe.ALL_TIME -> Unit
        }
        return cal.timeInMillis
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
