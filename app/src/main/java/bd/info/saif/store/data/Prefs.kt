package bd.info.saif.store.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * SaifPrefs — the app's small flags + token storage.
 *
 * The 12 user settings live in Room (settings table, observed as Flow —
 * see Data.kt / StoreSettings). This file holds only two things:
 *  - Google/anonymous account tokens, in EncryptedSharedPreferences.
 *    Tokens NEVER touch Room, never touch logs.
 *  - Tiny first-run flags in plain SharedPreferences.
 */
object SaifPrefs {
    private const val PLAIN_NAME = "saifstore_flags"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"
    private const val KEY_NOTIFICATION_ASKED = "notification_asked"
    private const val KEY_CATALOG_SEEDED = "catalog_seeded"

    private fun plain(context: Context) =
        context.getSharedPreferences(PLAIN_NAME, Context.MODE_PRIVATE)

    fun isOnboardingDone(context: Context): Boolean =
        plain(context).getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone(context: Context) {
        plain(context).edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
    }

    fun isNotificationPermissionAsked(context: Context): Boolean =
        plain(context).getBoolean(KEY_NOTIFICATION_ASKED, false)

    fun setNotificationPermissionAsked(context: Context) {
        plain(context).edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply()
    }

    fun isCatalogSeeded(context: Context): Boolean =
        plain(context).getBoolean(KEY_CATALOG_SEEDED, false)

    fun setCatalogSeeded(context: Context) {
        plain(context).edit().putBoolean(KEY_CATALOG_SEEDED, true).apply()
    }

    /** Encrypted token store (MasterKey AES256-GCM). */
    private fun tokens(context: Context) = EncryptedSharedPreferences.create(
        context,
        "saifstore_tokens",
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveAccountToken(context: Context, accountId: Long, token: String) {
        tokens(context).edit().putString("account_token_$accountId", token).apply()
    }

    fun getAccountToken(context: Context, accountId: Long): String? =
        tokens(context).getString("account_token_$accountId", null)

    fun clearAccountToken(context: Context, accountId: Long) {
        tokens(context).edit().remove("account_token_$accountId").apply()
    }
}
