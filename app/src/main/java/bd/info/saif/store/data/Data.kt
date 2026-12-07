package bd.info.saif.store.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * SaifStore data layer — Room translation of replica/schema.sql.
 * Single local database, one user, on-device. Auth tokens NEVER live
 * here — they live in EncryptedSharedPreferences (see Prefs.kt).
 * Times are INTEGER epoch ms (SQLite has no timestamptz).
 *
 * v1 (2026-12-08): Play-only schema (F-Droid removed by user decision).
 * The FTS4 table is Room-managed (@Fts4 with contentEntity); the Play
 * catalog refresh issues an FTS 'rebuild' after bulk writes (see
 * schema.sql — a plain DELETE inside the UPDATE trigger can leave
 * stale terms in the FTS pending list).
 */

// ---------------------------------------------------------------- entities

@Entity(tableName = "catalog_apps")
data class CatalogAppEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    val title: String,
    val summary: String = "",
    val description: String = "",
    @ColumnInfo(name = "icon_url") val iconUrl: String? = null,
    val author: String? = null,
    val website: String? = null,
    val changelog: String? = null,
    @ColumnInfo(name = "suggested_version_code") val suggestedVersionCode: Int? = null,
    val rating: Float? = null,
    @ColumnInfo(name = "ratings_count") val ratingsCount: Int? = null,
    @ColumnInfo(name = "price_cents") val priceCents: Int = 0,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long? = null,
    @ColumnInfo(name = "content_rating") val contentRating: String? = null,
    @ColumnInfo(name = "contains_ads") val containsAds: Boolean = false,
    @ColumnInfo(name = "in_app_purchases") val inAppPurchases: Boolean = false,
    @ColumnInfo(name = "screenshots_json") val screenshotsJson: String = "[]",
    @ColumnInfo(name = "trackers_json") val trackersJson: String = "[]",
    @ColumnInfo(name = "min_sdk") val minSdk: Int? = null,
    @ColumnInfo(name = "added_at") val addedAt: Long? = null,
    @ColumnInfo(name = "last_updated_at") val lastUpdatedAt: Long? = null,
    @ColumnInfo(name = "categories") val categoriesJson: String = "[]",
    @ColumnInfo(name = "cached_at") val cachedAt: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0
)

