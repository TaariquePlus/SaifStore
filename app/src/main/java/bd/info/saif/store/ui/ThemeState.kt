package bd.info.saif.store.ui

import android.content.Context
import bd.info.saif.store.data.SaifStoreDatabase
import bd.info.saif.store.data.StoreSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ThemeState — the ONE shared theme setting (SaifNote convention).
 * Values: "dark" (DEFAULT) / "light" / "system" (Device-follow).
 * Stored in the Room settings table; MainActivity collects [theme]
 * and re-applies StoreTokens whenever it changes. Settings →
 * Appearance writes through [set] (its System option IS
 * Device-follow). Device-follow resolves live from the system theme
 * at composition time.
 */
object ThemeState {
    private val _theme = MutableStateFlow("dark")
    val theme: StateFlow<String> = _theme.asStateFlow()

    suspend fun init(context: Context) {
        val db = SaifStoreDatabase.get(context)
        _theme.value = db.settingsDao().get(StoreSettings.THEME)
            ?: StoreSettings.DEFAULTS[StoreSettings.THEME].orEmpty()
    }

    suspend fun set(context: Context, value: String) {
        val v = when (value) {
            "light" -> "light"
            "system" -> "system"
            else -> "dark"
        }
        val db = SaifStoreDatabase.get(context)
        db.settingsDao().set(
            bd.info.saif.store.data.SettingEntity(
                StoreSettings.THEME, v, System.currentTimeMillis()
            )
        )
        _theme.value = v
    }

    /** Cycle Dark → Light → Device-follow → Dark… Returns the new value. */
    suspend fun next(context: Context): String {
        val n = when (_theme.value) {
            "dark" -> "light"
            "light" -> "system"
            else -> "dark"
        }
        set(context, n)
        return n
    }
}
