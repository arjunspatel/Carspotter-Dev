package com.example.model

enum class RarityTier(val label: String, val basePoints: Int, val colorHex: Long) {
    COMMON("Common", 50, 0xFF64748BL),
    UNCOMMON("Uncommon", 150, 0xFF0284C7L),
    RARE("Rare", 400, 0xFF4F46E5L),
    EXOTIC("Exotic", 850, 0xFFD97706L),
    LEGENDARY("Hypercar / Legendary", 1800, 0xFFDC2626L)
}

data class CarSpot(
    val id: String = "",
    val make: String = "",
    val model: String = "",
    val year: Int = 0,
    val trim: String = "",
    val rarityTier: RarityTier = RarityTier.COMMON,
    val rarityScore: Int = 1,
    val pointsAwarded: Int = 0,
    val horsepower: Int = 0,
    val zeroToSixtyMph: Double = 0.0,
    val topSpeedMph: Int = 0,
    val estimatedPriceUsd: Long = 0L,
    val engineType: String = "",
    val drivetrain: String = "",
    val description: String = "",
    val trivia: String = "",
    val photoUri: String? = null,
    val locationName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = 0L,
    val isAuthentic: Boolean = true,
    val antiCheatConfidence: Float = 1.0f,
    val antiCheatDetails: String = "",
    val isFirstDiscovery: Boolean = false
)

data class AntiCheatResult(
    val isAuthentic: Boolean,
    val confidence: Float,
    val verdict: String,
    val details: String,
    val detectionFlags: List<String>
)

data class RecentSpotSummary(
    val id: String = "",
    val carName: String = "",
    val rarityTier: RarityTier = RarityTier.COMMON,
    val pointsEarned: Int = 0,
    val horsepower: Int = 0,
    val topSpeedMph: Int = 0,
    val locationName: String = "",
    val timestamp: Long = 0L,
    val isVerified: Boolean = true
)

data class SpotterProfile(
    val userId: String = "",
    val username: String = "Spotter",
    val handle: String = "@spotter",
    val avatarUrl: String? = null,
    val totalScore: Int = 0,
    val uniqueSpotsCount: Int = 0,
    val totalSpotsCount: Int = 0,
    val rankTitle: String = "Rookie Spotter (Tier I)",
    val topCar: String = "",
    val topHorsepower: Int = 0,
    val topSpeedMph: Int = 0,
    val isPublicProfile: Boolean = true,
    val recentSpots: List<RecentSpotSummary> = emptyList()
)

data class UserProfile(
    val id: String = "",
    val username: String = "Spotter",
    val handle: String = "@spotter",
    val avatarUrl: String? = null,
    val totalScore: Int = 0,
    val rankTitle: String = "Rookie Spotter (Tier I)",
    val uniqueSpotsCount: Int = 0,
    val totalSpotsCount: Int = 0,
    val globalRank: Int = 1
)

enum class FriendRequestStatus(val rawValue: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    DECLINED("declined")
}

enum class FriendRelationStatus {
    NONE,
    REQUEST_SENT,
    REQUEST_RECEIVED,
    FRIENDS
}

enum class LeaderboardCategory(val label: String, val shortLabel: String) {
    POINTS("Most Points", "Points"),
    CARS_SNAPPED("Most Cars Snapped", "Cars"),
    UNIQUE_MODELS("Unique Models", "Models"),
    MAX_HORSEPOWER("Peak Horsepower", "Peak HP")
}

enum class LeaderboardTimeframe(val label: String) {
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    ALL_TIME("All Time")
}

data class FriendRequest(
    val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val senderName: String = "Spotter",
    val senderHandle: String = "@spotter",
    val senderAvatarUrl: String? = null,
    val receiverName: String = "Spotter",
    val receiverHandle: String = "@spotter",
    val receiverAvatarUrl: String? = null,
    val status: FriendRequestStatus = FriendRequestStatus.PENDING,
    val createdAtMs: Long = 0L
)

data class LeaderboardEntry(
    val userId: String = "",
    val rank: Int,
    val username: String,
    val handle: String,
    val totalScore: Int,
    val totalCars: Int = 0,
    val uniqueSpots: Int,
    val topHorsepower: Int = 0,
    val topCar: String,
    val isCurrentUser: Boolean = false,
    val badge: String = "Spotter",
    val avatarUrl: String? = null
)

data class FriendActivity(
    val id: String,
    val friendId: String,
    val username: String,
    val handle: String,
    val avatarUrl: String? = null,
    val carName: String,
    val rarityTier: RarityTier,
    val pointsEarned: Int,
    val location: String,
    val timeAgo: String,
    val friendTopCar: String = "",
    val friendTopHorsepower: Int = 0,
    val friendTopSpeedMph: Int = 0,
    val isVerified: Boolean = true
)

data class PlayerSearchResult(
    val id: String,
    val username: String,
    val handle: String,
    val avatarUrl: String? = null,
    val rankTitle: String,
    val totalScore: Int,
    val spotsCount: Int,
    val topCar: String,
    val topHorsepower: Int = 0,
    val topSpeedMph: Int = 0,
    val friendStatus: FriendRelationStatus = FriendRelationStatus.NONE,
    val isFriend: Boolean = false
)

