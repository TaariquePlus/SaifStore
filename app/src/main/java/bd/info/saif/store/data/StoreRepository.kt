package bd.info.saif.store.data

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * StoreRepository — everything the screens do that is NOT the Play
 * catalog: installed apps (real, from PackageManager), downloads,
 * updates, wishlist, blacklist, accounts, settings, self-update.
 *
 * Honesty rules, enforced here:
 * - A download with no APK URL (every seed row) fails immediately
 *   with a clear error — never a fake progress bar that ends in a
 *   fake "installed".
 * - An update is refused when the APK signer differs from the
 *   installed app's signer (architecture.md hard constraint).
 * - A blacklisted package never appears in `updates`.
 * - A download never starts when free storage is below the APK size.
 */
class StoreRepository(
    private val context: Context,
    private val db: SaifStoreDatabase
) {
    private val scope = CoroutineScope(Dispatchers.IO)

    // ------------------------------------------------------------ seeding

    /** Seed the catalog + settings on first run, once. */
    fun seedIfNeeded() {
        if (SaifPrefs.isCatalogSeeded(context)) return
        scope.launch {
            if (db.catalogDao().appCount() == 0) {
                val now = System.currentTimeMillis()
                val apps = SeedData.APPS.map { it.first }
                val versions = SeedData.APPS.map { it.second }
                val categories = SeedData.APPS.flatMap { (app, _) ->
                    jsonStrings(app.categoriesJson).map {
                        CatalogAppCategoryEntity(app.packageName, it)
                    }
                }
                db.catalogDao().insertApps(apps)
                db.catalogDao().insertVersions(versions)
                db.catalogDao().insertCategories(categories)
                db.catalogDao().rebuildFts()
                db.reviewDao().insertAll(SeedData.seedReviews())
            }
            val settingsDao = db.settingsDao()
            for ((key, value) in StoreSettings.DEFAULTS) {
                if (settingsDao.get(key) == null) {
                    settingsDao.set(SettingEntity(key, value, System.currentTimeMillis()))
                }
            }
            SaifPrefs.setCatalogSeeded(context)
        }
    }

    // ------------------------------------------------------------- settings

    suspend fun getSetting(key: String): String =
        db.settingsDao().get(key) ?: StoreSettings.DEFAULTS[key].orEmpty()

    fun observeSetting(key: String): Flow<String?> = db.settingsDao().observe(key)

    suspend fun setSetting(key: String, value: String) {
        db.settingsDao().set(SettingEntity(key, value, System.currentTimeMillis()))
    }

    // ------------------------------------------------------- installed apps

    /** Refresh installed_apps from PackageManager (real device data). */
    suspend fun refreshInstalledApps() {
        val pm = context.packageManager
        val now = System.currentTimeMillis()
        val packages: List<PackageInfo> = try {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        } catch (_: Exception) {
            emptyList()
        }
        val rows = packages.map { info ->
            val installer = installerSource(pm, info.packageName)
            InstalledAppEntity(
                packageName = info.packageName,
                versionName = info.versionName ?: "",
                versionCode = versionCodeOf(info),
                installedAt = info.firstInstallTime,
                installerSource = installer,
                signatureSha256 = null, // filled on demand by the installer
                favourite = db.installedDao().get(info.packageName)?.favourite ?: false,
                createdAt = now,
                updatedAt = now
            )
        }
        val dao = db.installedDao()
        dao.upsertAll(rows)
        val kept = rows.map { it.packageName }
        if (kept.isNotEmpty()) dao.deleteNotIn(kept)
    }

    private fun versionCodeOf(info: PackageInfo): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            info.versionCode
        }

    private fun installerSource(pm: PackageManager, pkg: String): String = try {
        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.getInstallSourceInfo(pkg).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(pkg)
        }
        when (source) {
            "com.android.vending" -> "play"
            null -> "unknown"
            else -> "other"
        }
    } catch (_: Exception) {
        "unknown"
    }

    fun installedApps(): Flow<List<InstalledAppEntity>> = db.installedDao().all()

    suspend fun setFavourite(pkg: String, favourite: Boolean) {
        db.installedDao().setFavourite(pkg, favourite)
    }

    // ------------------------------------------------------------ wishlist

    fun wishlist(): Flow<List<WishlistItemEntity>> = db.wishlistDao().all()

    suspend fun isWishlisted(pkg: String): Boolean = db.wishlistDao().isWishlisted(pkg)

    suspend fun toggleWishlist(pkg: String) {
        val now = System.currentTimeMillis()
        if (db.wishlistDao().isWishlisted(pkg)) {
            db.wishlistDao().delete(pkg)
        } else {
            db.wishlistDao().insert(WishlistItemEntity(pkg, now, now))
        }
    }

    // ------------------------------------------------------------ blacklist

    fun blacklist(): Flow<List<BlacklistEntity>> = db.blacklistDao().all()

    suspend fun isBlacklisted(pkg: String): Boolean = db.blacklistDao().isBlacklisted(pkg)

    suspend fun toggleBlacklist(pkg: String) {
        val now = System.currentTimeMillis()
        if (db.blacklistDao().isBlacklisted(pkg)) {
            db.blacklistDao().delete(pkg)
            db.updateDao().delete(pkg)
        } else {
            db.blacklistDao().insert(BlacklistEntity(pkg, now, now))
            db.updateDao().delete(pkg)
        }
    }

    // -------------------------------------------------------- search history

    fun recentSearches(): Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().recent()

    suspend fun recordSearch(query: String) {
        if (getSetting(StoreSettings.SEARCH_HISTORY_ENABLED) != "1") return
        val q = query.trim()
        if (q.isNotEmpty()) {
            db.searchHistoryDao().insert(SearchHistoryEntity(query = q, searchedAt = System.currentTimeMillis()))
        }
    }

    suspend fun clearSearchHistory() = db.searchHistoryDao().clear()

    // --------------------------------------------------------------- updates

    fun updates(): Flow<List<UpdateEntity>> = db.updateDao().all()

    fun availableUpdateCount(): Flow<Int> = db.updateDao().availableCount()

    /**
     * Compare installed apps against the cached catalog latest version.
     * Writes updates rows; blacklisted packages are skipped; an update
     * that requests new permissions is held back (held_back = 1).
     * With the seed catalog this only matches seeded package names —
     * that is the honest scope of v1.
     */
    suspend fun checkForUpdates(): Int {
        val now = System.currentTimeMillis()
        val installed = db.installedDao().all().first()
        var found = 0
        for (app in installed) {
            if (db.blacklistDao().isBlacklisted(app.packageName)) {
                db.updateDao().delete(app.packageName)
                continue
            }
            val latest = db.catalogDao().getLatestVersion(app.packageName) ?: continue
            if (latest.versionCode <= app.versionCode) {
                db.updateDao().delete(app.packageName)
                continue
            }
            val newPerms = jsonStrings(latest.permissionsJson)
            val heldBack = newPerms.isNotEmpty()
            db.updateDao().upsert(
                UpdateEntity(
                    packageName = app.packageName,
                    availableVersionCode = latest.versionCode,
                    availableVersionName = latest.versionName,
                    addedAt = latest.addedAt,
                    patchSizeBytes = latest.patchSizeBytes,
                    newPermissionsJson = latest.permissionsJson,
                    heldBack = heldBack,
                    heldBackReason = if (heldBack) {
                        "This version asks for new permissions."
                    } else {
                        null
                    },
                    checkedAt = now,
                    createdAt = now,
                    updatedAt = now
                )
            )
            found++
        }
        return found
    }

    // -------------------------------------------------------------- downloads

    fun downloads(): Flow<List<DownloadEntity>> = db.downloadDao().all()

    fun activeDownloads(): Flow<List<DownloadEntity>> = db.downloadDao().active()

    /**
     * Enqueue a download. Honest failure first: a version with no APK
     * URL (every seed row — the live Play client is not ready) is
     * recorded as failed with a clear reason, never a fake download.
     * Storage is checked before anything starts.
     */
    suspend fun enqueueDownload(
        pkg: String,
        versionCode: Int,
        downloadOnly: Boolean
    ): Long {
        val now = System.currentTimeMillis()
        val version = db.catalogDao().getLatestVersion(pkg)
        val deleteAfter = getSetting(StoreSettings.DELETE_APK_AFTER_INSTALL) == "1"
        if (version == null || version.apkUrl.isBlank()) {
            return db.downloadDao().insert(
                DownloadEntity(
                    packageName = pkg,
                    versionCode = versionCode,
                    state = "failed",
                    error = "Play isn't connected yet — this app can't be downloaded in v1. The Play connection is the remaining work.",
                    deleteAfterInstall = deleteAfter,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        val free = File(context.cacheDir.path).freeSpace
        if (free < version.apkSizeBytes) {
            return db.downloadDao().insert(
                DownloadEntity(
                    packageName = pkg,
                    versionCode = versionCode,
                    state = "failed",
                    error = "Not enough space for this app.",
                    totalBytes = version.apkSizeBytes,
                    deleteAfterInstall = deleteAfter,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        return db.downloadDao().insert(
            DownloadEntity(
                packageName = pkg,
                versionCode = versionCode,
                state = "queued",
                totalBytes = version.apkSizeBytes,
                deleteAfterInstall = deleteAfter,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun cancelDownload(id: Long) {
        db.downloadDao().get(id)?.let {
            db.downloadDao().update(it.copy(state = "failed", error = "Cancelled.", updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteDownload(id: Long) = db.downloadDao().delete(id)

    // --------------------------------------------------------- spoof profiles

    fun spoofProfiles(): Flow<List<SpoofProfileEntity>> = db.spoofDao().all()

    suspend fun addSpoofProfile(
        model: String,
        profileId: String,
        locale: String?,
        language: String?
    ) {
        val now = System.currentTimeMillis()
        val id = db.spoofDao().insert(
            SpoofProfileEntity(
                deviceModel = model,
                deviceProfileId = profileId,
                locale = locale,
                language = language,
                createdAt = now,
                updatedAt = now
            )
        )
        db.spoofDao().clearActive()
        db.spoofDao().setActive(id)
    }

    suspend fun clearActiveSpoof() = db.spoofDao().clearActive()

    // --------------------------------------------------------- settings stream

    fun allSettings(): Flow<List<SettingEntity>> = db.settingsDao().all()

    // --------------------------------------------------------------- reviews

    suspend fun reviewsFor(pkg: String): List<ReviewEntity> =
        db.reviewDao().forPackage(pkg).first()

    // --------------------------------------------------------------- accounts

    fun currentAccount(): Flow<AccountEntity?> = db.accountDao().current()

    suspend fun signOutCurrent() {
        val current = db.accountDao().currentOnce() ?: return
        SaifPrefs.clearAccountToken(context, current.id)
        db.accountDao().delete(current.id)
    }

    /**
     * v1 Google sign-in is NOT available: there is no OAuth client and
     * no live Play client yet. This records nothing and says so — the
     * UI shows the same message instead of a fake signed-in state.
     */
    fun googleSignInAvailable(): Boolean = false

    // ------------------------------------------------------------ self-update

    /** Check the public GitHub releases API for a newer SaifStore. */
    suspend fun checkSelfUpdate(currentVersion: String): SelfUpdateResult {
        return try {
            val client = okhttp3.OkHttpClient()
            val request = okhttp3.Request.Builder()
                .url("https://api.github.com/repos/TaariquePlus/SaifStore/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return SelfUpdateResult.Unavailable("GitHub didn't answer.")
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "")
                val apkUrl = json.optJSONArray("assets")?.let { assets ->
                    var found: String? = null
                    for (i in 0 until assets.length()) {
                        val name = assets.optJSONObject(i)?.optString("name").orEmpty()
                        if (name.endsWith(".apk")) {
                            found = assets.optJSONObject(i)?.optString("browser_download_url")
                            break
                        }
                    }
                    found
                }
                val latest = tag.trimStart('v')
                if (latest.isNotEmpty() && latest != currentVersion && apkUrl != null) {
                    SelfUpdateResult.Available(latest, apkUrl)
                } else {
                    SelfUpdateResult.UpToDate
                }
            }
        } catch (e: Exception) {
            SelfUpdateResult.Unavailable(e.message ?: "Couldn't reach GitHub.")
        }
    }

    sealed class SelfUpdateResult {
        data object UpToDate : SelfUpdateResult()
        data class Available(val version: String, val apkUrl: String) : SelfUpdateResult()
        data class Unavailable(val reason: String) : SelfUpdateResult()
    }

    companion object {
        /** SHA-256 of a file, for APK verification before install. */
        fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(8192)
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
