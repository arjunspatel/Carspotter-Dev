const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCarSpotPayload(userId, overrides = {}) {
  const pastTime = new Date(Date.now() - 5000);
  return {
    userId,
    make: "Porsche",
    model: "911 GT3 RS",
    year: 2024,
    trim: "Weissach",
    rarityTier: "EXOTIC",
    rarityScore: 92,
    pointsAwarded: 850,
    horsepower: 518,
    zeroToSixtyMph: 3.0,
    topSpeedMph: 184,
    estimatedPriceUsd: 241300,
    engineType: "4.0L Flat-6",
    drivetrain: "RWD",
    description: "Track focused coupe",
    trivia: "High downforce rear wing",
    locationName: "Los Angeles, CA",
    latitude: 34.05,
    longitude: -118.24,
    timestamp: Date.now(),
    isAuthentic: true,
    antiCheatConfidence: 0.98,
    antiCheatDetails: "Verified real vehicle",
    isFirstDiscovery: true,
    createdAt: pastTime,
    updatedAt: pastTime,
    ...overrides,
  };
}

function validSpotterPayload(userId, overrides = {}) {
  const pastTime = new Date(Date.now() - 5000);
  return {
    userId,
    username: "Alice Spotter",
    handle: "@alice_spotter",
    avatarUrl: null,
    totalScore: 850,
    uniqueSpotsCount: 1,
    totalSpotsCount: 1,
    rankTitle: "Street Scout (Tier II)",
    topCar: "2024 Porsche 911 GT3 RS",
    topHorsepower: 518,
    topSpeedMph: 184,
    isPublicProfile: true,
    recentSpots: [
      {
        id: "spot_1",
        carName: "2024 Porsche 911 GT3 RS",
        rarityTier: "EXOTIC",
        pointsEarned: 850,
        horsepower: 518,
        topSpeedMph: 184,
        locationName: "Los Angeles, CA",
        timestamp: Date.now(),
        isVerified: true,
      },
    ],
    createdAt: pastTime,
    updatedAt: pastTime,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// --- UNAUTHENTICATED ACCESS TESTS ---

test("Unauthenticated user: cannot read spotters, car_spots, or friends", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("spotters").where("isPublicProfile", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("car_spots").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("friends").get());
});

test("Unauthenticated user: cannot write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("car_spots").doc("s1").set(validCarSpotPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("spotters").doc(ALICE_UID).set(validSpotterPayload(ALICE_UID))
  );
});

// --- PRIVATE GARAGE ISOLATION TESTS ---

test("Owner can create, list, update, and delete own car spot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("car_spots").doc("spot_1");
  const initial = validCarSpotPayload(ALICE_UID);

  await assertSucceeds(ref.set(initial));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("car_spots").get());
  await assertSucceeds(
    ref.update({
      pointsAwarded: 950,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(ref.delete());
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice's car spots", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("car_spots")
      .doc("spot_alice")
      .set(validCarSpotPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = bobDb.collection("users").doc(ALICE_UID).collection("car_spots").doc("spot_alice");

  await assertFails(aliceRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("car_spots").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("car_spots").doc("spot_new").set(validCarSpotPayload(ALICE_UID))
  );
  await assertFails(aliceRef.update({ pointsAwarded: 9999 }));
  await assertFails(aliceRef.delete());
});

test("CarSpot schema validation: rejects mismatched userId, ghost fields, and shadow createdAt updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spots = aliceDb.collection("users").doc(ALICE_UID).collection("car_spots");

  // Spoofed userId
  await assertFails(spots.doc("bad1").set(validCarSpotPayload(BOB_UID)));
  // Ghost field 'id' or 'admin'
  await assertFails(spots.doc("bad2").set(validCarSpotPayload(ALICE_UID, { id: "bad2" })));
  await assertFails(spots.doc("bad3").set(validCarSpotPayload(ALICE_UID, { admin: true })));
  // Invalid rarityTier
  await assertFails(spots.doc("bad4").set(validCarSpotPayload(ALICE_UID, { rarityTier: "MYTHIC" })));

  // Valid create, then reject mutating createdAt or userId
  await assertSucceeds(spots.doc("good1").set(validCarSpotPayload(ALICE_UID)));
  await assertFails(
    spots.doc("good1").update({ createdAt: new Date(Date.now() - 1000) })
  );
});

// --- PUBLIC SPOTTER DIRECTORY TESTS ---

test("Spotter directory: owner can write valid non-PII profile and signed-in users can query public profiles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("spotters").doc(ALICE_UID).set(validSpotterPayload(ALICE_UID)));

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(bobDb.collection("spotters").where("isPublicProfile", "==", true).get());
  await assertSucceeds(bobDb.collection("spotters").doc(ALICE_UID).get());
});

