# SaifStore

Play apps, without the Play Store app.

A clean-room rebuild of an alternative Play Store client's core
features: browse and search the Play catalog, install and update free
apps with one tap, wishlist, blacklist, downloads, spoofing.

- Native Android: Kotlin + Jetpack Compose (Material 3), Room
  local-first, WorkManager, PackageInstaller sessions.
- Play-only. No F-Droid, no ads, no payments, no account needed
  beyond your own Google account for Play access in v1.
- Developer: saif.info.bd — Saif Al-Islam, Bangladesh.

> Honest note: v1 ships with a seed catalog and the Play data layer
> behind a clean interface. The live Play connection (sign-in, live
> search, APK downloads) is the remaining hard part and is NOT faked.
> See `replica/build-log.md` for what is done, partial, or still open.

## Build

Local Gradle does not work on the author's low-RAM machine; all builds
go through GitHub Actions (`.github/workflows/android.yml`), which
builds both `assembleDebug` and `assembleRelease` (unsigned). The
release APK is signed locally afterwards with the developer's keystore
— no signing config lives in this repo.

## Project

- Planning: `replica/` (recon, architecture, schema, design, brand)
- App source: `app/`
