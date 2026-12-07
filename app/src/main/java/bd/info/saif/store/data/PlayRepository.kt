package bd.info.saif.store.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray

/**
 * PlayRepository — the ONE data-layer interface to the Play catalog
 * (architecture.md, F02). Screens only ever talk to this interface,
 * never to a network client directly, so swapping the seed
 * implementation for the live Play client changes no screen code.
 *
 * ## HONEST STATUS (v1, 2026-12-08)
 * The live Play connection is NOT implemented. There is no public Play
 * catalog API, and no endpoints were copied from any implementation —
 * the task forbids it, and inventing endpoints would be a lie. What
 * ships in v1 is [SeedPlayRepository]: the same interface, served from
 * the Room cache seeded with a small set of well-known free Play apps
 * (see [SeedData]). Browse, search, details, wishlist, blacklist and
 * update-checks all work end to end on that seed. Sign-in and APK
 * downloads are the remaining hard part: they need the live Play
 * client (own Google account in v1, token dispenser in M5), and the
 * code says so wherever it matters instead of faking a success.
 * Seed rows are real public facts (package name, title, developer) with
 * fresh one-line summaries written here — not Play's copy, not
 * Aurora's copy. Ratings/sizes are seed approximations.
 */

data class AppDetails(
    val app: CatalogAppEntity,
    val versions: List<CatalogVersionEntity>,
    val reviews: List<ReviewEntity>,
    val installed: InstalledAppEntity?,
    val isWishlisted: Boolean,
    val isBlacklisted: Boolean,
    val latestDownload: DownloadEntity?
)

interface PlayRepository {
    suspend fun search(query: String): List<CatalogAppEntity>
    suspend fun appDetails(packageName: String): CatalogAppEntity?
    suspend fun forYou(): List<CatalogAppEntity>
    suspend fun topCharts(list: String): List<CatalogAppEntity>
    suspend fun categories(): List<String>
    suspend fun appsInCategory(category: String): List<CatalogAppEntity>
    suspend fun games(): List<CatalogAppEntity>
    suspend fun onSale(): List<CatalogAppEntity>
    suspend fun versions(packageName: String): List<CatalogVersionEntity>
    suspend fun latestVersion(packageName: String): CatalogVersionEntity?
}

/** Seed implementation — serves the Room cache, nothing else. */
class SeedPlayRepository(private val db: SaifStoreDatabase) : PlayRepository {
    private val dao = db.catalogDao()

    override suspend fun search(query: String): List<CatalogAppEntity> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        // FTS first (prefix match per word); LIKE fallback if FTS finds
        // nothing or the query cannot be expressed in MATCH syntax.
        val ftsQuery = q.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { "\"${it.replace("\"", "")}\"*" }
        return try {
            val fts = dao.searchFts(ftsQuery)
            if (fts.isNotEmpty()) fts else dao.searchLike(q)
        } catch (_: Exception) {
            dao.searchLike(q)
        }
    }

    override suspend fun appDetails(packageName: String): CatalogAppEntity? =
        dao.getApp(packageName)

    override suspend fun forYou(): List<CatalogAppEntity> =
        dao.topRated(12).first()

    override suspend fun topCharts(list: String): List<CatalogAppEntity> =
        when (list) {
            "grossing" -> dao.topGrossing(20).first()
            "trending" -> dao.trending(20).first()
            "paid" -> dao.topPaid(20).first()
            else -> dao.topFree(20).first()
        }

    override suspend fun categories(): List<String> =
        dao.allCategories().first()

    override suspend fun appsInCategory(category: String): List<CatalogAppEntity> =
        dao.appsInCategory(category).first()

    override suspend fun games(): List<CatalogAppEntity> =
        dao.appsInCategory("Games").first()

    override suspend fun onSale(): List<CatalogAppEntity> =
        dao.topPaid(20).first() // seed has no paid apps — honestly empty

    override suspend fun versions(packageName: String): List<CatalogVersionEntity> =
        dao.getVersions(packageName)

    override suspend fun latestVersion(packageName: String): CatalogVersionEntity? =
        dao.getLatestVersion(packageName)
}

