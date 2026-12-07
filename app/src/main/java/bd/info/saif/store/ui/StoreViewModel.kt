package bd.info.saif.store.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bd.info.saif.store.data.AccountEntity
import bd.info.saif.store.data.AppDetails
import bd.info.saif.store.data.BlacklistEntity
import bd.info.saif.store.data.CatalogAppEntity
import bd.info.saif.store.data.DownloadEntity
import bd.info.saif.store.data.InstalledAppEntity
import bd.info.saif.store.data.PlayRepository
import bd.info.saif.store.data.SearchHistoryEntity
import bd.info.saif.store.data.StoreRepository
import bd.info.saif.store.data.UpdateEntity
import bd.info.saif.store.data.WishlistItemEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * StoreViewModel — one view-model for the whole app (SaifNote
 * convention: the activity creates it via a factory). All screen
 * state comes from here; screens never touch a DAO directly.
 * The Play catalog comes from [PlayRepository] (seed in v1).
 */
class StoreViewModel(
    private val context: Context,
    val repository: StoreRepository,
    private val play: PlayRepository
) : ViewModel() {

    // ------------------------------------------------------------ home data

    val forYou: StateFlow<List<CatalogAppEntity>> =
        flow { emit(play.forYou()) }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val topFree: StateFlow<List<CatalogAppEntity>> =
        flow { emit(play.topCharts("free")) }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val games: StateFlow<List<CatalogAppEntity>> =
        flow { emit(play.games()) }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val categories: StateFlow<List<String>> =
        flow { emit(play.categories()) }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val installedApps: StateFlow<List<InstalledAppEntity>> =
        repository.installedApps()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val updates: StateFlow<List<UpdateEntity>> =
        repository.updates()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val updateCount: StateFlow<Int> =
        repository.availableUpdateCount()
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val downloads: StateFlow<List<DownloadEntity>> =
        repository.downloads()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val wishlist: StateFlow<List<WishlistItemEntity>> =
        repository.wishlist()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val blacklist: StateFlow<List<BlacklistEntity>> =
        repository.blacklist()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val currentAccount: StateFlow<AccountEntity?> =
        repository.currentAccount()
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val recentSearches: StateFlow<List<SearchHistoryEntity>> =
        repository.recentSearches()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val spoofProfiles: StateFlow<List<bd.info.saif.store.data.SpoofProfileEntity>> =
        repository.spoofProfiles()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /** All settings as a key→value map (Settings screen reads from this). */
    val settingsMap: StateFlow<Map<String, String>> =
        repository.allSettings()
            .map { list -> list.associate { it.key to it.value } }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    // ------------------------------------------------------------- UI state

    /** One-shot messages (snackbar): set, shown once, cleared by UI. */
    val message = MutableStateFlow<String?>(null)

    /** Search screen state. */
    val searchQuery = MutableStateFlow("")
    val searchResults = MutableStateFlow<List<CatalogAppEntity>>(emptyList())
    val searchLoading = MutableStateFlow(false)

    /** Details screen: the loaded AppDetails for the open package. */
    val details = MutableStateFlow<AppDetails?>(null)
    val detailsLoading = MutableStateFlow(false)

    /** Category list screen state. */
    val categoryApps = MutableStateFlow<List<CatalogAppEntity>>(emptyList())
    val categoryName = MutableStateFlow("")

    /** Update-check state (S10 pull). */
    val checkingUpdates = MutableStateFlow(false)

    /** Self-update check state (S17). */
    val selfUpdateState =
        MutableStateFlow<StoreRepository.SelfUpdateResult?>(null)
    val selfUpdateChecking = MutableStateFlow(false)

    /** Honest seed-only download block (shown as a dialog on details). */
    val downloadBlockedMessage = MutableStateFlow<String?>(null)

    init {
        refreshInstalled()
    }

    fun clearMessage() {
        message.value = null
    }

    // -------------------------------------------------------------- actions

    fun refreshInstalled() {
        viewModelScope.launch { repository.refreshInstalledApps() }
    }

    fun search(query: String) {
        searchQuery.value = query
        viewModelScope.launch {
            searchLoading.value = true
            val results = play.search(query)
            searchResults.value = results
            searchLoading.value = false
            repository.recordSearch(query)
        }
    }

    fun loadDetails(pkg: String) {
        viewModelScope.launch {
            detailsLoading.value = true
            val app = play.appDetails(pkg)
            if (app == null) {
                details.value = null
                detailsLoading.value = false
                return@launch
            }
            val versions = play.versions(pkg)
            val reviews = repository.reviewsFor(pkg)
            val installed = installedApps.value.firstOrNull { it.packageName == pkg }
            details.value = AppDetails(
                app = app,
                versions = versions,
                reviews = reviews,
                installed = installed,
                isWishlisted = repository.isWishlisted(pkg),
                isBlacklisted = repository.isBlacklisted(pkg),
                latestDownload = null
            )
            detailsLoading.value = false
        }
    }

    fun loadCategory(category: String) {
        categoryName.value = category
        viewModelScope.launch {
            categoryApps.value = play.appsInCategory(category)
        }
    }

    fun toggleWishlist(pkg: String) {
        viewModelScope.launch {
            repository.toggleWishlist(pkg)
            loadDetails(pkg)
        }
    }

    fun toggleBlacklist(pkg: String) {
        viewModelScope.launch {
            repository.toggleBlacklist(pkg)
            val blacklisted = repository.isBlacklisted(pkg)
            message.value = if (blacklisted) {
                "Added to the blacklist. It will never update."
            } else {
                "Removed from the blacklist."
            }
            loadDetails(pkg)
        }
    }

    fun setFavourite(pkg: String, favourite: Boolean) {
        viewModelScope.launch { repository.setFavourite(pkg, favourite) }
    }

    /**
     * Install flow (F02). With the seed catalog the version has no APK
     * URL, so the repository records an honest failed download and the
     * UI explains it — never a fake install. When the live Play client
     * lands, this same call starts a real download.
     */
    fun installApp(pkg: String, downloadOnly: Boolean = false) {
        viewModelScope.launch {
            val latest = play.latestVersion(pkg) ?: return@launch
            if (latest.apkUrl.isBlank()) {
                downloadBlockedMessage.value =
                    "Play isn't connected yet, so this app can't be downloaded in v1. " +
                        "The page, reviews and details are ready — downloads need the live Play connection."
                repository.enqueueDownload(pkg, latest.versionCode, downloadOnly)
                return@launch
            }
            repository.enqueueDownload(pkg, latest.versionCode, downloadOnly)
            message.value = if (downloadOnly) {
                "Download started. It will show up in Downloads."
            } else {
                "Download started. SaifStore will ask you to confirm the install."
            }
        }
    }

    fun checkUpdates() {
        viewModelScope.launch {
            checkingUpdates.value = true
            val found = repository.checkForUpdates()
            checkingUpdates.value = false
            message.value = if (found == 0) {
                "Everything is up to date."
            } else {
                "$found update${if (found == 1) "" else "s"} found."
            }
        }
    }

    fun updateAll() {
        viewModelScope.launch {
            val list = updates.value.filter { !it.heldBack }
            if (list.isEmpty()) {
                message.value = "Nothing to update right now."
                return@launch
            }
            for (update in list) {
                installApp(update.packageName)
            }
        }
    }

    fun cancelDownload(id: Long) {
        viewModelScope.launch { repository.cancelDownload(id) }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOutCurrent()
            message.value = "Signed out."
        }
    }

    fun checkSelfUpdate(currentVersion: String) {
        viewModelScope.launch {
            selfUpdateChecking.value = true
            selfUpdateState.value = repository.checkSelfUpdate(currentVersion)
            selfUpdateChecking.value = false
        }
    }

    fun setSetting(key: String, value: String) {
        viewModelScope.launch { repository.setSetting(key, value) }
    }

    fun addSpoofProfile(
        model: String,
        profileId: String,
        locale: String?,
        language: String?
    ) {
        viewModelScope.launch {
            repository.addSpoofProfile(model, profileId, locale, language)
        }
    }

    fun clearActiveSpoof() {
        viewModelScope.launch { repository.clearActiveSpoof() }
    }
}
