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

    /**
     * Hard cap for a downloaded update APK (the real one is ~32MB).
     * Anything bigger is not our update — stop instead of filling
     * the cache with whatever a bad link points at.
     */
    const val MAX_APK_BYTES: Long = 250L * 1024 * 1024

    /**
     * Opens [url] over HTTPS only, following redirects manually so
     * every hop is re-checked: a plain-http link, or an https link
     * that redirects down to http, is refused. Returns the final
     * connection (response code not yet checked by the caller).
     * Blocking I/O — call from Dispatchers.IO.
     */
    internal fun openHttpsConnection(
        url: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpURLConnection {
        var current = URL(url.trim())
        repeat(6) {
            require(current.protocol.equals("https", ignoreCase = true)) {
                "קישור העדכון חייב להיות HTTPS"
            }
            val conn = (current.openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
            }
            val code = conn.responseCode
            if (code in intArrayOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                require(!location.isNullOrBlank()) { "השרת החזיר הפניה בלי יעד" }
                current = URL(current, location)
            } else {
                return conn
            }
        }
        throw IllegalStateException("יותר מדי הפניות בקישור העדכון")
    }

    /** Copies [input] to [outFile], refusing anything over the cap. */
    internal fun copyWithCap(
        input: java.io.InputStream,
        outFile: File,
        onProgress: (Long) -> Unit = {}
    ): Long {
        var total = 0L
        val buf = ByteArray(16 * 1024)
        FileOutputStream(outFile).use { output ->
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                require(total <= MAX_APK_BYTES) {
                    "קובץ העדכון גדול מדי (מעל ${MAX_APK_BYTES / (1024 * 1024)}MB)"
                }
                output.write(buf, 0, read)
                onProgress(total)
            }
            output.flush()
        }
        return total
    }

    suspend fun readFromUri(context: Context, uri: Uri): ApkMetadata =
        withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "zix_update_probe.apk")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    copyWithCap(input, tmp)
                } ?: throw IllegalStateException("לא ניתן לקרוא את הקובץ שנבחר")
            } catch (t: Throwable) {
                tmp.delete()
                throw t
            }
            try {
                readFromFile(context, tmp)
            } finally {
                tmp.delete()
            }
        }

    suspend fun readFromUrl(context: Context, url: String): ApkMetadata =
        withContext(Dispatchers.IO) {
            val tmp = File(context.cacheDir, "zix_update_probe.apk")
            val conn = openHttpsConnection(url, connectTimeoutMs = 15_000, readTimeoutMs = 60_000)
            try {
                val code = conn.responseCode
                if (code !in 200..299) throw IllegalStateException("HTTP $code")
                require(conn.contentLengthLong <= MAX_APK_BYTES) {
                    "קובץ העדכון גדול מדי (מעל ${MAX_APK_BYTES / (1024 * 1024)}MB)"
                }
                conn.inputStream.use { input -> copyWithCap(input, tmp) }
            } catch (t: Throwable) {
                tmp.delete()
                throw t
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