@Entity(
    tableName = "catalog_app_categories",
    primaryKeys = ["package_name", "category"],
    foreignKeys = [ForeignKey(
        entity = CatalogAppEntity::class,
        parentColumns = ["package_name"],
        childColumns = ["package_name"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("category")]
)
data class CatalogAppCategoryEntity(
    @ColumnInfo(name = "package_name") val packageName: String,
    val category: String
)

@Entity(
    tableName = "catalog_versions",
    primaryKeys = ["package_name", "version_code"],
    foreignKeys = [ForeignKey(
        entity = CatalogAppEntity::class,
        parentColumns = ["package_name"],
        childColumns = ["package_name"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("package_name", "added_at")]
)
data class CatalogVersionEntity(
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "version_code") val versionCode: Int,
    @ColumnInfo(name = "version_name") val versionName: String,
    @ColumnInfo(name = "apk_url") val apkUrl: String,
    @ColumnInfo(name = "apk_sha256") val apkSha256: String,
    @ColumnInfo(name = "apk_size_bytes") val apkSizeBytes: Long,
    @ColumnInfo(name = "min_sdk") val minSdk: Int = 0,
    @ColumnInfo(name = "target_sdk") val targetSdk: Int? = null,
    @ColumnInfo(name = "signer_sha256") val signerSha256: String? = null,
    @ColumnInfo(name = "permissions_json") val permissionsJson: String = "[]",
    @ColumnInfo(name = "splits_json") val splitsJson: String = "[]",
    @ColumnInfo(name = "patch_size_bytes") val patchSizeBytes: Long? = null,
    @ColumnInfo(name = "patch_url") val patchUrl: String? = null,
    @ColumnInfo(name = "added_at") val addedAt: Long? = null
)

/** FTS4 search index over the cached catalog (Room-managed triggers). */
@Fts4(contentEntity = CatalogAppEntity::class)
@Entity(tableName = "catalog_apps_fts")
data class CatalogAppFtsEntity(
    val title: String,
    val summary: String,
    val description: String
)

@Entity(tableName = "installed_apps")
data class InstalledAppEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "version_name") val versionName: String,
    @ColumnInfo(name = "version_code") val versionCode: Int,
    @ColumnInfo(name = "installed_at") val installedAt: Long? = null,
    @ColumnInfo(name = "installer_source") val installerSource: String = "unknown",
    @ColumnInfo(name = "signature_sha256") val signatureSha256: String? = null,
    val favourite: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0
)

@Entity(
    tableName = "downloads",
    foreignKeys = [ForeignKey(
        entity = CatalogAppEntity::class,
        parentColumns = ["package_name"],
        childColumns = ["package_name"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("package_name"), Index("state", "created_at")]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "version_code") val versionCode: Int,
    val state: String = "queued",
    @ColumnInfo(name = "progress_bytes") val progressBytes: Long = 0,
    @ColumnInfo(name = "total_bytes") val totalBytes: Long = 0,
    @ColumnInfo(name = "file_path") val filePath: String? = null,
    @ColumnInfo(name = "files_json") val filesJson: String = "[]",
    @ColumnInfo(name = "delete_after_install") val deleteAfterInstall: Boolean = false,
    val error: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0
)

@Entity(
    tableName = "download_history",
    indices = [Index("package_name", "downloaded_at")]
)
data class DownloadHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "version_code") val versionCode: Int,
    @ColumnInfo(name = "downloaded_at") val downloadedAt: Long,
    @ColumnInfo(name = "file_path") val filePath: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0
)

@Entity(
    tableName = "updates",
    foreignKeys = [ForeignKey(
        entity = InstalledAppEntity::class,
        parentColumns = ["package_name"],
        childColumns = ["package_name"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("held_back")]
)
data class UpdateEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "available_version_code") val availableVersionCode: Int,
    @ColumnInfo(name = "available_version_name") val availableVersionName: String,
    @ColumnInfo(name = "added_at") val addedAt: Long? = null,
    @ColumnInfo(name = "patch_size_bytes") val patchSizeBytes: Long? = null,
    @ColumnInfo(name = "new_permissions_json") val newPermissionsJson: String = "[]",
    @ColumnInfo(name = "held_back") val heldBack: Boolean = false,
    @ColumnInfo(name = "held_back_reason") val heldBackReason: String? = null,
    @ColumnInfo(name = "checked_at") val checkedAt: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0
)

@Entity(tableName = "blacklist")
data class BlacklistEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "added_at") val addedAt: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0
)

@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "added_at") val addedAt: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0
)

@Entity(
    tableName = "search_history",
    indices = [Index("searched_at")]
)
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    @ColumnInfo(name = "searched_at") val searchedAt: Long
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "anonymous" | "google"
    val email: String? = null,
    @ColumnInfo(name = "expires_at") val expiresAt: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0
)

@Entity(
    tableName = "spoof_profiles",
    foreignKeys = [ForeignKey(
        entity = AccountEntity::class,
        parentColumns = ["id"],
        childColumns = ["account_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("account_id")]
)
data class SpoofProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "account_id") val accountId: Long? = null,
    @ColumnInfo(name = "device_model") val deviceModel: String,
    @ColumnInfo(name = "device_profile_id") val deviceProfileId: String,
    val locale: String? = null,
    val language: String? = null,
    @ColumnInfo(name = "is_active") val isActive: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0
)

@Entity(
    tableName = "reviews",
    indices = [Index("package_name", "reviewed_at")]
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    val author: String,
    val rating: Int,
    val text: String = "",
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long? = null,
    @ColumnInfo(name = "developer_reply") val developerReply: String? = null,
    @ColumnInfo(name = "cached_at") val cachedAt: Long = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = 0
)

@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0
)

