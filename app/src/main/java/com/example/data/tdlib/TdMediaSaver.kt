package com.example.data.tdlib

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

object TdMediaSaver {

    fun uriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Camera / video-note capture target. Lives in cache/zix_camera,
     * the only cache directory exposed through the FileProvider
     * (res/xml/file_paths.xml is deliberately narrow).
     */
    fun cameraCaptureFile(context: Context, prefix: String, extension: String): File {
        val dir = File(context.cacheDir, "zix_camera").apply { mkdirs() }
        return File(dir, "${prefix}_${System.currentTimeMillis()}.$extension")
    }

    /** Null instead of crashing when a file is outside the provider scope. */
    private fun uriForFileOrNull(context: Context, file: File): Uri? =
        runCatching { uriForFile(context, file) }.getOrNull()

    fun shareTextOrMedia(
        context: Context,
        text: String,
        localFilePath: String?,
        mimeType: String?
    ) {
        val file = localFilePath?.let { File(it) }?.takeIf { it.exists() }
        val fileUri = file?.let { uriForFileOrNull(context, it) }
        val intent = if (file != null && fileUri != null) {
            val uri = fileUri
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType?.takeIf { it.isNotBlank() } ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (text.isNotBlank()) putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
        }
        val chooser = Intent.createChooser(intent, "שיתוף הודעה").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openFileExternally(context: Context, localFilePath: String, mimeType: String?) {
        val file = File(localFilePath)
        if (!file.exists()) return
        val uri = uriForFileOrNull(context, file) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType?.takeIf { it.isNotBlank() } ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun saveToGalleryOrDownloads(
        context: Context,
        sourcePath: String,
        preferredName: String,
        mimeType: String
    ): Result<String> {
        return runCatching {
            val source = File(sourcePath)
            require(source.exists()) { "הקובץ טרם ירד למכשיר" }

            val cleanName = preferredName.ifBlank { source.name.ifBlank { "zix_${System.currentTimeMillis()}" } }
            val resolvedMime = mimeType.ifBlank {
                when {
                    cleanName.endsWith(".jpg", true) || cleanName.endsWith(".jpeg", true) -> "image/jpeg"
                    cleanName.endsWith(".png", true) -> "image/png"
                    cleanName.endsWith(".webp", true) -> "image/webp"
                    cleanName.endsWith(".mp4", true) -> "video/mp4"
                    cleanName.endsWith(".ogg", true) || cleanName.endsWith(".oga", true) -> "audio/ogg"
                    cleanName.endsWith(".mp3", true) -> "audio/mpeg"
                    else -> "application/octet-stream"
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val (collection, relPath) = when {
                    resolvedMime.startsWith("image/") ->
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_PICTURES}/Zix"
                    resolvedMime.startsWith("video/") ->
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MOVIES}/Zix"
                    resolvedMime.startsWith("audio/") ->
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MUSIC}/Zix"
                    else ->
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/Zix"
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                    put(MediaStore.MediaColumns.MIME_TYPE, resolvedMime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(collection, values)
                    ?: error("שמירת המדיה נכשלה")
                resolver.openOutputStream(itemUri)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out, bufferSize = 256 * 1024) }
                } ?: error("לא ניתן לפתוח קובץ יעד")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                "נשמר בהצלחה ($relPath/$cleanName)"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Zix").apply {
                    mkdirs()
                }
                val dest = File(dir, cleanName)
                source.copyTo(dest, overwrite = true)
                "נשמר ב-${dest.name}"
            }
        }
    }
}
