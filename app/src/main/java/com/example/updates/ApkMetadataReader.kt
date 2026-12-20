package com.example.updates

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** Version facts read from an APK file itself (its manifest). */
data class ApkMetadata(
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val fileSizeBytes: Long
)

/**
 * Reads versionName/versionCode from an APK — either a picked local
 * file or a direct download link — so the admin panel publishes the
 * update with the APK's real version instead of hand-typed numbers.
 * A hand-typed versionCode that does not match the APK is what made
 * the mandatory-update prompt come back after installing: the doc
 * claimed a higher code than the installed build actually had.
 */
object ApkMetadataReader {

    suspend fun readFromUri(context: Context, uri: Uri): ApkMetadata =
        withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "zix_update_probe.apk")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("לא ניתן לקרוא את הקובץ שנבחר")
            try {
                readFromFile(context, tmp)
            } finally {
                tmp.delete()
            }
        }

    suspend fun readFromUrl(context: Context, url: String): ApkMetadata =
        withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "zix_update_probe.apk")
            val conn = (URL(url.trim()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) throw IllegalStateException("HTTP $code")
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                }
            } finally {
                conn.disconnect()
            }
            try {
                readFromFile(context, tmp)
            } finally {
                tmp.delete()
            }
        }

    private fun readFromFile(context: Context, file: File): ApkMetadata {
        if (!file.exists() || file.length() <= 0L) {
            throw IllegalStateException("הקובץ שהורד ריק")
        }
        val pm = context.packageManager
        val info: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(file.absolutePath, 0)
        } ?: throw IllegalStateException("הקובץ אינו APK תקין")
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        return ApkMetadata(
            packageName = info.packageName.orEmpty(),
            versionName = info.versionName.orEmpty(),
            versionCode = code,
            fileSizeBytes = file.length()
        )
    }
}