/** Small JSON helpers for the *_json columns (no extra dependency). */
fun jsonStrings(json: String): List<String> = try {
    val arr = JSONArray(json)
    List(arr.length()) { arr.optString(it) }
} catch (_: Exception) {
    emptyList()
}

fun jsonStringList(values: List<String>): String =
    JSONArray(values).toString()

/**
 * Seed catalog — well-known free Play apps, as public facts with fresh
 * summaries. Ratings/sizes are approximations. apk_url is EMPTY on
 * purpose: there are no bytes to download until the live Play client
 * lands, and an empty URL must fail honestly (see StoreRepository).
 */
object SeedData {
    private fun app(
        pkg: String, title: String, author: String, summary: String,
        rating: Float, ratingsCount: Int, sizeMb: Long, category: String,
        versionName: String, versionCode: Int, minSdk: Int,
        permissions: List<String>, contentRating: String = "Everyone",
        containsAds: Boolean = false
    ): Pair<CatalogAppEntity, CatalogVersionEntity> {
        val now = System.currentTimeMillis()
        val app = CatalogAppEntity(
            packageName = pkg,
            title = title,
            summary = summary,
            description = summary,
            author = author,
            rating = rating,
            ratingsCount = ratingsCount,
            priceCents = 0,
            sizeBytes = sizeMb * 1024 * 1024,
            contentRating = contentRating,
            containsAds = containsAds,
            minSdk = minSdk,
            suggestedVersionCode = versionCode,
            lastUpdatedAt = now,
            categoriesJson = jsonStringList(listOf(category)),
            cachedAt = now,
            createdAt = now,
            updatedAt = now
        )
        val version = CatalogVersionEntity(
            packageName = pkg,
            versionCode = versionCode,
            versionName = versionName,
            apkUrl = "", // No bytes until the live Play client lands.
            apkSha256 = "",
            apkSizeBytes = sizeMb * 1024 * 1024,
            minSdk = minSdk,
            permissionsJson = jsonStringList(permissions)
        )
        return app to version
    }