test("Spotter directory: rejects unfiltered list, PII/ghost fields, cross-user writes, and recentSpots > 5", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Unfiltered list without where("isPublicProfile", "==", true) must fail
  await assertFails(bobDb.collection("spotters").get());

  // Cross-user write fails
  await assertFails(bobDb.collection("spotters").doc(ALICE_UID).set(validSpotterPayload(ALICE_UID)));

  // Ghost PII field email fails
  await assertFails(
    aliceDb.collection("spotters").doc(ALICE_UID).set(validSpotterPayload(ALICE_UID, { email: "alice@example.com" }))
  );

  // Oversized recentSpots (> 5) fails
  const tooManySpots = Array.from({ length: 6 }, (_, i) => ({
    id: `s_${i}`,
    carName: "2024 Porsche 911",
    rarityTier: "EXOTIC",
    pointsEarned: 850,
    horsepower: 500,
    topSpeedMph: 180,
    locationName: "LA",
    timestamp: Date.now(),
    isVerified: true,
  }));
  await assertFails(
    aliceDb.collection("spotters").doc(ALICE_UID).set(validSpotterPayload(ALICE_UID, { recentSpots: tooManySpots }))
  );
});

// --- TWO-WAY FRIEND REQUESTS & FRIEND LINKS TESTS ---

function validFriendRequestPayload(senderId, receiverId, overrides = {}) {
  const pastTime = new Date(Date.now() - 5000);
  return {
    senderId,
    receiverId,
    senderName: "Alice Spotter",
    senderHandle: "@alice_123",
    senderAvatarUrl: null,
    receiverName: "Bob Driver",
    receiverHandle: "@bob_456",
    receiverAvatarUrl: null,
    status: "pending",
    createdAt: pastTime,
    updatedAt: pastTime,
    ...overrides,
  };
}

test("Friend requests: sender cannot auto-accept or bypass into friends; receiver accepts via batch to create mutual friends", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const pastTime = new Date(Date.now() - 5000);
  const reqId = `${ALICE_UID}__${BOB_UID}`;

  // Cannot bypass friend request by writing directly into /users/alice/friends/bob
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      userId: ALICE_UID,
      friendId: BOB_UID,
      createdAt: pastTime,
    })
  );

  // Cannot send a pre-accepted request or self-request
  await assertFails(
    aliceDb.collection("friend_requests").doc(reqId).set(
      validFriendRequestPayload(ALICE_UID, BOB_UID, { status: "accepted" })
    )
  );
  await assertFails(
    aliceDb.collection("friend_requests").doc(`${ALICE_UID}__${ALICE_UID}`).set(
      validFriendRequestPayload(ALICE_UID, ALICE_UID)
    )
  );

  // Can probe missing doc for own requestId, third party cannot
  await assertSucceeds(aliceDb.collection("friend_requests").doc(reqId).get());
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).get());

  // Alice sends pending request to Bob
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set(validFriendRequestPayload(ALICE_UID, BOB_UID))
  );

  // Sender and receiver can list their own scoped requests; unfiltered list fails
  await assertSucceeds(aliceDb.collection("friend_requests").where("senderId", "==", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("friend_requests").where("receiverId", "==", BOB_UID).get());
  await assertFails(bobDb.collection("friend_requests").get());

  // Alice cannot self-accept her own request; Charlie cannot read or accept it
  await assertFails(
    aliceDb.collection("friend_requests").doc(reqId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    charlieDb.collection("friend_requests").doc(reqId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob accepts request atomically via batch -> updates status to 'accepted' & creates both mutual friend links
  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("friend_requests").doc(reqId), {
    status: "accepted",
    updatedAt: new Date(Date.now() - 1000),
  });
  acceptBatch.set(bobDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID), {
    userId: BOB_UID,
    friendId: ALICE_UID,
    createdAt: new Date(Date.now() - 1000),
  });
  acceptBatch.set(bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID), {
    userId: ALICE_UID,
    friendId: BOB_UID,
    createdAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(acceptBatch.commit());

  // Both Alice and Bob see each other in friends
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("friends").get());

  // Cannot update friend link outside acceptance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).update({
      friendId: "someone_else",
    })
  );

  // Charlie cannot read or delete Alice's friends
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("friends").get());
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).delete());

  // Alice can unfriend Bob mutually
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("friend_requests").doc(reqId).delete());
});

