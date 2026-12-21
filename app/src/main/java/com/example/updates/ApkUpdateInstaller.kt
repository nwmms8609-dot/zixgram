package com.example.updates

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import com.example.data.firebase.AppUpdateDoc
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progress: Float, val downloadedBytes: Long) : UpdateDownloadState
    data class NeedsInstallPermission(val apkFilePath: String) : UpdateDownloadState
    data object Installing : UpdateDownloadState
    data class Success(val message: String) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

class ApkUpdateInstaller(context: Context) {

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val state: StateFlow<UpdateDownloadState> = _state

    private val cancelRequested = AtomicBoolean(false)
    private var receiverRegistered = false

    private val installReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != ACTION_INSTALL_RESULT) return
            val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
            val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
            when (status) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_INTENT)
                    }
                    if (confirmIntent != null) {
                        confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { appContext.startActivity(confirmIntent) }
                            .onFailure {
                                _state.value = UpdateDownloadState.Error("לא ניתן לפתוח את מסך ההתקנה: ${it.message}")
                            }
                    }
                }
                PackageInstaller.STATUS_SUCCESS -> {
                    _state.value = UpdateDownloadState.Success("ההתקנה הושלמה בהצלחה!")
                }
                PackageInstaller.STATUS_FAILURE_ABORTED -> {
                    _state.value = UpdateDownloadState.Error("ההתקנה בוטלה על ידי המשתמש.")
                }
                PackageInstaller.STATUS_FAILURE_CONFLICT,
                PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                    _state.value = UpdateDownloadState.Error(
                        "חתימת הקובץ או הגרסה אינן תואמות לגרסה המותקנת ($statusMessage)."
                    )
                }
                else -> {
                    _state.value = UpdateDownloadState.Error(
                        "התקנת העדכון נכשלה (${statusMessage.ifBlank { "קוד $status" }})."
                    )
                }
            }
        }
    }

    suspend fun downloadAndInstall(update: AppUpdateDoc) {
        val urlStr = update.apkUrl.trim()
        if (urlStr.isBlank()) {
            _state.value = UpdateDownloadState.Error("קישור ההורדה של העדכון ריק.")
            return
        }
        cancelRequested.set(false)
        _state.value = UpdateDownloadState.Downloading(0f, 0L)

        val apkFile = try {
            withContext(Dispatchers.IO) {
                val updatesDir = File(appContext.cacheDir, "zix_updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { old -> old.delete() }
                val outFile = File(updatesDir, "zixgram_update_v${update.versionCode}.apk")

                // HTTPS only (every redirect hop re-checked) and a
                // hard size cap: a bad/compromised update link must
                // not feed the installer arbitrary bytes.
                val conn = ApkMetadataReader.openHttpsConnection(
                    urlStr, connectTimeoutMs = 15_000, readTimeoutMs = 30_000
                )
                try {
                    val responseCode = conn.responseCode
                    if (responseCode !in 200..299) {
                        throw IllegalStateException("HTTP $responseCode")
                    }
                    require(conn.contentLengthLong <= ApkMetadataReader.MAX_APK_BYTES) {
                        "קובץ העדכון גדול מדי"
                    }
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: update.fileSizeBytes
                    conn.inputStream.use { input ->
                        ApkMetadataReader.copyWithCap(input, outFile) { downloaded ->
                            if (cancelRequested.get()) {
                                throw CancellationException("Download cancelled")
                            }
                            val prog = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            _state.value = UpdateDownloadState.Downloading(prog, downloaded)
                        }
                    }
                    outFile
                } catch (t: Throwable) {
                    outFile.delete()
                    throw t
                } finally {
                    conn.disconnect()
                }
            }
        } catch (ce: CancellationException) {
            _state.value = UpdateDownloadState.Idle
            return
        } catch (t: Throwable) {
            _state.value = UpdateDownloadState.Error("שגיאה בהורדת העדכון: ${t.localizedMessage ?: t.message}")
            return
        }

        triggerInstall(apkFile.absolutePath, expectedVersionCode = update.versionCode)
    }

    fun cancelDownload() {
        cancelRequested.set(true)
        _state.value = UpdateDownloadState.Idle
    }

    suspend fun retryPendingInstall(apkPath: String) {
        triggerInstall(apkPath, expectedVersionCode = null)
    }

    fun openUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private suspend fun triggerInstall(apkPath: String, expectedVersionCode: Long?) {
        val file = File(apkPath)
        if (!file.exists() || file.length() <= 0L) {
            _state.value = UpdateDownloadState.Error("קובץ ההתקנה לא נמצא במכשיר.")
            return
        }
        // Verify BEFORE handing anything to the system installer:
        // the file must really be this app, newer than the installed
        // build (and exactly the published version when known), and
        // signed with the same certificate as the installed app.
        // Android would reject a mismatch anyway, but only after the
        // user went through the install prompts.
        val verifyError = withContext(Dispatchers.IO) {
            verifyApk(file, expectedVersionCode)
        }
        if (verifyError != null) {
            _state.value = UpdateDownloadState.Error(verifyError)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !appContext.packageManager.canRequestPackageInstalls()
        ) {
            _state.value = UpdateDownloadState.NeedsInstallPermission(apkPath)
            return
        }

        _state.value = UpdateDownloadState.Installing
        ensureReceiverRegistered()

        val installRes = withContext(Dispatchers.IO) {
            runCatching {
                val packageInstaller = appContext.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL
                )
                params.setAppPackageName(appContext.packageName)
                val sessionId = packageInstaller.createSession(params)
                val session = packageInstaller.openSession(sessionId)
                session.use { s ->
                    s.openWrite("zixgram_update.apk", 0, file.length()).use { out ->
                        FileInputStream(file).use { input ->
                            input.copyTo(out)
                        }
                        s.fsync(out)
                    }
                    val callbackIntent = Intent(ACTION_INSTALL_RESULT).setPackage(appContext.packageName)
                    val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                    val pendingIntent = PendingIntent.getBroadcast(appContext, sessionId, callbackIntent, flags)
                    s.commit(pendingIntent.intentSender)
                }
            }
        }
        if (installRes.isFailure) {
            _state.value = UpdateDownloadState.Error(
                "שגיאה בהפעלת ההתקנה: ${installRes.exceptionOrNull()?.localizedMessage}"
            )
        }
    }

    /** Null when [file] is a valid update for this app, else a Hebrew error. */
    private fun verifyApk(file: File, expectedVersionCode: Long?): String? {
        if (file.length() > ApkMetadataReader.MAX_APK_BYTES) {
            return "קובץ העדכון גדול מדי ולא יותקן."
        }
        val pm = appContext.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive: PackageInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.absolutePath, flags)
            }
        } catch (t: Throwable) {
            null
        } ?: return "קובץ העדכון אינו APK תקין ולא יותקן."
        if (archive.packageName != appContext.packageName) {
            return "קובץ העדכון אינו של 2ixgram ולא יותקן."
        }
        val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        val installed: PackageInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(appContext.packageName, flags)
            }
        } catch (t: Throwable) {
            return "לא ניתן לאמת את העדכון מול הגרסה המותקנת."
        }
        val installedCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            installed.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            installed.versionCode.toLong()
        }
        if (archiveCode <= installedCode) {
            return "קובץ העדכון (גרסה $archiveCode) אינו חדש מהמותקן ($installedCode) ולא יותקן."
        }
        if (expectedVersionCode != null && expectedVersionCode > 0L &&
            archiveCode != expectedVersionCode
        ) {
            return "קובץ העדכון (גרסה $archiveCode) אינו הגרסה שפורסמה ($expectedVersionCode) ולא יותקן."
        }
        val archiveCerts = signingCertHashes(archive)
        val installedCerts = signingCertHashes(installed)
        if (archiveCerts.isEmpty() || installedCerts.isEmpty() ||
            archiveCerts != installedCerts
        ) {
            return "חתימת קובץ העדכון אינה תואמת לגרסה המותקנת ולא תותקן."
        }
        return null
    }

    private fun signingCertHashes(info: PackageInfo): Set<String> {
        val certBytes: List<ByteArray> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.map { it.toByteArray() }.orEmpty()
        }
        return certBytes.map { bytes ->
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun ensureReceiverRegistered() {
        if (receiverRegistered) return
        val filter = IntentFilter(ACTION_INSTALL_RESULT)
        ContextCompat.registerReceiver(
            appContext,
            installReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    fun release() {
        cancelRequested.set(true)
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(installReceiver) }
            receiverRegistered = false
        }
    }

    companion object {
        private const val ACTION_INSTALL_RESULT = "com.example.updates.ACTION_INSTALL_RESULT"
    }
}
