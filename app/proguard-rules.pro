# SaifStore release ProGuard/R8 rules (2026-12-08).
# Targeted keeps only — no blanket "-keep class **" anywhere, so R8 can
# still strip the unused code. The libraries' own consumer rules
# (Room, Compose, coroutines, WorkManager) already cover most of what
# they need; the rules below are the app-specific additions.
# No reflection or dynamic resource loading exists in the app
# (no getIdentifier / Class.forName), so resource shrinking is safe.

# --- Room ---------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class * {
    @androidx.room.PrimaryKey <fields>;
    @androidx.room.ColumnInfo <fields>;
    @androidx.room.Embedded <fields>;
    @androidx.room.Relation <fields>;
}
# Belt-and-braces for our data layer: entities, DAO, repositories, prefs.
-keep class bd.info.saif.store.data.** { *; }

# --- WorkManager (workers are instantiated by the framework) ------------
-keep class bd.info.saif.store.workers.** { *; }

# --- Manifest components (AGP keeps these automatically; explicit here) --
-keep public class bd.info.saif.store.SaifStoreApp
-keep public class bd.info.saif.store.MainActivity
-keep public class bd.info.saif.store.install.InstallStatusReceiver

# --- Coil ----------------------------------------------------------------
# Coil's own consumer rules cover it; nothing app-specific to keep.

# --- Tink (via androidx.security:security-crypto) -----------------------
# R8 fails on the missing errorprone annotations Tink references
# (com.google.errorprone.annotations.CanIgnoreReturnValue and friends).
# They are compile-time annotations only — never needed at runtime.
-dontwarn com.google.errorprone.annotations.**
