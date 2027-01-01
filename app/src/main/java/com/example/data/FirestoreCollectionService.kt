package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.model.CarSpot
import com.example.model.FriendRequest
import com.example.model.FriendRequestStatus
import com.example.model.MembershipTier
import com.example.model.RadarSighting
import com.example.model.RarityTier
import com.example.model.RecentSpotSummary
import com.example.model.SnapBoosterPack
import com.example.model.SpotEconomyConfig
import com.example.model.SpotterProfile
import com.example.model.UserWallet
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

data class SnapConsumeOutcome(
    val wallet: UserWallet,
    val coinsEarned: Int
)

class DailySnapLimitReachedException(
    message: String = "Daily snap limit reached! Unlock extra snaps with earned Spot Coins or come back tomorrow."
) : IllegalStateException(message)

private const val TAG = "FirestoreService"

class FirestoreCollectionService(
    private val firestore: FirebaseFirestore
) {
    private val backfilledUsers = ConcurrentHashMap.newKeySet<String>()
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun userWalletDoc(userId: String) =
        firestore.collection("users").document(userId)

    private fun userGarageCollection(userId: String) =
        firestore.collection("users").document(userId).collection("car_spots")

    private fun userFriendsCollection(userId: String) =
        firestore.collection("users").document(userId).collection("friends")

    private fun spotterDoc(userId: String) =
        firestore.collection("spotters").document(userId)

    private fun publicSightingDoc(sightingId: String) =
        firestore.collection("public_sightings").document(sightingId)

    private fun friendRequestsCollection() =
        firestore.collection("friend_requests")

    private fun friendRequestDoc(requestId: String) =
        friendRequestsCollection().document(requestId)

    /**
     * Real-time snapshot listener for the authenticated user's tier, Spot Coins, and daily snap quota.
     */
    fun observeUserWallet(userId: String): Flow<UserWallet> = callbackFlow {
        if (userId.isBlank()) {
            trySend(UserWallet())
            close()
            return@callbackFlow
        }
        val registration = userWalletDoc(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val today = SpotEconomyConfig.currentQuotaDate()
                val wallet = if (snapshot != null && snapshot.exists()) {
                    snapshot.toUserWalletOrDefault(userId).normalizedForDate(today)
                } else {
                    UserWallet(userId = userId, quotaDate = today)
                }
                trySend(wallet)
            }
        awaitClose { registration.remove() }
    }

    suspend fun ensureUserWallet(userId: String): Result<UserWallet> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Authenticated userId required"))
        val path = "users/$userId"
        return try {
            val today = SpotEconomyConfig.currentQuotaDate()
            val ref = userWalletDoc(userId)
            val wallet = firestore.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists() || snap.getTimestamp("createdAt") == null || snap.getString("userId") != userId) {
                    val fresh = UserWallet(
                        userId = userId,
                        tier = MembershipTier.FREE,
                        coinBalance = SpotEconomyConfig.INITIAL_WELCOME_COINS,
                        dailySnapsUsed = 0,
                        bonusSnapsToday = 0,
                        quotaDate = today,
                        premiumSinceMs = 0L
                    )
                    tx.set(ref, buildWalletCreatePayload(fresh))
                    fresh
                } else {
                    val current = snap.toUserWalletOrDefault(userId)
                    if (current.quotaDate != today) {
                        val rolledOver = current.normalizedForDate(today)
                        tx.update(
                            ref,
                            mapOf(
                                "dailySnapsUsed" to 0,
                                "bonusSnapsToday" to 0,
                                "quotaDate" to today,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        rolledOver
                    } else {
                        current
                    }
                }
            }.await()
            Result.success(wallet)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.WRITE, path, userId)
            }
            Log.e(TAG, "ensureUserWallet failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun consumeSnapAndAwardCoins(
        userId: String,
        rarityTier: RarityTier
    ): Result<SnapConsumeOutcome> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Authenticated userId required"))
        val path = "users/$userId"
        return try {
            val today = SpotEconomyConfig.currentQuotaDate()
            val ref = userWalletDoc(userId)
            val outcome = firestore.runTransaction { tx ->
                val snap = tx.get(ref)
                val baseWallet = if (snap.exists() && snap.getTimestamp("createdAt") != null && snap.getString("userId") == userId) {
                    snap.toUserWalletOrDefault(userId).normalizedForDate(today)
                } else {
                    UserWallet(userId = userId, quotaDate = today)
                }
                if (baseWallet.dailySnapsUsed >= baseWallet.totalDailyLimit) {
                    throw DailySnapLimitReachedException()
                }
                val coinsEarned = SpotEconomyConfig.computeCoinsForSpot(rarityTier)
                val updated = baseWallet.copy(
                    coinBalance = (baseWallet.coinBalance + coinsEarned).coerceIn(0, 10_000_000),
                    dailySnapsUsed = (baseWallet.dailySnapsUsed + 1).coerceIn(0, 1000),
                    quotaDate = today
                )
                if (!snap.exists() || snap.getTimestamp("createdAt") == null || snap.getString("userId") != userId) {
                    tx.set(ref, buildWalletCreatePayload(updated))
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "coinBalance" to updated.coinBalance,
                            "dailySnapsUsed" to updated.dailySnapsUsed,
                            "bonusSnapsToday" to updated.bonusSnapsToday,
                            "quotaDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                SnapConsumeOutcome(wallet = updated, coinsEarned = coinsEarned)
            }.await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.WRITE, path, userId)
            }
            Log.e(TAG, "consumeSnapAndAwardCoins failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun purchaseSnapBoosterWithCoins(
        userId: String,
        pack: SnapBoosterPack
    ): Result<UserWallet> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Authenticated userId required"))
        val path = "users/$userId"
        return try {
            val today = SpotEconomyConfig.currentQuotaDate()
            val ref = userWalletDoc(userId)
            val updatedWallet = firestore.runTransaction { tx ->
                val snap = tx.get(ref)
                val current = if (snap.exists() && snap.getTimestamp("createdAt") != null && snap.getString("userId") == userId) {
                    snap.toUserWalletOrDefault(userId).normalizedForDate(today)
                } else {
                    UserWallet(userId = userId, quotaDate = today)
                }
                if (current.coinBalance < pack.coinCost) {
                    throw IllegalStateException("Need ${pack.coinCost - current.coinBalance} more Spot Coins for ${pack.title}")
                }
                val updated = current.copy(
                    coinBalance = (current.coinBalance - pack.coinCost).coerceAtLeast(0),
                    bonusSnapsToday = (current.bonusSnapsToday + pack.extraSnaps).coerceIn(0, 1000),
                    quotaDate = today
                )
                if (!snap.exists() || snap.getTimestamp("createdAt") == null || snap.getString("userId") != userId) {
                    tx.set(ref, buildWalletCreatePayload(updated))
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "coinBalance" to updated.coinBalance,
                            "dailySnapsUsed" to updated.dailySnapsUsed,
                            "bonusSnapsToday" to updated.bonusSnapsToday,
                            "quotaDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                updated
            }.await()
            Result.success(updatedWallet)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.WRITE, path, userId)
            }
            Log.e(TAG, "purchaseSnapBoosterWithCoins failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun buildWalletCreatePayload(wallet: UserWallet): Map<String, Any> {
        return mapOf(
            "userId" to wallet.userId,
            "tier" to MembershipTier.FREE.name,
            "coinBalance" to wallet.coinBalance.coerceIn(0, 10_000_000),
            "dailySnapsUsed" to wallet.dailySnapsUsed.coerceIn(0, 1000),
            "bonusSnapsToday" to wallet.bonusSnapsToday.coerceIn(0, 1000),
            "quotaDate" to wallet.quotaDate.ifBlank { SpotEconomyConfig.currentQuotaDate() }.take(16),
            "premiumSinceMs" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    /**
     * Real-time snapshot listener of a specific authenticated user's garage.
     */
    fun observeUserGarage(userId: String): Flow<List<CarSpot>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = userGarageCollection(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val spots = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toCarSpotOrNull() }
                    ?.sortedByDescending { it.timestamp }
                    ?: emptyList()
                trySend(spots)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Real-time snapshot listener of recent public vehicle sightings across all real accounts.
     */
    fun observePublicSightings(currentUserId: String, maxCount: Int = 500): Flow<List<RadarSighting>> = callbackFlow {
        val registration = firestore.collection("public_sightings")
            .whereEqualTo("isPublic", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val sightings = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toRadarSightingOrNull(currentUserId) }
                    ?.sortedByDescending { it.carSpot.timestamp }
                    ?.take(maxCount)
                    ?: emptyList()
                trySend(sightings)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Real-time snapshot listener of all real public non-PII Spotter profiles.
     */
    fun observePublicSpotters(): Flow<List<SpotterProfile>> = callbackFlow {
        val registration = firestore.collection("spotters")
            .whereEqualTo("isPublicProfile", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val spotters = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toSpotterProfileOrNull() }
                    ?.sortedByDescending { it.totalScore }
                    ?: emptyList()
                trySend(spotters)
            }
        awaitClose { registration.remove() }
    }

    /**
     * One-shot fetch of all real public Spotter profiles (used for manual refresh / account switching).
     */
    suspend fun fetchPublicSpottersOnce(): List<SpotterProfile> {
        val snap = firestore.collection("spotters")
            .whereEqualTo("isPublicProfile", true)
            .get()
            .await()
        return snap.documents
            .mapNotNull { doc -> doc.toSpotterProfileOrNull() }
            .sortedByDescending { it.totalScore }
    }

    /**
     * Real-time snapshot listener of the current user's added friend UIDs.
     */
    fun observeFriendIds(userId: String): Flow<Set<String>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }
        val registration = userFriendsCollection(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.map { it.id }?.toSet() ?: emptySet()
                trySend(ids)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Real-time snapshot listener of incoming pending friend requests addressed to [userId].
     */
    fun observeIncomingFriendRequests(userId: String): Flow<List<FriendRequest>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = friendRequestsCollection()
            .whereEqualTo("receiverId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val requests = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toFriendRequestOrNull() }
                    ?.filter { it.status == FriendRequestStatus.PENDING }
                    ?.sortedByDescending { it.createdAtMs }
                    ?: emptyList()
                trySend(requests)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Real-time snapshot listener of outgoing pending friend requests sent by [userId].
     */
    fun observeOutgoingFriendRequests(userId: String): Flow<List<FriendRequest>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = friendRequestsCollection()
            .whereEqualTo("senderId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val requests = snapshot?.documents
                    ?.mapNotNull { doc -> doc.toFriendRequestOrNull() }
                    ?.filter { it.status == FriendRequestStatus.PENDING }
                    ?.sortedByDescending { it.createdAtMs }
                    ?: emptyList()
                trySend(requests)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Ensures a public SpotterProfile document exists for the signed-in user, keeps display metadata fresh,
     * repairs any pre-rules legacy spotter document, and backfills existing garage spots into /public_sightings.
     */
    suspend fun ensureSpotterProfile(
        userId: String,
        displayName: String?,
        avatarUrl: String?
    ) {
        require(userId.isNotBlank()) { "Authenticated userId required for spotter profile sync" }
        val path = "spotters/$userId"
        var spotterDiag: MutableMap<String, Any?> = mutableMapOf("phase" to "init")
        try {
            val cleanName = sanitizeDisplayName(displayName)
            val cleanHandle = buildPublicHandle(cleanName, userId)
            val cleanAvatar = avatarUrl?.takeIf { it.isNotBlank() }?.take(512)

            val docRef = spotterDoc(userId)
            spotterDiag["phase"] = "get_spotter"
            val existing = runCatching { docRef.get(Source.SERVER).await() }
                .getOrElse { docRef.get().await() }
            spotterDiag["phase"] = "list_garage"
            val currentSpots = fetchUserGarageOnce(userId)
            val isLegacyInvalid = existing.exists() && !existing.isValidSpotterSchemaForUpdate(userId)
            spotterDiag["existingExists"] = existing.exists()
            spotterDiag["fromCache"] = existing.metadata.isFromCache
            spotterDiag["isLegacyInvalid"] = isLegacyInvalid
            spotterDiag.putAll(existing.safeSpotterSchemaDiag(userId))

            var existsForUpdate = existing.exists() && !isLegacyInvalid
            if (isLegacyInvalid) {
                spotterDiag["phase"] = "legacy_delete"
                Log.w(TAG, "Recreating legacy spotter doc for $userId to match hardened schema")
                val deleted = runCatching { docRef.delete().await() }
                    .onFailure { err ->
                        spotterDiag["legacyDeleteErr"] = err.message
                        Log.w(TAG, "Legacy spotter doc delete failed for $userId: ${err.message}")
                    }
                    .isSuccess
                spotterDiag["legacyDeleted"] = deleted
                existsForUpdate = !deleted
            }
            syncSpotterStatsInternal(
                userId = userId,
                username = cleanName,
                handle = cleanHandle,
                avatarUrl = cleanAvatar,
                spots = currentSpots,
                exists = existsForUpdate,
                diagOut = spotterDiag
            )

            // Backfill user garage spots missing from /public_sightings once per session for Radar & time-filtered leaderboards
            if (!backfilledUsers.contains(userId)) {
                coroutineScope {
                    currentSpots.take(100).map { spot ->
                        async {
                            runCatching {
                                val pubRef = publicSightingDoc(spot.id)
                                if (!pubRef.get().await().exists()) {
                                    publishSightingInternal(userId, cleanName, cleanHandle, cleanAvatar, spot)
                                }
                            }
                        }
                    }.awaitAll()
                }
                backfilledUsers.add(userId)
            }
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.WRITE, path, userId, spotterDiag)
            }
            Log.e(TAG, "ensureSpotterProfile failed for $userId: ${e.message}", e)
            throw e
        }
    }

    /**
     * Saves a verified vehicle spot to the user's private cloud garage, publishes it to /public_sightings
     * for the multi-account Radar map, and updates the user's public Spotter profile stats.
     */
    suspend fun saveCarSpotToFirestore(
        userId: String,
        car: CarSpot,
        displayName: String? = null,
        avatarUrl: String? = null,
        approximatePublicLocation: Boolean = true
    ) {
        require(userId.isNotBlank()) { "Authenticated userId required to save car spot" }
        val path = "users/$userId/car_spots/${car.id}"
        try {
            val docRef = userGarageCollection(userId).document(car.id)
            val existingSnap = docRef.get().await()
            val cleanZeroToSixty = if (car.zeroToSixtyMph.isFinite()) car.zeroToSixtyMph.coerceIn(0.0, 100.0) else 0.0
            val cleanConfidence = if (car.antiCheatConfidence.isFinite()) car.antiCheatConfidence.toDouble().coerceIn(0.0, 1.0) else 1.0
            val mutableFields = mutableMapOf<String, Any?>(
                "make" to car.make.trim().ifBlank { "Unknown" }.take(80),
                "model" to car.model.trim().ifBlank { "Vehicle" }.take(100),
                "year" to car.year.coerceIn(1885, 2100),
                "trim" to car.trim.take(120),
                "rarityTier" to car.rarityTier.name,
                "rarityScore" to car.rarityScore.coerceIn(1, 100),
                "pointsAwarded" to car.pointsAwarded.coerceIn(0, 100000),
                "horsepower" to car.horsepower.coerceIn(0, 10000),
                "zeroToSixtyMph" to cleanZeroToSixty,
                "topSpeedMph" to car.topSpeedMph.coerceIn(0, 1000),
                "estimatedPriceUsd" to car.estimatedPriceUsd.coerceAtLeast(0L),
                "engineType" to car.engineType.take(160),
                "drivetrain" to car.drivetrain.take(160),
                "description" to car.description.take(1500),
                "trivia" to car.trivia.take(1500),
                "photoUri" to car.photoUri?.takeIf { it.isNotBlank() }?.take(512),
                "locationName" to car.locationName.take(200),
                "latitude" to (if (car.latitude.isFinite()) car.latitude.coerceIn(-90.0, 90.0) else 0.0),
                "longitude" to (if (car.longitude.isFinite()) car.longitude.coerceIn(-180.0, 180.0) else 0.0),
                "timestamp" to car.timestamp.coerceAtLeast(0L),
                "isAuthentic" to car.isAuthentic,
                "antiCheatConfidence" to cleanConfidence,
                "antiCheatDetails" to car.antiCheatDetails.take(1500),
                "isFirstDiscovery" to car.isFirstDiscovery,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingSnap.exists() && existingSnap.getTimestamp("createdAt") != null) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields
                    .apply {
                        put("userId", userId)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    .filterValues { it != null }
                docRef.set(createPayload).await()
            }

            val cleanName = sanitizeDisplayName(displayName)
            val cleanHandle = buildPublicHandle(cleanName, userId)
            val cleanAvatar = avatarUrl?.takeIf { it.isNotBlank() }?.take(512)
            publishSightingInternal(
                userId = userId,
                spotterName = cleanName,
                spotterHandle = cleanHandle,
                spotterAvatarUrl = cleanAvatar,
                car = car,
                approximateLocation = approximatePublicLocation
            )

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Saved car spot ${car.id} to $path and published public sighting")
            }
            syncSpotterFromGarage(userId, displayName, avatarUrl)
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.CREATE, path, userId)
            }
            Log.e(TAG, "Failed saving car spot to Firestore: ${e.message}", e)
            throw e
        }
    }

    /**
     * Deletes a vehicle spot from the user's private cloud garage, removes its public radar pin,
     * and recomputes their public Spotter profile stats.
     */
    suspend fun deleteCarSpotFromFirestore(
        userId: String,
        spotId: String,
        displayName: String? = null,
        avatarUrl: String? = null
    ) {
        require(userId.isNotBlank() && spotId.isNotBlank()) { "Valid userId and spotId required" }
        val path = "users/$userId/car_spots/$spotId"
        try {
            userGarageCollection(userId)
                .document(spotId)
                .delete()
                .await()

            // Remove public Radar pin with one retry; surface non-NOT_FOUND errors instead of swallowing them
            val pubRef = publicSightingDoc(spotId)
            var lastPublicDeleteError: Exception? = null
            for (attempt in 1..2) {
                try {
                    val pubSnap = pubRef.get().await()
                    if (pubSnap.exists()) {
                        pubRef.delete().await()
                    }
                    lastPublicDeleteError = null
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        lastPublicDeleteError = null
                        break
                    }
                    lastPublicDeleteError = e
                    Log.w(TAG, "Failed deleting public sighting $spotId (attempt $attempt): ${e.code} - ${e.message}")
                } catch (e: Exception) {
                    lastPublicDeleteError = e
                    Log.w(TAG, "Failed deleting public sighting $spotId (attempt $attempt): ${e.message}")
                }
            }
            if (lastPublicDeleteError != null) {
                if (lastPublicDeleteError is FirebaseFirestoreException) {
                    handleFirestoreError(lastPublicDeleteError, OperationType.DELETE, "public_sightings/$spotId", userId)
                }
                throw lastPublicDeleteError
            }

            syncSpotterFromGarage(userId, displayName, avatarUrl)
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.DELETE, path, userId)
            }
            Log.e(TAG, "Failed deleting car spot from Firestore: ${e.message}", e)
            throw e
        }
    }

    suspend fun sendFriendRequest(
        senderId: String,
        receiverId: String,
        senderName: String?,
        senderAvatarUrl: String?,
        receiverName: String?,
        receiverHandle: String?,
        receiverAvatarUrl: String?
    ) {
        if (senderId.isBlank() || receiverId.isBlank() || senderId == receiverId) return
        val requestId = "${senderId}__${receiverId}"
        val path = "friend_requests/$requestId"
        try {
            if (userFriendsCollection(senderId).document(receiverId).get().await().exists()) {
                return
            }

            val reqRef = friendRequestDoc(requestId)
            val cleanSenderName = sanitizeDisplayName(senderName)
            val cleanSenderHandle = buildPublicHandle(cleanSenderName, senderId)
            val cleanReceiverName = sanitizeDisplayName(receiverName)
            val cleanReceiverHandle = receiverHandle
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.take(60)
                ?: buildPublicHandle(cleanReceiverName, receiverId)

            val payload = mutableMapOf<String, Any?>(
                "senderId" to senderId,
                "receiverId" to receiverId,
                "senderName" to cleanSenderName,
                "senderHandle" to cleanSenderHandle,
                "senderAvatarUrl" to senderAvatarUrl?.takeIf { it.isNotBlank() }?.take(512),
                "receiverName" to cleanReceiverName,
                "receiverHandle" to cleanReceiverHandle,
                "receiverAvatarUrl" to receiverAvatarUrl?.takeIf { it.isNotBlank() }?.take(512),
                "status" to FriendRequestStatus.PENDING.rawValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            firestore.runTransaction { tx ->
                val existing = tx.get(reqRef)
                if (existing.exists()) {
                    val status = existing.getString("status")
                    if (status == FriendRequestStatus.PENDING.rawValue) {
                        return@runTransaction
                    }
                    // Overwrite/recreate atomically inside the transaction
                    tx.delete(reqRef)
                }
                tx.set(reqRef, payload)
            }.await()
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.CREATE, path, senderId)
            }
            throw e
        }
    }

    suspend fun acceptFriendRequest(
        requestId: String,
        currentUserId: String,
        senderId: String
    ) {
        if (requestId.isBlank() || currentUserId.isBlank() || senderId.isBlank() || currentUserId == senderId) return
        val path = "friend_requests/$requestId"
        try {
            val reqRef = friendRequestDoc(requestId)
            val reqSnap = reqRef.get().await()
            if (!reqSnap.exists()) return
            if (reqSnap.getString("receiverId") != currentUserId) return
            if (reqSnap.getString("status") != FriendRequestStatus.PENDING.rawValue) return

            val batch = firestore.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to FriendRequestStatus.ACCEPTED.rawValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userFriendsCollection(currentUserId).document(senderId),
                mapOf(
                    "userId" to currentUserId,
                    "friendId" to senderId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userFriendsCollection(senderId).document(currentUserId),
                mapOf(
                    "userId" to senderId,
                    "friendId" to currentUserId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.WRITE, path, currentUserId)
            }
            throw e
        }
    }

    suspend fun declineFriendRequest(requestId: String, currentUserId: String) {
        if (requestId.isBlank() || currentUserId.isBlank()) return
        val path = "friend_requests/$requestId"
        try {
            val reqRef = friendRequestDoc(requestId)
            val snap = reqRef.get().await()
            if (!snap.exists()) return
            val isParticipant = snap.getString("receiverId") == currentUserId ||
                snap.getString("senderId") == currentUserId
            if (!isParticipant) return
            reqRef.delete().await()
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.DELETE, path, currentUserId)
            }
            throw e
        }
    }

    suspend fun cancelFriendRequest(senderId: String, receiverId: String) {
        if (senderId.isBlank() || receiverId.isBlank()) return
        val requestId = "${senderId}__${receiverId}"
        declineFriendRequest(requestId = requestId, currentUserId = senderId)
    }

    suspend fun removeFriend(userId: String, friendId: String) {
        if (userId.isBlank() || friendId.isBlank()) return
        val path = "users/$userId/friends/$friendId"
        try {
            val myFriendRef = userFriendsCollection(userId).document(friendId)
            if (myFriendRef.get().await().exists()) {
                myFriendRef.delete().await()
            }
            runCatching {
                val otherFriendRef = userFriendsCollection(friendId).document(userId)
                if (otherFriendRef.get().await().exists()) {
                    otherFriendRef.delete().await()
                }
            }
            listOf("${userId}__${friendId}", "${friendId}__${userId}").forEach { reqId ->
                runCatching {
                    val reqRef = friendRequestDoc(reqId)
                    if (reqRef.get().await().exists()) {
                        reqRef.delete().await()
                    }
                }
            }
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.DELETE, path, userId)
            }
            throw e
        }
    }

    suspend fun getUserGarageOnce(userId: String): List<CarSpot> {
        val path = "users/$userId/car_spots"
        return try {
            fetchUserGarageOnce(userId)
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.LIST, path, userId)
            }
            throw e
        }
    }

    /**
     * Permanently removes all Firestore documents owned by the user:
     * public sightings, private garage car spots, mutual friend links, sent/received friend requests,
     * public spotter profile, and private wallet doc.
     */
    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("Authenticated userId required"))
        return try {
            // 1. Delete public sightings owned by user (query includes isPublic==true to match rules)
            val publicSnap = firestore.collection("public_sightings")
                .whereEqualTo("userId", userId)
                .whereEqualTo("isPublic", true)
                .get()
                .await()
            publicSnap.documents.forEach { doc -> doc.reference.delete().await() }

            // 2. Delete private garage car spots (+ any matching public_sightings doc by ID)
            val garageSnap = userGarageCollection(userId).get().await()
            garageSnap.documents.forEach { doc ->
                runCatching {
                    val pubRef = publicSightingDoc(doc.id)
                    if (pubRef.get().await().exists()) pubRef.delete().await()
                }
                doc.reference.delete().await()
            }

            // 3. Delete mutual friend links
            val friendsSnap = userFriendsCollection(userId).get().await()
            friendsSnap.documents.forEach { doc ->
                val friendId = doc.id
                runCatching {
                    val reverseRef = userFriendsCollection(friendId).document(userId)
                    if (reverseRef.get().await().exists()) reverseRef.delete().await()
                }
                doc.reference.delete().await()
            }

            // 4. Delete sent and received friend requests
            val sentReqs = friendRequestsCollection().whereEqualTo("senderId", userId).get().await()
            sentReqs.documents.forEach { it.reference.delete().await() }
            val receivedReqs = friendRequestsCollection().whereEqualTo("receiverId", userId).get().await()
            receivedReqs.documents.forEach { it.reference.delete().await() }

            // 5. Delete public spotter profile and private wallet doc
            runCatching {
                val sRef = spotterDoc(userId)
                if (sRef.get().await().exists()) sRef.delete().await()
            }
            runCatching {
                val wRef = userWalletDoc(userId)
                if (wRef.get().await().exists()) wRef.delete().await()
            }

            backfilledUsers.remove(userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.DELETE, "users/$userId", userId)
            }
            Log.e(TAG, "deleteAllUserData failed for $userId: ${e.message}", e)
            Result.failure(e)
        }
    }

    private suspend fun publishSightingInternal(
        userId: String,
        spotterName: String,
        spotterHandle: String,
        spotterAvatarUrl: String?,
        car: CarSpot,
        approximateLocation: Boolean = true
    ) {
        val docRef = publicSightingDoc(car.id)
        val existing = runCatching { docRef.get().await() }.getOrNull()
        val cleanZeroToSixty = if (car.zeroToSixtyMph.isFinite()) car.zeroToSixtyMph.coerceIn(0.0, 100.0) else 0.0
        val cleanConfidence = if (car.antiCheatConfidence.isFinite()) car.antiCheatConfidence.toDouble().coerceIn(0.0, 1.0) else 1.0
        val rawLat = if (car.latitude.isFinite()) car.latitude.coerceIn(-90.0, 90.0) else 0.0
        val rawLng = if (car.longitude.isFinite()) car.longitude.coerceIn(-180.0, 180.0) else 0.0
        // Round to 2 decimal places (~1.1 km neighborhood precision) when privacy rounding is enabled
        val publicLat = if (approximateLocation && (rawLat != 0.0 || rawLng != 0.0)) kotlin.math.round(rawLat * 100.0) / 100.0 else rawLat
        val publicLng = if (approximateLocation && (rawLat != 0.0 || rawLng != 0.0)) kotlin.math.round(rawLng * 100.0) / 100.0 else rawLng
        val mutableFields = mutableMapOf<String, Any?>(
            "spotterName" to spotterName.take(60),
            "spotterHandle" to spotterHandle.take(60),
            "spotterAvatarUrl" to spotterAvatarUrl?.take(512),
            "make" to car.make.trim().ifBlank { "Unknown" }.take(80),
            "model" to car.model.trim().ifBlank { "Vehicle" }.take(100),
            "year" to car.year.coerceIn(1885, 2100),
            "trim" to car.trim.take(120),
            "rarityTier" to car.rarityTier.name,
            "rarityScore" to car.rarityScore.coerceIn(1, 100),
            "pointsAwarded" to car.pointsAwarded.coerceIn(0, 100000),
            "horsepower" to car.horsepower.coerceIn(0, 10000),
            "zeroToSixtyMph" to cleanZeroToSixty,
            "topSpeedMph" to car.topSpeedMph.coerceIn(0, 1000),
            "estimatedPriceUsd" to car.estimatedPriceUsd.coerceAtLeast(0L),
            "engineType" to car.engineType.take(160),
            "drivetrain" to car.drivetrain.take(160),
            "description" to car.description.take(1500),
            "trivia" to car.trivia.take(1500),
            "locationName" to car.locationName.take(200),
            "latitude" to publicLat,
            "longitude" to publicLng,
            "timestamp" to car.timestamp.coerceAtLeast(0L),
            "isAuthentic" to car.isAuthentic,
            "antiCheatConfidence" to cleanConfidence,
            "antiCheatDetails" to car.antiCheatDetails.take(1500),
            "isPublic" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        if (existing != null && existing.exists() && existing.getString("userId") == userId && existing.getTimestamp("createdAt") != null) {
            docRef.update(mutableFields).await()
        } else {
            val createPayload = mutableFields
                .apply {
                    put("userId", userId)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                .filterValues { it != null }
            docRef.set(createPayload).await()
        }
    }

    private suspend fun fetchUserGarageOnce(userId: String): List<CarSpot> {
        val snap = userGarageCollection(userId).get().await()
        return snap.documents.mapNotNull { it.toCarSpotOrNull() }.sortedByDescending { it.timestamp }
    }

    private suspend fun syncSpotterFromGarage(
        userId: String,
        displayName: String?,
        avatarUrl: String?
    ) {
        val docRef = spotterDoc(userId)
        val existing = docRef.get().await()
        val spots = fetchUserGarageOnce(userId)
        val existingName = existing.getString("username")
        val cleanName = sanitizeDisplayName(displayName ?: existingName)
        val cleanHandle = buildPublicHandle(cleanName, userId)
        val cleanAvatar = (avatarUrl ?: existing.getString("avatarUrl"))?.takeIf { it.isNotBlank() }?.take(512)
        val isLegacyInvalid = existing.exists() && !existing.isValidSpotterSchemaForUpdate(userId)
        var existsForUpdate = existing.exists() && !isLegacyInvalid
        if (isLegacyInvalid) {
            val deleted = runCatching { docRef.delete().await() }
                .onFailure { err ->
                    Log.w(TAG, "Legacy spotter doc delete failed during garage sync for $userId: ${err.message}")
                }
                .isSuccess
            existsForUpdate = !deleted
        }

        syncSpotterStatsInternal(
            userId = userId,
            username = cleanName,
            handle = cleanHandle,
            avatarUrl = cleanAvatar,
            spots = spots,
            exists = existsForUpdate
        )
    }

    private suspend fun syncSpotterStatsInternal(
        userId: String,
        username: String,
        handle: String,
        avatarUrl: String?,
        spots: List<CarSpot>,
        exists: Boolean,
        diagOut: MutableMap<String, Any?>? = null
    ) {
        val totalScore = spots.sumOf { it.pointsAwarded }.coerceIn(0, 100_000_000)
        val uniqueSpotsCount = spots.map { "${it.make}_${it.model}" }.distinct().size.coerceIn(0, 100_000)
        val totalSpotsCount = spots.size.coerceIn(0, 100_000)
        val topVehicle = spots.maxByOrNull { it.horsepower } ?: spots.maxByOrNull { it.pointsAwarded }
        val topCarName = topVehicle?.let { "${it.year} ${it.make} ${it.model}".trim().take(140) } ?: ""
        val topHp = (topVehicle?.horsepower ?: 0).coerceIn(0, 10000)
        val topSpeed = (spots.maxOfOrNull { it.topSpeedMph } ?: 0).coerceIn(0, 1000)
        val rankTitle = computeRankTitle(totalScore).take(80)

        val recentSummaries = spots
            .sortedByDescending { it.timestamp }
            .take(5)
            .mapNotNull { spot ->
                val safeId = spot.id.trim().take(128)
                val safeCarName = "${spot.year} ${spot.make} ${spot.model}".trim().take(120)
                if (safeId.isEmpty() || safeCarName.isEmpty()) return@mapNotNull null
                mapOf(
                    "id" to safeId,
                    "carName" to safeCarName,
                    "rarityTier" to spot.rarityTier.name,
                    "pointsEarned" to spot.pointsAwarded.coerceIn(0, 100000),
                    "horsepower" to spot.horsepower.coerceIn(0, 10000),
                    "topSpeedMph" to spot.topSpeedMph.coerceIn(0, 1000),
                    "locationName" to spot.locationName.take(200),
                    "timestamp" to spot.timestamp.coerceAtLeast(0L),
                    "isVerified" to spot.isAuthentic
                )
            }

        val docRef = spotterDoc(userId)
        val createPayload = mutableMapOf<String, Any?>(
            "userId" to userId,
            "username" to username,
            "handle" to handle,
            "avatarUrl" to avatarUrl,
            "totalScore" to totalScore,
            "uniqueSpotsCount" to uniqueSpotsCount,
            "totalSpotsCount" to totalSpotsCount,
            "rankTitle" to rankTitle,
            "topCar" to topCarName,
            "topHorsepower" to topHp,
            "topSpeedMph" to topSpeed,
            "isPublicProfile" to true,
            "recentSpots" to recentSummaries,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        diagOut?.apply {
            put("existsForUpdate", exists)
            put("spotsCount", spots.size)
            put("recentCount", recentSummaries.size)
            put("hasAvatar", avatarUrl != null)
            put("avatarLen", avatarUrl?.length ?: 0)
            put("nameLen", username.length)
            put("handleLen", handle.length)
            put("topCarLen", topCarName.length)
            put("totalScore", totalScore)
            put("topHp", topHp)
            put("topSpeed", topSpeed)
            put("createKeys", createPayload.keys.sorted().joinToString(","))
            if (recentSummaries.isNotEmpty()) {
                val first = recentSummaries.first()
                put("spot0Keys", first.keys.sorted().joinToString(","))
                put("spot0Tier", first["rarityTier"])
                put("spot0LocLen", (first["locationName"] as? String)?.length ?: -1)
                put("spot0NameLen", (first["carName"] as? String)?.length ?: -1)
                put("spot0IdLen", (first["id"] as? String)?.length ?: -1)
            }
        }

        val diagSummary = "exists=$exists spots=${spots.size} recent=${recentSummaries.size} " +
            "hasAvatar=${avatarUrl != null} nameLen=${username.length} handleLen=${handle.length} " +
            "topCarLen=${topCarName.length}"

        if (!exists) {
            diagOut?.put("phase", "create_set")
            try {
                docRef.set(createPayload).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    // Recover if the doc actually existed on server despite an initial miss
                    val serverSnap = runCatching { docRef.get(Source.SERVER).await() }.getOrNull()
                    if (serverSnap != null && serverSnap.exists()) {
                        diagOut?.put("phase", "create_retry_delete")
                        diagOut?.put("retryServerExists", true)
                        diagOut?.putAll(serverSnap.safeSpotterSchemaDiag(userId))
                        runCatching { docRef.delete().await() }
                            .onFailure { deleteErr ->
                                diagOut?.put("retryDeleteErr", deleteErr.message)
                                throw e
                            }
                        diagOut?.put("phase", "create_retry_set")
                        docRef.set(createPayload).await()
                        return
                    }
                }
                Log.w(TAG, "Spotter doc create rejected (${e.code}) [$diagSummary]: ${e.message}")
                throw e
            }
        } else {
            val updatePayload = mutableMapOf<String, Any?>(
                "username" to username,
                "handle" to handle,
                "avatarUrl" to avatarUrl,
                "totalScore" to totalScore,
                "uniqueSpotsCount" to uniqueSpotsCount,
                "totalSpotsCount" to totalSpotsCount,
                "rankTitle" to rankTitle,
                "topCar" to topCarName,
                "topHorsepower" to topHp,
                "topSpeedMph" to topSpeed,
                "isPublicProfile" to true,
                "recentSpots" to recentSummaries,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            diagOut?.put("phase", "update")
            try {
                docRef.update(updatePayload).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    e.code == FirebaseFirestoreException.Code.NOT_FOUND
                ) {
                    diagOut?.put("updateErrCode", e.code.name)
                    Log.w(TAG, "Spotter doc update rejected (${e.code}) [$diagSummary]; recreating doc for $userId")
                    diagOut?.put("phase", "delete_before_recreate")
                    try {
                        docRef.delete().await()
                    } catch (deleteErr: Exception) {
                        diagOut?.put("deleteBeforeRecreateErr", deleteErr.message)
                        Log.w(TAG, "Spotter doc delete before recreate failed for $userId: ${deleteErr.message}")
                        throw e
                    }
                    diagOut?.put("phase", "recreate_set")
                    try {
                        docRef.set(createPayload).await()
                    } catch (recreateErr: FirebaseFirestoreException) {
                        diagOut?.put("recreateErrCode", recreateErr.code.name)
                        Log.w(TAG, "Spotter doc recreate set rejected (${recreateErr.code}) [$diagSummary]: ${recreateErr.message}")
                        throw recreateErr
                    }
                } else {
                    throw e
                }
            }
        }
    }

    companion object {
        fun computeRankTitle(score: Int): String = when {
            score >= 5000 -> "Apex Legend (Tier V)"
            score >= 3000 -> "Supercar Master (Tier IV)"
            score >= 1500 -> "Exotic Hunter (Tier III)"
            score >= 500 -> "Street Scout (Tier II)"
            else -> "Rookie Spotter (Tier I)"
        }

        fun sanitizeDisplayName(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            return if (trimmed.isNotEmpty()) trimmed.take(60) else "Spotter"
        }

        fun buildPublicHandle(displayName: String, userId: String): String {
            val uidTag = userId.lowercase().replace(Regex("[^a-z0-9]"), "").take(4).ifEmpty { "0000" }
            val slug = displayName.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(18)
            val base = if (slug.isNotEmpty()) "${slug}_$uidTag" else "spotter_$uidTag"
            return "@$base".take(60)
        }
    }
}

private fun DocumentSnapshot.toCarSpotOrNull(): CarSpot? {
    val make = getString("make") ?: return null
    val model = getString("model") ?: return null
    val tierName = getString("rarityTier") ?: RarityTier.COMMON.name
    val tier = runCatching { RarityTier.valueOf(tierName) }.getOrDefault(RarityTier.COMMON)
    return CarSpot(
        id = id,
        make = make,
        model = model,
        year = (getLong("year") ?: 0L).toInt(),
        trim = getString("trim") ?: "",
        rarityTier = tier,
        rarityScore = (getLong("rarityScore") ?: 1L).toInt(),
        pointsAwarded = (getLong("pointsAwarded") ?: 0L).toInt(),
        horsepower = (getLong("horsepower") ?: 0L).toInt(),
        zeroToSixtyMph = getDouble("zeroToSixtyMph") ?: 0.0,
        topSpeedMph = (getLong("topSpeedMph") ?: 0L).toInt(),
        estimatedPriceUsd = getLong("estimatedPriceUsd") ?: 0L,
        engineType = getString("engineType") ?: "",
        drivetrain = getString("drivetrain") ?: "",
        description = getString("description") ?: "",
        trivia = getString("trivia") ?: "",
        photoUri = getString("photoUri"),
        locationName = getString("locationName") ?: "",
        latitude = getDouble("latitude") ?: 0.0,
        longitude = getDouble("longitude") ?: 0.0,
        timestamp = getLong("timestamp") ?: 0L,
        isAuthentic = getBoolean("isAuthentic") ?: true,
        antiCheatConfidence = (getDouble("antiCheatConfidence") ?: 1.0).toFloat(),
        antiCheatDetails = getString("antiCheatDetails") ?: "",
        isFirstDiscovery = getBoolean("isFirstDiscovery") ?: false
    )
}

private fun DocumentSnapshot.isSyntheticDemoRecord(): Boolean {
    if (getBoolean("isDemo") == true || getBoolean("isFake") == true || getBoolean("isSample") == true) return true
    val docIdLower = id.lowercase()
    val userIdLower = getString("userId")?.lowercase().orEmpty()
    val syntheticPrefixes = listOf("demo_", "fake_", "mock_", "seed_", "bot_", "npc_", "test_bot", "sample_")
    if (syntheticPrefixes.any { docIdLower.startsWith(it) || userIdLower.startsWith(it) }) return true
    if (Regex("^spotter_?\\d+$").matches(docIdLower) || Regex("^spotter_?\\d+$").matches(userIdLower)) return true
    val legacyDemoHandles = setOf("@apex_hunter", "@elena_v", "@turbomax", "@chloedrift", "@julian_r", "@marcus_s")
    val legacyDemoNames = setOf("Elena Vance", "Marcus Sterling", "Julian Rossi", "Chloe Drift", "ApexHuntr", "TurboMax")
    val handleLower = getString("handle")?.lowercase().orEmpty()
    val spotterHandleLower = getString("spotterHandle")?.lowercase().orEmpty()
    val username = getString("username").orEmpty()
    val spotterName = getString("spotterName").orEmpty()
    if (handleLower in legacyDemoHandles || spotterHandleLower in legacyDemoHandles) return true
    if (username in legacyDemoNames || spotterName in legacyDemoNames) return true
    return false
}

private val ALLOWED_SPOTTER_KEYS = setOf(
    "userId", "username", "handle", "avatarUrl", "totalScore",
    "uniqueSpotsCount", "totalSpotsCount", "rankTitle", "topCar",
    "topHorsepower", "topSpeedMph", "isPublicProfile", "recentSpots",
    "createdAt", "updatedAt"
)

private fun isRealAuthenticatedSpotter(uid: String, handle: String): Boolean {
    if (uid.length < 20) return false
    val uidTag = uid.lowercase().replace(Regex("[^a-z0-9]"), "").take(4)
    if (uidTag.length < 4) return false
    return handle.endsWith("_$uidTag")
}

private val REQUIRED_SPOTTER_KEYS = setOf(
    "userId", "username", "handle", "totalScore", "uniqueSpotsCount",
    "totalSpotsCount", "rankTitle", "topCar", "topHorsepower",
    "topSpeedMph", "isPublicProfile", "recentSpots", "createdAt", "updatedAt"
)

private fun DocumentSnapshot.isValidSpotterSchemaForUpdate(expectedUserId: String): Boolean {
    val map = data ?: return false
    if (!map.keys.all { it in ALLOWED_SPOTTER_KEYS }) return false
    if (!map.keys.containsAll(REQUIRED_SPOTTER_KEYS)) return false
    val createdTs = runCatching { getTimestamp("createdAt") }.getOrNull() ?: return false
    val updatedTs = runCatching { getTimestamp("updatedAt") }.getOrNull() ?: return false
    return getString("userId") == expectedUserId &&
        getBoolean("isPublicProfile") == true &&
        getString("username")?.isNotBlank() == true &&
        getString("handle")?.isNotBlank() == true &&
        map["recentSpots"] is List<*> &&
        createdTs.seconds >= 0 &&
        updatedTs.seconds >= 0
}

private fun DocumentSnapshot.safeSpotterSchemaDiag(expectedUserId: String): Map<String, Any?> {
    val map = data ?: return mapOf("existingKeys" to "")
    val keys = map.keys
    val extraKeys = keys.filterNot { it in ALLOWED_SPOTTER_KEYS }.sorted()
    val missingKeys = REQUIRED_SPOTTER_KEYS.filterNot { it in keys }.sorted()
    return mapOf(
        "existingKeys" to keys.sorted().joinToString(","),
        "extraKeys" to extraKeys.joinToString(","),
        "missingKeys" to missingKeys.joinToString(","),
        "userIdMatches" to (runCatching { getString("userId") }.getOrNull() == expectedUserId),
        "isPublicTrue" to (runCatching { getBoolean("isPublicProfile") }.getOrNull() == true),
        "createdAtType" to map["createdAt"]?.javaClass?.simpleName.orEmpty(),
        "updatedAtType" to map["updatedAt"]?.javaClass?.simpleName.orEmpty(),
        "recentSpotsType" to map["recentSpots"]?.javaClass?.simpleName.orEmpty()
    )
}

private fun DocumentSnapshot.toRadarSightingOrNull(currentUserId: String): RadarSighting? {
    if (isSyntheticDemoRecord()) return null
    if (getBoolean("isPublic") != true) return null
    if (getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) == null) return null
    val ownerId = getString("userId")?.takeIf { it.isNotBlank() } ?: return null
    val spotterHandle = getString("spotterHandle") ?: return null
    if (!isRealAuthenticatedSpotter(ownerId, spotterHandle)) return null
    val carSpot = toCarSpotOrNull() ?: return null
    val spotterName = getString("spotterName") ?: "Spotter"
    return RadarSighting(
        carSpot = carSpot,
        spotterUserId = ownerId,
        spotterName = spotterName,
        spotterHandle = spotterHandle,
        spotterAvatarUrl = getString("spotterAvatarUrl"),
        isOwnSpot = ownerId == currentUserId
    )
}