    val APPS: List<Pair<CatalogAppEntity, CatalogVersionEntity>> = listOf(
        app(
            "org.telegram.messenger", "Telegram", "Telegram FZ-LLC",
            "Fast, private messaging with groups, channels and files.",
            4.3f, 15_000_000, 45, "Communication",
            "11.5.0", 48002, 23,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.READ_EXTERNAL_STORAGE", "android.permission.CAMERA", "android.permission.RECORD_AUDIO")
        ),
        app(
            "com.whatsapp", "WhatsApp", "Meta",
            "Simple messaging and calls with the people you know.",
            4.4f, 210_000_000, 65, "Communication",
            "2.25.1.80", 2_251_080, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.CAMERA", "android.permission.RECORD_AUDIO", "android.permission.READ_CONTACTS")
        ),
        app(
            "com.facebook.katana", "Facebook", "Meta",
            "Keep up with friends, groups and the pages you follow.",
            4.0f, 180_000_000, 75, "Social",
            "480.0.0", 480_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.CAMERA", "android.permission.ACCESS_FINE_LOCATION"),
            containsAds = true
        ),
        app(
            "com.instagram.android", "Instagram", "Meta",
            "Photos, reels and stories from people you follow.",
            4.0f, 160_000_000, 70, "Social",
            "360.0.0", 360_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.CAMERA", "android.permission.ACCESS_FINE_LOCATION"),
            containsAds = true
        ),
        app(
            "com.google.android.youtube", "YouTube", "Google LLC",
            "Watch videos, music and live streams, anywhere.",
            4.3f, 190_000_000, 55, "Entertainment",
            "20.10.35", 20_103_500, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.WAKE_LOCK")
        ),
        app(
            "com.spotify.music", "Spotify", "Spotify AB",
            "Music and podcasts for every mood, on demand.",
            4.5f, 60_000_000, 80, "Music & Audio",
            "9.0.60", 9_006_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.WAKE_LOCK", "android.permission.BLUETOOTH_CONNECT"),
            containsAds = true
        ),
        app(
            "com.netflix.mediaclient", "Netflix", "Netflix, Inc.",
            "Films and series, streamed or saved for offline.",
            4.0f, 25_000_000, 40, "Entertainment",
            "9.20.0", 9_200_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.WAKE_LOCK")
        ),
        app(
            "com.microsoft.office.word", "Microsoft Word", "Microsoft Corporation",
            "Write and edit documents on your phone.",
            4.6f, 8_000_000, 95, "Productivity",
            "16.0.18", 16_001_800, 26,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.READ_EXTERNAL_STORAGE")
        ),
        app(
            "com.canva.editor", "Canva", "Canva",
            "Design posters, videos and social posts in minutes.",
            4.8f, 25_000_000, 45, "Art & Design",
            "2.270.0", 2_270_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.CAMERA")
        ),
        app(
            "org.mozilla.firefox", "Firefox", "Mozilla",
            "A fast browser that keeps your data yours.",
            4.5f, 8_000_000, 90, "Communication",
            "140.0.0", 140_000_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.ACCESS_FINE_LOCATION", "android.permission.CAMERA")
        ),
        app(
            "com.duolingo", "Duolingo", "Duolingo",
            "Learn a language a few minutes at a time.",
            4.7f, 18_000_000, 35, "Education",
            "6.25.0", 6_250_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.RECORD_AUDIO")
        ),
        app(
            "com.zhiliaoapp.musically", "TikTok", "TikTok Pte. Ltd.",
            "Short videos, made and watched by everyone.",
            4.3f, 90_000_000, 85, "Social",
            "41.5.0", 41_500_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.CAMERA", "android.permission.RECORD_AUDIO"),
            containsAds = true
        ),
        app(
            "com.supercell.clashofclans", "Clash of Clans", "Supercell",
            "Build a village, raise an army, battle other players.",
            4.4f, 60_000_000, 300, "Games",
            "17.515.0", 17_515_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.WAKE_LOCK"),
            contentRating = "Everyone 10+"
        ),
        app(
            "com.king.candycrushsaga", "Candy Crush Saga", "King",
            "Match sweets through hundreds of puzzle levels.",
            4.6f, 80_000_000, 110, "Games",
            "1.310.0", 1_310_000, 24,
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.WAKE_LOCK"),
            containsAds = true
        )
    )

    /** A few seed reviews, written fresh — not Play's copy. */
    fun seedReviews(): List<ReviewEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            ReviewEntity(
                packageName = "org.telegram.messenger", author = "Rafi",
                rating = 5, text = "Fast and light. Groups and files just work.",
                reviewedAt = now - 5L * 24 * 60 * 60 * 1000, cachedAt = now,
                createdAt = now
            ),
            ReviewEntity(
                packageName = "org.telegram.messenger", author = "Nusrat",
                rating = 4, text = "Good, but I wish the video calls were steadier.",
                reviewedAt = now - 12L * 24 * 60 * 60 * 1000, cachedAt = now,
                createdAt = now,
                developerReply = "Thanks — call quality is being worked on."
            ),
            ReviewEntity(
                packageName = "com.whatsapp", author = "Tanvir",
                rating = 5, text = "Everyone I know is here, so it stays.",
                reviewedAt = now - 3L * 24 * 60 * 60 * 1000, cachedAt = now,
                createdAt = now
            ),
            ReviewEntity(
                packageName = "com.duolingo", author = "Mim",
                rating = 5, text = "Five minutes a day and it actually sticks.",
                reviewedAt = now - 8L * 24 * 60 * 60 * 1000, cachedAt = now,
                createdAt = now
            )
        )
    }
}
