package com.example.updates

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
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
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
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

                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                }
                try {
                    val responseCode = conn.responseCode
                    if (responseCode !in 200..299) {
                        throw IllegalStateException("HTTP $responseCode")
                    }
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: update.fileSizeBytes
                    var downloaded = 0L
                    val buf = ByteArray(16 * 1024)
                    conn.inputStream.use { input ->
                        FileOutputStream(outFile).use { output ->
                            while (true) {
                                if (cancelRequested.get()) {
                                    throw CancellationException("Download cancelled")
                                }
                                val read = input.read(buf)
                                if (read == -1) break
                                output.write(buf, 0, read)
                                downloaded += read
                                val prog = if (totalBytes > 0L) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                _state.value = UpdateDownloadState.Downloading(prog, downloaded)
                            }
                            output.flush()
                        }
                    }
                    outFile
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

        triggerInstall(apkFile.absolutePath)
    }

    fun cancelDownload() {
        cancelRequested.set(true)
        _state.value = UpdateDownloadState.Idle
    }

    suspend fun retryPendingInstall(apkPath: String) {
        triggerInstall(apkPath)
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

    private suspend fun triggerInstall(apkPath: String) {
        val file = File(apkPath)
        if (!file.exists() || file.length() <= 0L) {
            _state.value = UpdateDownloadState.Error("קובץ ההתקנה לא נמצא במכשיר.")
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