// -------------------------------------------------------------------- DAOs

@Dao
interface CatalogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApps(apps: List<CatalogAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApp(app: CatalogAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersions(versions: List<CatalogVersionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CatalogAppCategoryEntity>)

    @Query("SELECT COUNT(*) FROM catalog_apps")
    suspend fun appCount(): Int

    @Query("SELECT * FROM catalog_apps WHERE package_name = :pkg")
    suspend fun getApp(pkg: String): CatalogAppEntity?

    @Query("SELECT * FROM catalog_apps ORDER BY rating DESC LIMIT :limit")
    fun topRated(limit: Int): Flow<List<CatalogAppEntity>>

    @Query("SELECT * FROM catalog_apps WHERE price_cents = 0 ORDER BY rating DESC LIMIT :limit")
    fun topFree(limit: Int): Flow<List<CatalogAppEntity>>

    @Query("SELECT * FROM catalog_apps WHERE price_cents = 0 ORDER BY ratings_count DESC LIMIT :limit")
    fun topGrossing(limit: Int): Flow<List<CatalogAppEntity>>

    @Query("SELECT * FROM catalog_apps WHERE price_cents = 0 ORDER BY last_updated_at DESC LIMIT :limit")
    fun trending(limit: Int): Flow<List<CatalogAppEntity>>

    @Query("SELECT * FROM catalog_apps WHERE price_cents > 0 ORDER BY rating DESC LIMIT :limit")
    fun topPaid(limit: Int): Flow<List<CatalogAppEntity>>

    @Query(
        "SELECT * FROM catalog_apps WHERE rowid IN " +
            "(SELECT docid FROM catalog_apps_fts WHERE catalog_apps_fts MATCH :query)"
    )
    suspend fun searchFts(query: String): List<CatalogAppEntity>

    @Query(
        "SELECT * FROM catalog_apps WHERE title LIKE '%' || :q || '%' " +
            "OR summary LIKE '%' || :q || '%' OR author LIKE '%' || :q || '%' " +
            "ORDER BY rating DESC LIMIT 50"
    )
    suspend fun searchLike(q: String): List<CatalogAppEntity>

    @Query(
        "SELECT DISTINCT category FROM catalog_app_categories ORDER BY category"
    )
    fun allCategories(): Flow<List<String>>

    @Query(
        "SELECT a.* FROM catalog_apps a JOIN catalog_app_categories c " +
            "ON a.package_name = c.package_name WHERE c.category = :category " +
            "ORDER BY a.rating DESC"
    )
    fun appsInCategory(category: String): Flow<List<CatalogAppEntity>>

    @Query("SELECT * FROM catalog_versions WHERE package_name = :pkg ORDER BY version_code DESC")
    suspend fun getVersions(pkg: String): List<CatalogVersionEntity>

    @Query(
        "SELECT * FROM catalog_versions WHERE package_name = :pkg " +
            "ORDER BY version_code DESC LIMIT 1"
    )
    suspend fun getLatestVersion(pkg: String): CatalogVersionEntity?

    /** FTS rebuild after bulk catalog writes (see schema.sql quirk note). */
    @Query("INSERT INTO catalog_apps_fts(catalog_apps_fts) VALUES('rebuild')")
    suspend fun rebuildFts()
}

@Dao
interface InstalledDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<InstalledAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: InstalledAppEntity)

    @Query("SELECT * FROM installed_apps ORDER BY package_name")
    fun all(): Flow<List<InstalledAppEntity>>

    @Query("SELECT * FROM installed_apps WHERE package_name = :pkg")
    suspend fun get(pkg: String): InstalledAppEntity?

    @Query("SELECT * FROM installed_apps WHERE favourite = 1 ORDER BY package_name")
    fun favourites(): Flow<List<InstalledAppEntity>>

    @Query("UPDATE installed_apps SET favourite = :fav WHERE package_name = :pkg")
    suspend fun setFavourite(pkg: String, fav: Boolean)

    @Query("DELETE FROM installed_apps WHERE package_name = :pkg")
    suspend fun delete(pkg: String)

    @Query("DELETE FROM installed_apps WHERE package_name NOT IN (:kept)")
    suspend fun deleteNotIn(kept: List<String>)
}