private fun DocumentSnapshot.toFriendRequestOrNull(): FriendRequest? {
    val senderId = getString("senderId")?.takeIf { it.isNotBlank() } ?: return null
    val receiverId = getString("receiverId")?.takeIf { it.isNotBlank() } ?: return null
    if (senderId == receiverId) return null
    val senderHandle = getString("senderHandle")?.takeIf { it.isNotBlank() } ?: return null
    val receiverHandle = getString("receiverHandle")?.takeIf { it.isNotBlank() } ?: return null
    if (!isRealAuthenticatedSpotter(senderId, senderHandle) || !isRealAuthenticatedSpotter(receiverId, receiverHandle)) {
        return null
    }
    val rawStatus = getString("status") ?: FriendRequestStatus.PENDING.rawValue
    val status = FriendRequestStatus.entries.firstOrNull { it.rawValue == rawStatus }
        ?: FriendRequestStatus.PENDING
    val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    return FriendRequest(
        id = id,
        senderId = senderId,
        receiverId = receiverId,
        senderName = getString("senderName") ?: "Spotter",
        senderHandle = senderHandle,
        senderAvatarUrl = getString("senderAvatarUrl"),
        receiverName = getString("receiverName") ?: "Spotter",
        receiverHandle = receiverHandle,
        receiverAvatarUrl = getString("receiverAvatarUrl"),
        status = status,
        createdAtMs = createdTs?.toDate()?.time ?: 0L
    )
}

