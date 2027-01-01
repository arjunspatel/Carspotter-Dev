package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.example.model.CarSpot
import com.example.model.MembershipTier
import com.example.model.RarityTier
import com.example.model.SpotEconomyConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class FirestoreCollectionServiceRuleTest : FirestoreEmulatorTestBase() {

    private fun sampleCar(id: String = "spot_${UUID.randomUUID()}"): CarSpot {
        return CarSpot(
            id = id,
            make = "Porsche",
            model = "911 GT3 RS",
            year = 2024,
            trim = "Weissach",
            rarityTier = RarityTier.EXOTIC,
            rarityScore = 94,
            pointsAwarded = 850,
            horsepower = 518,
            zeroToSixtyMph = 3.0,
            topSpeedMph = 184,
            estimatedPriceUsd = 241300L,
            engineType = "4.0L Flat-6",
            drivetrain = "RWD",
            description = "Track coupe",
            trivia = "Generates 1895 lbs downforce",
            photoUri = null,
            locationName = "Los Angeles, CA",
            latitude = 34.05,
            longitude = -118.24,
            timestamp = System.currentTimeMillis(),
            isAuthentic = true,
            antiCheatConfidence = 0.98f,
            antiCheatDetails = "Verified real capture",
            isFirstDiscovery = true
        )
    }

    @Test
    fun saveAndObserveGarage_authenticatedOwner_persistsIsolatedToAccountAndSyncsSpotter() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val service = FirestoreCollectionService(firestore)
        val spotId = "spot_${UUID.randomUUID()}"
        val car = sampleCar(spotId)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(aliceUid, "Alice Racer", null)
            service.saveCarSpotToFirestore(aliceUid, car, "Alice Racer", null)
        }

        val emittedAliceSpots = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeUserGarage(aliceUid).first { list -> list.any { it.id == spotId } }
        }
        assertTrue(emittedAliceSpots.any { it.id == spotId && it.make == "Porsche" })

        val publicSpotters = withTimeout(FLOW_TIMEOUT_MS) {
            service.observePublicSpotters().first { list -> list.any { it.userId == aliceUid } }
        }
        val aliceProfile = publicSpotters.first { it.userId == aliceUid }
        assertTrue(aliceProfile.totalScore >= 850)
        assertEquals("2024 Porsche 911 GT3 RS", aliceProfile.topCar)

        // Switching to Bob must NOT return Alice's car spots
        val bobUid = signInTestUser(BOB_EMAIL)
        val bobSpots = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeUserGarage(bobUid).first()
        }
        assertFalse(bobSpots.any { it.id == spotId })

        // Clean up test doc as Alice
        signInTestUser(ALICE_EMAIL)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.deleteCarSpotFromFirestore(aliceUid, spotId, "Alice Racer", null)
        }
    }

    @Test
    fun crossUserAccess_bobCannotReadOrMutateAliceGarage() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val service = FirestoreCollectionService(firestore)
        val spotId = "spot_${UUID.randomUUID()}"

        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.saveCarSpotToFirestore(aliceUid, sampleCar(spotId), "Alice Racer", null)
        }

        signInTestUser(BOB_EMAIL)

        var readException: Exception? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                service.observeUserGarage(aliceUid).first()
            }
        } catch (e: Exception) {
            readException = e
        }
        assertNotNull("Expected PERMISSION_DENIED reading Alice garage as Bob", readException)
        val firestoreEx = checkNotNull(readException?.unwrapFirestoreException()) {
            "Expected FirebaseFirestoreException, got $readException"
        }
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx.code)

        var writeException: Exception? = null
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                service.deleteCarSpotFromFirestore(aliceUid, spotId)
            }
        } catch (e: Exception) {
            writeException = e
        }
        assertNotNull("Expected PERMISSION_DENIED deleting Alice spot as Bob", writeException)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            writeException?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun friends_twoWayRequestLifecycleDeclineAcceptAndMutualRemove_unauthenticatedDenied() = runBlocking {
        val bobUid = signInTestUser(BOB_EMAIL)
        val service = FirestoreCollectionService(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(bobUid, "Bob Driver", null)
        }
        val bobHandle = FirestoreCollectionService.buildPublicHandle("Bob Driver", bobUid)

        val aliceUid = signInTestUser(ALICE_EMAIL)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(aliceUid, "Alice Racer", null)
            service.sendFriendRequest(
                senderId = aliceUid,
                receiverId = bobUid,
                senderName = "Alice Racer",
                senderAvatarUrl = null,
                receiverName = "Bob Driver",
                receiverHandle = bobHandle,
                receiverAvatarUrl = null
            )
        }

        // Request stays pending — must NOT auto-accept or add friend yet
        val aliceFriendsPending = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeFriendIds(aliceUid).first()
        }
        assertFalse(aliceFriendsPending.contains(bobUid))
        val aliceOutgoing = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeOutgoingFriendRequests(aliceUid).first { it.any { req -> req.receiverId == bobUid } }
        }
        assertEquals(1, aliceOutgoing.count { it.receiverId == bobUid })

        // Bob sees incoming request and can decline it cleanly
        signInTestUser(BOB_EMAIL)
        val bobIncoming = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeIncomingFriendRequests(bobUid).first { it.any { req -> req.senderId == aliceUid } }
        }
        val requestId = bobIncoming.first { it.senderId == aliceUid }.id
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.declineFriendRequest(requestId, bobUid)
        }
        val bobIncomingAfterDecline = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeIncomingFriendRequests(bobUid).first { list -> list.none { it.senderId == aliceUid } }
        }
        assertTrue(bobIncomingAfterDecline.none { it.senderId == aliceUid })

        // Alice re-sends and Bob accepts -> mutual friend links created on both sides
        signInTestUser(ALICE_EMAIL)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.sendFriendRequest(
                senderId = aliceUid,
                receiverId = bobUid,
                senderName = "Alice Racer",
                senderAvatarUrl = null,
                receiverName = "Bob Driver",
                receiverHandle = bobHandle,
                receiverAvatarUrl = null
            )
        }

        signInTestUser(BOB_EMAIL)
        val bobIncomingSecond = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeIncomingFriendRequests(bobUid).first { it.any { req -> req.senderId == aliceUid } }
        }
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.acceptFriendRequest(
                requestId = bobIncomingSecond.first { it.senderId == aliceUid }.id,
                currentUserId = bobUid,
                senderId = aliceUid
            )
        }

        val bobFriendsAfterAccept = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeFriendIds(bobUid).first { it.contains(aliceUid) }
        }
        assertTrue(bobFriendsAfterAccept.contains(aliceUid))

        signInTestUser(ALICE_EMAIL)
        val aliceFriendsAfterAccept = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeFriendIds(aliceUid).first { it.contains(bobUid) }
        }
        assertTrue(aliceFriendsAfterAccept.contains(bobUid))

        // Mutual unfriend clears Alice's link (and Bob's link)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.removeFriend(aliceUid, bobUid)
        }
        val aliceFriendsAfterRemove = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeFriendIds(aliceUid).first { !it.contains(bobUid) }
        }
        assertFalse(aliceFriendsAfterRemove.contains(bobUid))

        signInTestUser(BOB_EMAIL)
        val bobFriendsAfterRemove = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeFriendIds(bobUid).first { !it.contains(aliceUid) }
        }
        assertFalse(bobFriendsAfterRemove.contains(aliceUid))

        // Unauthenticated listener fails with PERMISSION_DENIED
        auth.signOut()
        var unauthError: Exception? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                service.observeUserGarage(aliceUid).first()
            }
        } catch (e: Exception) {
            unauthError = e
        }
        assertNotNull("Expected PERMISSION_DENIED when signed out", unauthError)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthError?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun publicSightings_multiAccountVisibleToSignedInUsers_ownerOnlyWriteDelete() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val service = FirestoreCollectionService(firestore)
        val spotId = "radar_spot_${UUID.randomUUID()}"
        val car = sampleCar(spotId)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(aliceUid, "Alice Racer", null)
            service.saveCarSpotToFirestore(aliceUid, car, "Alice Racer", null)
        }

        // Bob can observe Alice's sighting on the public Radar feed
        val bobUid = signInTestUser(BOB_EMAIL)
        val radarForBob = withTimeout(FLOW_TIMEOUT_MS) {
            service.observePublicSightings(bobUid).first { list -> list.any { it.carSpot.id == spotId } }
        }
        val spottedByAlice = radarForBob.first { it.carSpot.id == spotId }
        assertFalse(spottedByAlice.isOwnSpot)
        assertEquals(aliceUid, spottedByAlice.spotterUserId)
        assertEquals("Alice Racer", spottedByAlice.spotterName)

        // Bob is denied deleting Alice's public_sighting directly
        var bobDeleteException: Exception? = null
        try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("public_sightings").document(spotId).delete()
                    .let { com.google.android.gms.tasks.Tasks.await(it) }
            }
        } catch (e: Exception) {
            bobDeleteException = e
        }
        assertNotNull("Expected PERMISSION_DENIED deleting Alice's public_sighting as Bob", bobDeleteException)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            bobDeleteException?.unwrapFirestoreException()?.code
        )

        // Alice can delete her own car spot, which also removes it from /public_sightings
        signInTestUser(ALICE_EMAIL)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.deleteCarSpotFromFirestore(aliceUid, spotId, "Alice Racer", null)
        }
        val radarAfterDelete = withTimeout(FLOW_TIMEOUT_MS) {
            service.observePublicSightings(aliceUid).first { list -> list.none { it.carSpot.id == spotId } }
        }
        assertFalse(radarAfterDelete.any { it.carSpot.id == spotId })
    }

    @Test
    fun community_multiAccountSyncAndHandleUniqueness_returnsAllRealSpotters() = runBlocking {
        val bobUid = signInTestUser(BOB_EMAIL)
        val service = FirestoreCollectionService(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(bobUid, "Alex Spotter", null)
        }

        val aliceUid = signInTestUser(ALICE_EMAIL)
        val spotId = "community_spot_${UUID.randomUUID()}"
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(aliceUid, "Alex Spotter", null)
            service.saveCarSpotToFirestore(aliceUid, sampleCar(spotId), "Alex Spotter", null)
        }

        val spottersLive = withTimeout(FLOW_TIMEOUT_MS) {
            service.observePublicSpotters().first { list ->
                list.any { it.userId == aliceUid } && list.any { it.userId == bobUid }
            }
        }
        val aliceSpotter = spottersLive.first { it.userId == aliceUid }
        val bobSpotter = spottersLive.first { it.userId == bobUid }

        assertEquals("Alex Spotter", aliceSpotter.username)
        assertEquals("Alex Spotter", bobSpotter.username)
        assertFalse(
            "Different accounts with identical display names must still have distinct @handles",
            aliceSpotter.handle == bobSpotter.handle
        )
        assertTrue(aliceSpotter.totalScore >= 850)
        assertEquals(0, bobSpotter.totalScore)

        val fetchedOnce = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.fetchPublicSpottersOnce()
        }
        assertTrue(fetchedOnce.any { it.userId == aliceUid })
        assertTrue(fetchedOnce.any { it.userId == bobUid })

        // Clean up Alice's test car spot
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.deleteCarSpotFromFirestore(aliceUid, spotId, "Alex Spotter", null)
        }
    }

    @Test
    fun idempotentWrites_friendRequestFlowAndResaveCarSpotAndSpotter_doNotThrowPermissionDenied() = runBlocking {
        val bobUid = signInTestUser(BOB_EMAIL)
        val service = FirestoreCollectionService(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(bobUid, "Bob Driver", null)
        }
        val bobHandle = FirestoreCollectionService.buildPublicHandle("Bob Driver", bobUid)

        val aliceUid = signInTestUser(ALICE_EMAIL)
        val spotId = "idempotent_${UUID.randomUUID()}"
        val car = sampleCar(spotId)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(aliceUid, "Alice Racer", null)
            service.ensureSpotterProfile(aliceUid, "Alice Racer Updated", null)
            service.saveCarSpotToFirestore(aliceUid, car, "Alice Racer Updated", null)
            // Re-saving same spot ID must update cleanly without failing createdAt immutability
            service.saveCarSpotToFirestore(aliceUid, car.copy(pointsAwarded = 950), "Alice Racer Updated", null)
            // Re-sending pending friend request and cancelling idempotently must not throw
            service.sendFriendRequest(aliceUid, bobUid, "Alice Racer Updated", null, "Bob Driver", bobHandle, null)
            service.sendFriendRequest(aliceUid, bobUid, "Alice Racer Updated", null, "Bob Driver", bobHandle, null)
            service.cancelFriendRequest(aliceUid, bobUid)
            service.sendFriendRequest(aliceUid, bobUid, "Alice Racer Updated", null, "Bob Driver", bobHandle, null)
        }

        signInTestUser(BOB_EMAIL)
        val req = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeIncomingFriendRequests(bobUid).first { it.any { r -> r.senderId == aliceUid } }
        }.first { it.senderId == aliceUid }
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.acceptFriendRequest(req.id, bobUid, aliceUid)
            // Idempotent re-accept must not fail
            service.acceptFriendRequest(req.id, bobUid, aliceUid)
        }

        val bobFriends = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeFriendIds(bobUid).first { it.contains(aliceUid) }
        }
        assertTrue(bobFriends.contains(aliceUid))

        signInTestUser(ALICE_EMAIL)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.removeFriend(aliceUid, bobUid)
            service.deleteCarSpotFromFirestore(aliceUid, spotId, "Alice Racer Updated", null)
        }
    }

    @Test
    fun wallet_quotaCoinsBoosterAndIsolation_enforcesRulesAndIsolation() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val service = FirestoreCollectionService(firestore)

        val initialWallet = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureUserWallet(aliceUid).getOrThrow()
        }
        assertEquals(MembershipTier.FREE, initialWallet.tier)
        assertEquals(SpotEconomyConfig.INITIAL_WELCOME_COINS, initialWallet.coinBalance)
        assertEquals(SpotEconomyConfig.FREE_DAILY_SNAPS, initialWallet.remainingSnapsToday)

        // Spot an EXOTIC car -> uses 1 snap and awards 60 coins
        val consumeResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.consumeSnapAndAwardCoins(aliceUid, RarityTier.EXOTIC)
        }
        assertTrue(consumeResult.isSuccess)
        val outcome = consumeResult.getOrThrow()
        assertEquals(60, outcome.coinsEarned)
        assertEquals(SpotEconomyConfig.INITIAL_WELCOME_COINS + 60, outcome.wallet.coinBalance)
        assertEquals(1, outcome.wallet.dailySnapsUsed)
        assertEquals(SpotEconomyConfig.FREE_DAILY_SNAPS - 1, outcome.wallet.remainingSnapsToday)

        // Redeem +1 Spot Today booster using free earned Spot Coins (50 coins)
        val pack = SpotEconomyConfig.snapBoosterPacks.first()
        val boosterResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.purchaseSnapBoosterWithCoins(aliceUid, pack)
        }
        assertTrue(boosterResult.isSuccess)
        val afterBooster = boosterResult.getOrThrow()
        assertEquals(SpotEconomyConfig.INITIAL_WELCOME_COINS + 60 - pack.coinCost, afterBooster.coinBalance)
        assertEquals(pack.extraSnaps, afterBooster.bonusSnapsToday)

        // Spot a LEGENDARY car -> awards 100 free Spot Coins
        val legendaryOutcome = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.consumeSnapAndAwardCoins(aliceUid, RarityTier.LEGENDARY).getOrThrow()
        }
        assertEquals(100, legendaryOutcome.coinsEarned)

        // Cross-user read on Alice's wallet must be denied
        signInTestUser(BOB_EMAIL)
        var crossReadError: Exception? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                service.observeUserWallet(aliceUid).first()
            }
        } catch (e: Exception) {
            crossReadError = e
        }
        assertNotNull("Expected PERMISSION_DENIED reading Alice wallet as Bob", crossReadError)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            crossReadError?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun ensureSpotterProfile_fiveRecentSpotsAndAvatarToggle_succeedsWithoutExpressionLimit() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val service = FirestoreCollectionService(firestore)
        val spotterRef = firestore.collection("spotters").document(aliceUid)

        val baselineSpotsCount = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.getUserGarageOnce(aliceUid).size.toLong()
        }

        val googleAvatar = "https://lh3.googleusercontent.com/a/ACg8ocTestAvatar=s96-c"
        val createdIds = (1..5).map { "spot_five_check_$it" }
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(aliceUid, "Arjun Patel", googleAvatar)
            service.ensureSpotterProfile(aliceUid, "Arjun Patel", null)
            service.ensureSpotterProfile(aliceUid, "Arjun Patel", googleAvatar)
            createdIds.forEachIndexed { idx, id ->
                service.saveCarSpotToFirestore(
                    aliceUid,
                    sampleCar(id).copy(
                        model = "911 GT3 $idx",
                        timestamp = System.currentTimeMillis() - idx * 1000L
                    ),
                    "Arjun Patel",
                    googleAvatar
                )
            }
            service.ensureSpotterProfile(aliceUid, "Arjun Patel", googleAvatar)
        }

        val snap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(spotterRef.get())
        }
        assertTrue(snap.exists())
        assertEquals("Arjun Patel", snap.getString("username"))
        assertEquals(googleAvatar, snap.getString("avatarUrl"))
        assertEquals(baselineSpotsCount + 5L, snap.getLong("totalSpotsCount"))
        val recentSpots = snap.get("recentSpots") as? List<*>
        assertEquals(5, recentSpots?.size)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            createdIds.forEach { id ->
                service.deleteCarSpotFromFirestore(aliceUid, id, "Arjun Patel", googleAvatar)
            }
        }
    }

    @Test
    fun publicSightings_approximateLocationRoundingEnabledByDefault_roundsToTwoDecimals() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val service = FirestoreCollectionService(firestore)
        val approxId = "approx_${UUID.randomUUID()}"
        val exactId = "exact_${UUID.randomUUID()}"
        val preciseCar = sampleCar(approxId).copy(latitude = 34.052235, longitude = -118.243683)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(aliceUid, "Alice Racer", null)
            // Default approximatePublicLocation = true
            service.saveCarSpotToFirestore(aliceUid, preciseCar, "Alice Racer", null)
            // Explicit approximatePublicLocation = false
            service.saveCarSpotToFirestore(
                aliceUid,
                preciseCar.copy(id = exactId),
                "Alice Racer",
                null,
                approximatePublicLocation = false
            )
        }

        val approxPubSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(
                firestore.collection("public_sightings").document(approxId).get()
            )
        }
        assertEquals(34.05, approxPubSnap.getDouble("latitude") ?: 0.0, 0.0001)
        assertEquals(-118.24, approxPubSnap.getDouble("longitude") ?: 0.0, 0.0001)

        // Private garage retains full precision
        val privateGarageSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(
                firestore.collection("users").document(aliceUid).collection("car_spots").document(approxId).get()
            )
        }
        assertEquals(34.052235, privateGarageSnap.getDouble("latitude") ?: 0.0, 0.000001)

        val exactPubSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(
                firestore.collection("public_sightings").document(exactId).get()
            )
        }
        assertEquals(34.052235, exactPubSnap.getDouble("latitude") ?: 0.0, 0.000001)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.deleteCarSpotFromFirestore(aliceUid, approxId, "Alice Racer", null)
            service.deleteCarSpotFromFirestore(aliceUid, exactId, "Alice Racer", null)
        }
    }

    @Test
    fun deleteAllUserData_removesGaragePublicSightingsFriendLinksRequestsSpotterAndWallet() = runBlocking {
        val bobUid = signInTestUser(BOB_EMAIL)
        val service = FirestoreCollectionService(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureSpotterProfile(bobUid, "Bob Driver", null)
        }
        val bobHandle = FirestoreCollectionService.buildPublicHandle("Bob Driver", bobUid)

        val aliceUid = signInTestUser(ALICE_EMAIL)
        val spotId = "del_spot_${UUID.randomUUID()}"
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.ensureUserWallet(aliceUid).getOrThrow()
            service.ensureSpotterProfile(aliceUid, "Alice Racer", null)
            service.saveCarSpotToFirestore(aliceUid, sampleCar(spotId), "Alice Racer", null)
            service.sendFriendRequest(aliceUid, bobUid, "Alice Racer", null, "Bob Driver", bobHandle, null)
        }

        // Bob accepts so mutual friend edges and friend request doc exist
        signInTestUser(BOB_EMAIL)
        val incoming = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeIncomingFriendRequests(bobUid).first { it.any { req -> req.senderId == aliceUid } }
        }.first { it.senderId == aliceUid }
        withTimeout(DEFAULT_TIMEOUT_MS) {
            service.acceptFriendRequest(incoming.id, bobUid, aliceUid)
        }

        // Alice deletes all her account data
        signInTestUser(ALICE_EMAIL)
        val deleteResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.deleteAllUserData(aliceUid)
        }
        assertTrue(deleteResult.isSuccess)

        val walletSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(firestore.collection("users").document(aliceUid).get())
        }
        val spotterSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(firestore.collection("spotters").document(aliceUid).get())
        }
        val garageSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(
                firestore.collection("users").document(aliceUid).collection("car_spots").get()
            )
        }
        val pubSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(firestore.collection("public_sightings").document(spotId).get())
        }
        val reqSnap = withTimeout(DEFAULT_TIMEOUT_MS) {
            com.google.android.gms.tasks.Tasks.await(firestore.collection("friend_requests").document(incoming.id).get())
        }

        assertFalse(walletSnap.exists())
        assertFalse(spotterSnap.exists())
        assertTrue(garageSnap.isEmpty)
        assertFalse(pubSnap.exists())
        assertFalse(reqSnap.exists())

        signInTestUser(BOB_EMAIL)
        val bobFriends = withTimeout(FLOW_TIMEOUT_MS) {
            service.observeFriendIds(bobUid).first()
        }
        assertFalse(bobFriends.contains(aliceUid))
    }

    private companion object {
        const val ALICE_EMAIL = "alice_spotter@test.com"
        const val BOB_EMAIL = "bob_spotter@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
