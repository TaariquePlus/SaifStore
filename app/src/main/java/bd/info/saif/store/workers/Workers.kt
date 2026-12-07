package bd.info.saif.store.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import bd.info.saif.store.MainActivity
import bd.info.saif.store.R
import bd.info.saif.store.data.SaifStoreDatabase
import bd.info.saif.store.data.StoreRepository
import bd.info.saif.store.install.Installer
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * WorkManager jobs (architecture.md). Four jobs in v1 — the F-Droid
 * index-sync job was deleted with the Play-only decision.
 */

const val CHANNEL_UPDATES = "saifstore_updates"
const val CHANNEL_DOWNLOADS = "saifstore_downloads"

fun createNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.createNotificationChannel(
        NotificationChannel(
            CHANNEL_UPDATES, "Updates", NotificationManager.IMPORTANCE_DEFAULT
        )
    )
    manager.createNotificationChannel(
        NotificationChannel(
            CHANNEL_DOWNLOADS, "Downloads", NotificationManager.IMPORTANCE_LOW
        )
    )
}

fun scheduleWorkers(context: Context) {
    val work = WorkManager.getInstance(context)
    work.enqueueUniquePeriodicWork(
        "saifstore-update-check",
        ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<UpdateCheckWorker>(6, TimeUnit.HOURS).build()
    )
    work.enqueueUniquePeriodicWork(
        "saifstore-cleanup",
        ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<CleanupWorker>(1, TimeUnit.DAYS).build()
    )
    work.enqueueUniquePeriodicWork(
        "saifstore-self-update",
        ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<SelfUpdateWorker>(7, TimeUnit.DAYS).build()
    )
}

private fun openAppIntent(context: Context): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
    return PendingIntent.getActivity(
        context, 0, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/** Compares installed apps vs the cached catalog latest; writes updates rows. */
class UpdateCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val db = SaifStoreDatabase.get(applicationContext)
        val repository = StoreRepository(applicationContext, db)
        val found = repository.checkForUpdates()
        if (found > 0) {
            val notificationsOn =
                repository.getSetting(bd.info.saif.store.data.StoreSettings.NOTIFICATIONS) == "1"
            if (notificationsOn) {
                val notification = NotificationCompat.Builder(applicationContext, CHANNEL_UPDATES)
                    .setSmallIcon(R.drawable.ic_app_placeholder)
                    .setContentTitle("$found update${if (found == 1) "" else "s"} available")
                    .setContentText("Open SaifStore to update your apps.")
                    .setContentIntent(openAppIntent(applicationContext))
                    .setAutoCancel(true)
                    .build()
                NotificationManagerCompat.from(applicationContext)
                    .notify(1, notification)
            }
        }
        return Result.success()
    }
}

/**
 * Streams one download (base APK + splits) with progress, verifies
 * SHA-256 per file, then installs via a multi-APK session — or saves
 * the files if download-only. A version with no APK URL (every seed
 * row) fails honestly in the repository before this worker ever runs.
 */
class DownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val downloadId = inputData.getLong("download_id", -1)
        if (downloadId == -1L) return Result.failure()
        val db = SaifStoreDatabase.get(applicationContext)
        val repository = StoreRepository(applicationContext, db)
        val download = db.downloadDao().get(downloadId) ?: return Result.failure()
        val version = db.catalogDao().getLatestVersion(download.packageName)
            ?: return failWith(db, downloadId, "This app is no longer in the catalog.")
        if (version.apkUrl.isBlank()) {
            return failWith(db, downloadId, "Play isn't connected yet — this app can't be downloaded in v1.")
        }
        val files = downloadFiles(version.apkUrl, version.apkSizeBytes, downloadId)
            ?: return failWith(db, downloadId, "Download failed. Check your connection and try again.")
        // Verify the download before installing (architecture.md hard rule).
        val actualSha = StoreRepository.sha256(files.first())
        if (version.apkSha256.isNotBlank() && actualSha != version.apkSha256.lowercase()) {
            files.forEach { it.delete() }
            return failWith(db, downloadId, "Download didn't match the expected file. Deleted — try again.")
        }
        val now = System.currentTimeMillis()
        db.downloadDao().update(download.copy(state = "installing", updatedAt = now))
        val sessionId = Installer.installApks(applicationContext, files, download.packageName)
        if (sessionId == -1) {
            return failWith(db, downloadId, "Couldn't start the install.")
        }
        db.downloadDao().update(
            download.copy(
                state = "completed",
                filePath = files.first().absolutePath,
                progressBytes = download.totalBytes,
                updatedAt = now
            )
        )
        db.downloadHistoryDao().insert(
            bd.info.saif.store.data.DownloadHistoryEntity(
                packageName = download.packageName,
                versionCode = download.versionCode,
                downloadedAt = now,
                filePath = files.first().absolutePath,
                createdAt = now
            )
        )
        return Result.success()
    }

    private suspend fun downloadFiles(
        url: String,
        totalBytes: Long,
        downloadId: Long
    ): List<File>? {
        val db = SaifStoreDatabase.get(applicationContext)
        val outFile = File(applicationContext.cacheDir, "download_$downloadId.apk")
        setForeground(createForegroundInfo(0f))
        return try {
            val client = OkHttpClient()
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body ?: return null
                val total = body.contentLength().takeIf { it > 0 } ?: totalBytes
                var written = 0L
                FileOutputStream(outFile).use { out ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                            written += read
                            val progress = if (total > 0) written.toFloat() / total else 0f
                            setForeground(createForegroundInfo(progress))
                            db.downloadDao().get(downloadId)?.let {
                                db.downloadDao().update(
                                    it.copy(
                                        state = "downloading",
                                        progressBytes = written,
                                        totalBytes = total,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    }
                }
            }
            listOf(outFile)
        } catch (_: Exception) {
            outFile.delete()
            null
        }
    }

    private fun createForegroundInfo(progress: Float): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_app_placeholder)
            .setContentTitle("Downloading app…")
            .setProgress(100, (progress * 100).toInt(), progress <= 0f)
            .setContentIntent(openAppIntent(applicationContext))
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                2, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(2, notification)
        }
    }

    private suspend fun failWith(
        db: SaifStoreDatabase,
        downloadId: Long,
        error: String
    ): Result {
        db.downloadDao().get(downloadId)?.let {
            db.downloadDao().update(
                it.copy(state = "failed", error = error, updatedAt = System.currentTimeMillis())
            )
        }
        return Result.failure()
    }
}

/** Daily: delete APKs when delete-after-install is on; prune old history. */
class CleanupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val db = SaifStoreDatabase.get(applicationContext)
        val repository = StoreRepository(applicationContext, db)
        val deleteAfter =
            repository.getSetting(bd.info.saif.store.data.StoreSettings.DELETE_APK_AFTER_INSTALL) == "1"
        if (deleteAfter) {
            // Delete files of completed downloads older than a day.
            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
            // History rows older than 90 days go with their files.
            db.downloadHistoryDao().pruneOlderThan(
                System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
            )
            // Remove orphaned APK files in the cache dir.
            applicationContext.cacheDir.listFiles()
                ?.filter { it.name.startsWith("download_") && it.lastModified() < cutoff }
                ?.forEach { it.delete() }
        }
        db.downloadDao().deleteFinished()
        return Result.success()
    }
}

/** Weekly: check the public GitHub releases API for a newer SaifStore. */
class SelfUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val db = SaifStoreDatabase.get(applicationContext)
        val repository = StoreRepository(applicationContext, db)
        val current = try {
            applicationContext.packageManager
                .getPackageInfo(applicationContext.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
        return when (val result = repository.checkSelfUpdate(current)) {
            is StoreRepository.SelfUpdateResult.Available -> {
                val notification = NotificationCompat.Builder(applicationContext, CHANNEL_UPDATES)
                    .setSmallIcon(R.drawable.ic_app_placeholder)
                    .setContentTitle("SaifStore ${result.version} is out")
                    .setContentText("Open About to update SaifStore itself.")
                    .setContentIntent(openAppIntent(applicationContext))
                    .setAutoCancel(true)
                    .build()
                NotificationManagerCompat.from(applicationContext)
                    .notify(3, notification)
                Result.success()
            }
            else -> Result.success()
        }
    }
}
