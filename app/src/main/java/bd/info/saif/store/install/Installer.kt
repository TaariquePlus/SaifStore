package bd.info.saif.store.install

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import java.io.File
import java.io.FileInputStream

/**
 * Installer — the official install path (architecture.md): multi-APK
 * PackageInstaller sessions (base + splits in one session), because
 * Play serves split bundles. A download that loses any split fails
 * the whole session — callers verify SHA-256 per file first (see
 * DownloadWorker), this class only installs what it is given.
 *
 * The session installer needs the user to confirm each install
 * (except the Android 17+ silent path, which is unverified — do not
 * promise it). "Update all" therefore means one system confirm per
 * app; the UI says so instead of promising one tap.
 */
object Installer {
    const val ACTION_STATUS = "bd.info.saif.store.INSTALL_STATUS"

    /**
     * Install [files] (base APK first, then splits) for [packageName].
     * Returns the session id, or -1 on failure. The result arrives
     * asynchronously in [InstallStatusReceiver].
     */
    fun installApks(context: Context, files: List<File>, packageName: String): Int {
        if (files.isEmpty()) return -1
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        )
        params.setAppPackageName(packageName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14 update ownership: an app installed by another
            // installer may refuse updates from SaifStore otherwise.
            params.setRequestUpdateOwnership(true)
        }
        return try {
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            try {
                files.forEachIndexed { index, file ->
                    val name = if (index == 0) "base.apk" else "split_${index}.apk"
                    session.openWrite(name, 0, file.length()).use { out ->
                        FileInputStream(file).use { input -> input.copyTo(out) }
                        session.fsync(out)
                    }
                }
                val intent = Intent(ACTION_STATUS).apply {
                    setPackage(context.packageName)
                    putExtra("package_name", packageName)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                session.commit(pending.intentSender)
                sessionId
            } finally {
                session.close()
            }
        } catch (_: Exception) {
            -1
        }
    }
}

/** Receives PackageInstaller session results and tells the user. */
class InstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        val pkg = intent.getStringExtra("package_name") ?: "this app"
        val message = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // The system shows the confirm dialog itself; nothing to do.
                return
            }
            PackageInstaller.STATUS_SUCCESS -> "$pkg installed."
            PackageInstaller.STATUS_FAILURE,
            PackageInstaller.STATUS_FAILURE_ABORTED,
            PackageInstaller.STATUS_FAILURE_BLOCKED,
            PackageInstaller.STATUS_FAILURE_CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
            PackageInstaller.STATUS_FAILURE_INVALID,
            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                "Couldn't install $pkg. ${detail ?: "Try again."}"
            }
            else -> "Install finished with an unknown result."
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}