@Dao
interface DownloadDao {
    @Insert
    suspend fun insert(download: DownloadEntity): Long

    @Update
    suspend fun update(download: DownloadEntity)

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun get(id: Long): DownloadEntity?

    @Query("SELECT * FROM downloads ORDER BY created_at DESC")
    fun all(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE state IN ('queued','downloading','paused','installing') ORDER BY created_at")
    fun active(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE package_name = :pkg ORDER BY created_at DESC LIMIT 1")
    suspend fun latestFor(pkg: String): DownloadEntity?

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM downloads WHERE state IN ('failed','completed')")
    suspend fun deleteFinished()
}

@Dao
interface DownloadHistoryDao {
    @Insert
    suspend fun insert(row: DownloadHistoryEntity)

    @Query("SELECT * FROM download_history ORDER BY downloaded_at DESC LIMIT 100")
    fun recent(): Flow<List<DownloadHistoryEntity>>

    @Query("DELETE FROM download_history WHERE downloaded_at < :before")
    suspend fun pruneOlderThan(before: Long)
}

@Dao
interface UpdateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(updates: List<UpdateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(update: UpdateEntity)

    @Query("SELECT * FROM updates ORDER BY package_name")
    fun all(): Flow<List<UpdateEntity>>

    @Query("SELECT COUNT(*) FROM updates WHERE held_back = 0")
    fun availableCount(): Flow<Int>

    @Query("DELETE FROM updates WHERE package_name = :pkg")
    suspend fun delete(pkg: String)

    @Query("DELETE FROM updates")
    suspend fun clear()
}

@Dao
interface BlacklistDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: BlacklistEntity)

    @Query("SELECT * FROM blacklist ORDER BY package_name")
    fun all(): Flow<List<BlacklistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM blacklist WHERE package_name = :pkg)")
    suspend fun isBlacklisted(pkg: String): Boolean

    @Query("DELETE FROM blacklist WHERE package_name = :pkg")
    suspend fun delete(pkg: String)
}

@Dao
interface WishlistDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: WishlistItemEntity)

    @Query("SELECT * FROM wishlist_items ORDER BY added_at DESC")
    fun all(): Flow<List<WishlistItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist_items WHERE package_name = :pkg)")
    suspend fun isWishlisted(pkg: String): Boolean

    @Query("DELETE FROM wishlist_items WHERE package_name = :pkg")
    suspend fun delete(pkg: String)
}

@Dao
interface SearchHistoryDao {
    @Insert
    suspend fun insert(row: SearchHistoryEntity)

    @Query("SELECT * FROM search_history ORDER BY searched_at DESC LIMIT 10")
    fun recent(): Flow<List<SearchHistoryEntity>>

    @Query("DELETE FROM search_history")
    suspend fun clear()
}

@Dao
interface AccountDao {
    @Insert
    suspend fun insert(account: AccountEntity): Long

    @Query("SELECT * FROM accounts ORDER BY id DESC LIMIT 1")
    fun current(): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts ORDER BY id DESC LIMIT 1")
    suspend fun currentOnce(): AccountEntity?