@Suppress("UNCHECKED_CAST")
private fun DocumentSnapshot.toSpotterProfileOrNull(): SpotterProfile? {
    if (isSyntheticDemoRecord()) return null
    if (getBoolean("isPublicProfile") != true) return null
    val uid = getString("userId")?.takeIf { it.isNotBlank() } ?: return null
    if (uid != id) return null
    if (getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) == null) return null
    val username = getString("username")?.takeIf { it.isNotBlank() } ?: return null
    val handle = getString("handle")?.takeIf { it.isNotBlank() } ?: return null
    if (!isRealAuthenticatedSpotter(uid, handle)) return null
    val rawRecent = get("recentSpots") as? List<Map<String, Any?>> ?: emptyList()
    val recentSpots = rawRecent.mapNotNull { item ->
        val spotId = item["id"] as? String ?: return@mapNotNull null
        val carName = item["carName"] as? String ?: return@mapNotNull null
        val tierStr = item["rarityTier"] as? String ?: RarityTier.COMMON.name
        val tier = runCatching { RarityTier.valueOf(tierStr) }.getOrDefault(RarityTier.COMMON)
        RecentSpotSummary(
            id = spotId,
            carName = carName,
            rarityTier = tier,
            pointsEarned = ((item["pointsEarned"] as? Number)?.toInt()) ?: 0,
            horsepower = ((item["horsepower"] as? Number)?.toInt()) ?: 0,
            topSpeedMph = ((item["topSpeedMph"] as? Number)?.toInt()) ?: 0,
            locationName = item["locationName"] as? String ?: "",
            timestamp = ((item["timestamp"] as? Number)?.toLong()) ?: 0L,
            isVerified = (item["isVerified"] as? Boolean) ?: true
        )
    }

    return SpotterProfile(
        userId = uid,
        username = username,
        handle = handle,
        avatarUrl = getString("avatarUrl"),
        totalScore = (getLong("totalScore") ?: 0L).toInt(),
        uniqueSpotsCount = (getLong("uniqueSpotsCount") ?: 0L).toInt(),
        totalSpotsCount = (getLong("totalSpotsCount") ?: 0L).toInt(),
        rankTitle = getString("rankTitle") ?: "Rookie Spotter (Tier I)",
        topCar = getString("topCar") ?: "",
        topHorsepower = (getLong("topHorsepower") ?: 0L).toInt(),
        topSpeedMph = (getLong("topSpeedMph") ?: 0L).toInt(),
        isPublicProfile = true,
        recentSpots = recentSpots
    )
}

private fun DocumentSnapshot.toUserWalletOrDefault(expectedUserId: String): UserWallet {
    return UserWallet(
        userId = getString("userId") ?: expectedUserId,
        tier = MembershipTier.FREE,
        coinBalance = (getLong("coinBalance") ?: SpotEconomyConfig.INITIAL_WELCOME_COINS.toLong()).toInt().coerceAtLeast(0),
        dailySnapsUsed = (getLong("dailySnapsUsed") ?: 0L).toInt().coerceAtLeast(0),
        bonusSnapsToday = (getLong("bonusSnapsToday") ?: 0L).toInt().coerceAtLeast(0),
        quotaDate = getString("quotaDate") ?: SpotEconomyConfig.currentQuotaDate(),
        premiumSinceMs = 0L
    )
}
