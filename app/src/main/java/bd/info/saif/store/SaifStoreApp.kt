package bd.info.saif.store

import android.app.Application
import bd.info.saif.store.data.SaifStoreDatabase
import bd.info.saif.store.data.SeedPlayRepository
import bd.info.saif.store.data.StoreRepository
import bd.info.saif.store.workers.createNotificationChannels
import bd.info.saif.store.workers.scheduleWorkers

/**
 * SaifStore application — wires Room, the repositories, and the
 * workers. No sync service in v1 (the catalog never syncs; a
 * Supabase mirror for wishlist/settings is a Phase 4 option only).
 */
class SaifStoreApp : Application() {

    val database: SaifStoreDatabase by lazy { SaifStoreDatabase.get(this) }

    val repository: StoreRepository by lazy {
        StoreRepository(applicationContext, database)
    }

    /** The Play catalog behind the clean interface (seed in v1). */
    val playRepository: SeedPlayRepository by lazy {
        SeedPlayRepository(database)
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels(this)
        repository.seedIfNeeded()
        scheduleWorkers(this)
    }
}