data class RadarSighting(
    val carSpot: CarSpot,
    val spotterUserId: String,
    val spotterName: String,
    val spotterHandle: String,
    val spotterAvatarUrl: String? = null,
    val isOwnSpot: Boolean
)

enum class MembershipTier(
    val displayName: String,
    val dailySnapLimit: Int,
    val coinMultiplier: Double
) {
    FREE("Free Tier", 5, 1.0),
    PREMIUM("Apex Pro", 25, 1.5)
}

data class UserWallet(
    val userId: String = "",
    val tier: MembershipTier = MembershipTier.FREE,
    val coinBalance: Int = SpotEconomyConfig.INITIAL_WELCOME_COINS,
    val dailySnapsUsed: Int = 0,
    val bonusSnapsToday: Int = 0,
    val quotaDate: String = "",
    val premiumSinceMs: Long = 0L,
    val lastPurchaseToken: String? = null
) {
    val isPremium: Boolean get() = tier == MembershipTier.PREMIUM
    val baseDailyLimit: Int get() = tier.dailySnapLimit
    val totalDailyLimit: Int get() = baseDailyLimit + bonusSnapsToday
    val remainingSnapsToday: Int get() = (totalDailyLimit - dailySnapsUsed).coerceAtLeast(0)

    fun normalizedForDate(todayDate: String): UserWallet {
        return if (quotaDate == todayDate) {
            this
        } else {
            copy(
                dailySnapsUsed = 0,
                bonusSnapsToday = 0,
                quotaDate = todayDate
            )
        }
    }
}

data class SnapBoosterPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val extraSnaps: Int,
    val coinCost: Int,
    val badge: String? = null
)

data class IapOffer(
    val productId: String,
    val title: String,
    val subtitle: String,
    val fallbackPrice: String,
    val coinsGranted: Int,
    val grantsPremium: Boolean,
    val badge: String? = null
)

object SpotEconomyConfig {
    const val INITIAL_WELCOME_COINS = 150
    const val FREE_DAILY_SNAPS = 5
    const val PREMIUM_DAILY_SNAPS = 25
    const val APEX_PRO_BONUS_COINS = 500

    const val PRODUCT_APEX_PRO = "apex_pro_pass"
    const val PRODUCT_COINS_300 = "coins_300"
    const val PRODUCT_COINS_750 = "coins_750"
    const val PRODUCT_COINS_2000 = "coins_2000"

    val snapBoosterPacks = listOf(
        SnapBoosterPack(
            id = "snap_1",
            title = "+1 Spot Today",
            subtitle = "Instant single snap refill",
            extraSnaps = 1,
            coinCost = 50
        ),
        SnapBoosterPack(
            id = "snap_3",
            title = "+3 Spots Pack",
            subtitle = "20% savings per spot",
            extraSnaps = 3,
            coinCost = 120,
            badge = "POPULAR"
        ),
        SnapBoosterPack(
            id = "snap_8",
            title = "+8 Track Day Pack",
            subtitle = "Built for car meets & shows",
            extraSnaps = 8,
            coinCost = 250,
            badge = "BEST VALUE"
        )
    )

    val apexProOffer = IapOffer(
        productId = PRODUCT_APEX_PRO,
        title = "Apex Pro Pass",
        subtitle = "25 daily snaps, 1.5x coins per spot & +500 bonus coins",
        fallbackPrice = "$4.99",
        coinsGranted = APEX_PRO_BONUS_COINS,
        grantsPremium = true,
        badge = "PREMIUM"
    )

    val coinPackOffers = listOf(
        IapOffer(
            productId = PRODUCT_COINS_300,
            title = "300 Spot Coins",
            subtitle = "Unlocks up to 6 extra daily spots",
            fallbackPrice = "$0.99",
            coinsGranted = 300,
            grantsPremium = false
        ),
        IapOffer(
            productId = PRODUCT_COINS_750,
            title = "750 Spot Coins",
            subtitle = "Best for weekend rallies (+25% bonus)",
            fallbackPrice = "$2.99",
            coinsGranted = 750,
            grantsPremium = false,
            badge = "POPULAR"
        ),
        IapOffer(
            productId = PRODUCT_COINS_2000,
            title = "2,000 Spot Coins",
            subtitle = "Pro collector vault (+40% bonus)",
            fallbackPrice = "$6.99",
            coinsGranted = 2000,
            grantsPremium = false,
            badge = "BEST VALUE"
        )
    )

    val allIapOffers: List<IapOffer> = listOf(apexProOffer) + coinPackOffers

    fun currentQuotaDate(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun computeCoinsForSpot(rarityTier: RarityTier, isPremium: Boolean): Int {
        val base = when (rarityTier) {
            RarityTier.COMMON -> 10
            RarityTier.UNCOMMON -> 20
            RarityTier.RARE -> 35
            RarityTier.EXOTIC -> 60
            RarityTier.LEGENDARY -> 100
        }
        return if (isPremium) kotlin.math.round(base * MembershipTier.PREMIUM.coinMultiplier).toInt() else base
    }
}