    @Query("SELECT * FROM accounts ORDER BY id DESC")
    fun all(): Flow<List<AccountEntity>>

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface SpoofDao {
    @Insert
    suspend fun insert(profile: SpoofProfileEntity): Long

    @Query("SELECT * FROM spoof_profiles ORDER BY id DESC")
    fun all(): Flow<List<SpoofProfileEntity>>

    @Query("SELECT * FROM spoof_profiles WHERE is_active = 1 LIMIT 1")
    suspend fun active(): SpoofProfileEntity?

    @Query("UPDATE spoof_profiles SET is_active = 0")
    suspend fun clearActive()

    @Query("UPDATE spoof_profiles SET is_active = 1 WHERE id = :id")
    suspend fun setActive(id: Long)

    @Query("DELETE FROM spoof_profiles WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ReviewDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reviews: List<ReviewEntity>)

    @Query("SELECT * FROM reviews WHERE package_name = :pkg ORDER BY reviewed_at DESC")
    fun forPackage(pkg: String): Flow<List<ReviewEntity>>

    @Query("DELETE FROM reviews WHERE package_name = :pkg")
    suspend fun deleteForPackage(pkg: String)
}

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM settings WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(setting: SettingEntity)

    @Query("SELECT * FROM settings")
    fun all(): Flow<List<SettingEntity>>
}

// ---------------------------------------------------------------- database

@Database(
    entities = [
        CatalogAppEntity::class,
        CatalogAppCategoryEntity::class,
        CatalogVersionEntity::class,
        CatalogAppFtsEntity::class,
        InstalledAppEntity::class,
        DownloadEntity::class,
        DownloadHistoryEntity::class,
        UpdateEntity::class,
        BlacklistEntity::class,
        WishlistItemEntity::class,
        SearchHistoryEntity::class,
        AccountEntity::class,
        SpoofProfileEntity::class,
        ReviewEntity::class,
        SettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SaifStoreDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun installedDao(): InstalledDao
    abstract fun downloadDao(): DownloadDao
    abstract fun downloadHistoryDao(): DownloadHistoryDao
    abstract fun updateDao(): UpdateDao
    abstract fun blacklistDao(): BlacklistDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun accountDao(): AccountDao
    abstract fun spoofDao(): SpoofDao
    abstract fun reviewDao(): ReviewDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: SaifStoreDatabase? = null

        fun get(context: Context): SaifStoreDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaifStoreDatabase::class.java,
                    "saifstore.db"
                ).build().also { INSTANCE = it }
            }
    }
}

/** The 12 settings keys seeded by schema.sql, with v1 defaults. */
object StoreSettings {
    const val THEME = "theme" // dark | light | system — default dark
    const val UPDATE_CHECK_FREQUENCY_HOURS = "update_check_frequency_hours"
    const val WIFI_ONLY_DOWNLOADS = "wifi_only_downloads"
    const val DELETE_APK_AFTER_INSTALL = "delete_apk_after_install"
    const val INSTALL_METHOD = "install_method" // session | root | shizuku
    const val NOTIFICATIONS = "notifications"
    const val SEARCH_HISTORY_ENABLED = "search_history_enabled"
    const val DOWNLOAD_HISTORY_ENABLED = "download_history_enabled"
    const val AUTO_UPDATE = "auto_update"
    const val SILENT_UPDATES = "silent_updates" // Android 17+; future, unverified
    const val SPOOF_ENABLED = "spoof_enabled" // M3 only
    const val ANONYMOUS_LOGIN = "anonymous_login" // M5 only (needs a dispenser)

    val DEFAULTS: Map<String, String> = mapOf(
        THEME to "dark",
        UPDATE_CHECK_FREQUENCY_HOURS to "6",
        WIFI_ONLY_DOWNLOADS to "0",
        DELETE_APK_AFTER_INSTALL to "1",
        INSTALL_METHOD to "session",
        NOTIFICATIONS to "1",
        SEARCH_HISTORY_ENABLED to "1",
        DOWNLOAD_HISTORY_ENABLED to "1",
        AUTO_UPDATE to "0",
        SILENT_UPDATES to "0",
        SPOOF_ENABLED to "0",
        ANONYMOUS_LOGIN to "0"
    )
}