test("Friend requests: receiver can decline or sender can cancel pending request", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const reqId = `${ALICE_UID}__${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set(validFriendRequestPayload(ALICE_UID, BOB_UID))
  );
  // Bob declines by deleting request
  await assertSucceeds(bobDb.collection("friend_requests").doc(reqId).delete());

  // Alice sends again and then cancels
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set(validFriendRequestPayload(ALICE_UID, BOB_UID))
  );
  await assertSucceeds(aliceDb.collection("friend_requests").doc(reqId).delete());
});

// --- PUBLIC SIGHTINGS RADAR TESTS ---

function validPublicSightingPayload(userId, overrides = {}) {
  const pastTime = new Date(Date.now() - 5000);
  return {
    userId,
    spotterName: "Alice Spotter",
    spotterHandle: "@alice_spotter",
    spotterAvatarUrl: null,
    make: "Porsche",
    model: "911 GT3 RS",
    year: 2024,
    trim: "Weissach",
    rarityTier: "EXOTIC",
    rarityScore: 92,
    pointsAwarded: 850,
    horsepower: 518,
    zeroToSixtyMph: 3.0,
    topSpeedMph: 184,
    estimatedPriceUsd: 241300,
    engineType: "4.0L Flat-6",
    drivetrain: "RWD",
    description: "Track coupe",
    trivia: "High downforce",
    locationName: "Los Angeles, CA",
    latitude: 34.0522,
    longitude: -118.2437,
    timestamp: Date.now(),
    isAuthentic: true,
    antiCheatConfidence: 0.99,
    antiCheatDetails: "Verified real vehicle",
    isPublic: true,
    createdAt: pastTime,
    updatedAt: pastTime,
    ...overrides,
  };
}

test("Public sightings radar: signed-in users can create own sighting and query isPublic == true", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("public_sightings").where("isPublic", "==", true).get());

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("public_sightings").doc("sighting_1").set(validPublicSightingPayload(ALICE_UID))
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(bobDb.collection("public_sightings").where("isPublic", "==", true).get());
  await assertFails(bobDb.collection("public_sightings").get());
  await assertFails(bobDb.collection("public_sightings").doc("sighting_1").delete());
  await assertFails(
    bobDb.collection("public_sightings").doc("spoofed").set(validPublicSightingPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection("public_sightings").doc("bad_coords").set(validPublicSightingPayload(ALICE_UID, { latitude: 120.0 }))
  );
  await assertSucceeds(
    aliceDb.collection("public_sightings").doc("sighting_1").update({
      pointsAwarded: 900,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("public_sightings").doc("sighting_1").delete()
      .then(() => aliceDb.collection("public_sightings").doc("sighting_1").delete())
  );
});

test("Spotter update preserves immutable fields and allows null or string avatarUrl", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spotterRef = aliceDb.collection("spotters").doc(ALICE_UID);
  await assertSucceeds(spotterRef.set(validSpotterPayload(ALICE_UID)));
  await assertSucceeds(
    spotterRef.update({
      username: "Alice Updated",
      avatarUrl: null,
      totalScore: 1200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    spotterRef.update({
      avatarUrl: "https://lh3.googleusercontent.com/a/ACg8ocTestAvatar=s96-c",
      updatedAt: new Date(Date.now() + 2000),
    })
  );
  // Far-future timestamp spoofing must still be rejected
  await assertFails(
    spotterRef.update({
      updatedAt: new Date(Date.now() + 60 * 60 * 1000),
    })
  );
});

test("Spotter create rejects far-future createdAt and accepts valid 28-char UID with 0 or 5 recentSpots", async () => {
  const uid = "FFpfo5GqrkVDZAXw2UZB2QKaYfX2";
  const userDb = testEnv.authenticatedContext(uid).firestore();
  const ref = userDb.collection("spotters").doc(uid);

  await assertFails(
    ref.set(validSpotterPayload(uid, { createdAt: new Date(Date.now() + 60 * 60 * 1000) }))
  );

  // 0 recentSpots with Google avatar URL and slight server clock drift
  await assertSucceeds(
    ref.set(
      validSpotterPayload(uid, {
        username: "Arjun Patel",
        handle: "@arjun_patel_ffpf",
        avatarUrl: "https://lh3.googleusercontent.com/a/ACg8ocTest=s96-c",
        totalScore: 0,
        uniqueSpotsCount: 0,
        totalSpotsCount: 0,
        topCar: "",
        topHorsepower: 0,
        topSpeedMph: 0,
        recentSpots: [],
        createdAt: new Date(Date.now() + 1000),
        updatedAt: new Date(Date.now() + 1000),
      })
    )
  );

  // 5 recentSpots (maximum allowed)
  const fiveSpots = Array.from({ length: 5 }, (_, i) => ({
    id: `spot_${i}`,
    carName: `2024 Porsche 911 GT3 ${i}`,
    rarityTier: "EXOTIC",
    pointsEarned: 850,
    horsepower: 518,
    topSpeedMph: 184,
    locationName: "San Francisco, CA",
    timestamp: Date.now() - i * 1000,
    isVerified: true,
  }));
  await assertSucceeds(
    ref.update({
      recentSpots: fiveSpots,
      totalSpotsCount: 5,
      uniqueSpotsCount: 5,
      totalScore: 4250,
      updatedAt: new Date(Date.now() + 1000),
    })
  );

  // Direct create with 5 recentSpots also succeeds without hitting expression limits
  const secondUid = "GGpfo5GqrkVDZAXw2UZB2QKaYfX3";
  const secondDb = testEnv.authenticatedContext(secondUid).firestore();
  await assertSucceeds(
    secondDb.collection("spotters").doc(secondUid).set(
      validSpotterPayload(secondUid, {
        recentSpots: fiveSpots,
        totalSpotsCount: 5,
        uniqueSpotsCount: 5,
        totalScore: 4250,
        createdAt: new Date(Date.now() + 1000),
        updatedAt: new Date(Date.now() + 1000),
      })
    )
  );

  // Invalid recentSpots[0] (missing key / wrong type / extra key) is rejected
  await assertFails(
    ref.update({
      recentSpots: [{ id: "bad", carName: "Test", extra: true }],
      updatedAt: new Date(Date.now() + 1000),
    })
  );
});

// --- USER WALLET, DAILY SNAP QUOTA & PREMIUM TIER TESTS ---

function validWalletPayload(userId, overrides = {}) {
  const pastTime = new Date(Date.now() - 5000);
  return {
    userId,
    tier: "FREE",
    coinBalance: 150,
    dailySnapsUsed: 0,
    bonusSnapsToday: 0,
    quotaDate: "2026-12-07",
    premiumSinceMs: 0,
    createdAt: pastTime,
    updatedAt: pastTime,
    ...overrides,
  };
}

test("User wallet: owner-only read/create/update, prevents negative coins, ghost fields, and cross-user tampering", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceWallet = aliceDb.collection("users").doc(ALICE_UID);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validWalletPayload(ALICE_UID)));

  // Reject negative coinBalance, invalid tier, or ghost field
  await assertFails(aliceWallet.set(validWalletPayload(ALICE_UID, { coinBalance: -10 })));
  await assertFails(aliceWallet.set(validWalletPayload(ALICE_UID, { tier: "VIP" })));
  await assertFails(aliceWallet.set(validWalletPayload(ALICE_UID, { admin: true })));

  // Valid wallet create succeeds
  await assertSucceeds(aliceWallet.set(validWalletPayload(ALICE_UID)));
  await assertSucceeds(aliceWallet.get());

  // Valid partial update: spend free earned coins for a bonus snap
  await assertSucceeds(
    aliceWallet.update({
      coinBalance: 100,
      bonusSnapsToday: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Free-only release: upgrading to PREMIUM or injecting purchase tokens must be rejected
  await assertFails(
    aliceWallet.update({
      tier: "PREMIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceWallet.update({
      lastPurchaseToken: "play_tok_abc",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt / userId tampering rejected
  await assertFails(
    aliceWallet.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/list/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});


