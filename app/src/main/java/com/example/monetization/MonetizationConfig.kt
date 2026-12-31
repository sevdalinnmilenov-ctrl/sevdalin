package com.example.monetization

/**
 * Centralized Google Play Billing & Google AdMob configuration.
 *
 * IMPORTANT BEFORE PUBLISHING TO GOOGLE PLAY:
 * 1. Replace AdMob test IDs below (and APPLICATION_ID in AndroidManifest.xml)
 *    with your live IDs from https://admob.google.com
 * 2. Create the exact one-time product IDs below inside Google Play Console ->
 *    Monetize with Play -> Products -> In-app products.
 */
object MonetizationConfig {
    // Official Google AdMob TEST unit IDs (safe for development & review)
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    // Google Play In-App Product IDs (one-time purchases)
    const val PRODUCT_PRO_LIFETIME = "bilgi_pro_lifetime"
    const val PRODUCT_COINS_100 = "coins_100"
    const val PRODUCT_COINS_300 = "coins_300"
    const val PRODUCT_COINS_800 = "coins_800"

    val ALL_INAPP_PRODUCT_IDS = listOf(
        PRODUCT_PRO_LIFETIME,
        PRODUCT_COINS_100,
        PRODUCT_COINS_300,
        PRODUCT_COINS_800,
    )

    val CONSUMABLE_COIN_AMOUNTS = mapOf(
        PRODUCT_COINS_100 to 100L,
        PRODUCT_COINS_300 to 300L,
        PRODUCT_COINS_800 to 800L,
    )

    // Balanced in-app economy values
    const val STARTING_COINS = 100L
    const val REWARDED_AD_COINS = 50L
    const val COINS_PER_CORRECT = 5
    const val PERFECT_QUIZ_COIN_BONUS = 15

    // Quiz lifeline costs
    const val COST_FIFTY_FIFTY = 30L
    const val COST_HINT = 40L
    const val COST_EXTRA_TIME = 25L
    const val EXTRA_TIME_SECONDS = 15
}

data class StoreOffer(
    val productId: String,
    val title: String,
    val description: String,
    val coinsGranted: Long,
    val isPro: Boolean,
    val badgeLabel: String? = null,
    val fallbackPriceLabel: String,
)

val DEFAULT_STORE_OFFERS = listOf(
    StoreOffer(
        productId = MonetizationConfig.PRODUCT_PRO_LIFETIME,
        title = "Bilgi Atlası Pro",
        description = "Tüm banner reklamları kaldır, testlerden 2x Altın kazan ve sınırsız 50/50 joker kullan.",
        coinsGranted = 0L,
        isPro = true,
        badgeLabel = "TEK SEFERLİK",
        fallbackPriceLabel = "Play Store'da Gör",
    ),
    StoreOffer(
        productId = MonetizationConfig.PRODUCT_COINS_100,
        title = "100 Altın",
        description = "Jokerler ve ipuçları için hızlı başlangıç paketi.",
        coinsGranted = 100L,
        isPro = false,
        fallbackPriceLabel = "Play Store'da Gör",
    ),
    StoreOffer(
        productId = MonetizationConfig.PRODUCT_COINS_300,
        title = "300 Altın",
        description = "Düzenli test çözenler için en dengeli paket.",
        coinsGranted = 300L,
        isPro = false,
        badgeLabel = "POPÜLER",
        fallbackPriceLabel = "Play Store'da Gör",
    ),
    StoreOffer(
        productId = MonetizationConfig.PRODUCT_COINS_800,
        title = "800 Altın",
        description = "Büyük altın sandığı — uzun süre joker ve ipucu desteği.",
        coinsGranted = 800L,
        isPro = false,
        badgeLabel = "EN AVANTAJLI",
        fallbackPriceLabel = "Play Store'da Gör",
    ),
)
