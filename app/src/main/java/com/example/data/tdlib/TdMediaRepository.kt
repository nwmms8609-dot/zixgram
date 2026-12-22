package com.example.data.tdlib

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class TdMediaRepository(private val tdRepo: TdLibRepository) {

    private fun buildReplyAndOptions(
        replyToMessageId: Long?,
        disableNotification: Boolean,
        scheduleEpochSec: Int
    ): Pair<TdApi.InputMessageReplyToMessage?, TdApi.MessageSendOptions?> {
        val replyTo = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, "") }
        val scheduling = if (scheduleEpochSec > 0) TdApi.MessageSchedulingStateSendAtDate(scheduleEpochSec, 0) else null
        val options = if (disableNotification || scheduling != null) {
            TdApi.MessageSendOptions(null, disableNotification, false, false, false, 0L, false, scheduling, 0L, 0, false)
        } else null
        return replyTo to options
    }

    private fun sendContent(
        chatId: Long,
        content: TdApi.InputMessageContent,
        replyToMessageId: Long?,
        disableNotification: Boolean,
        scheduleEpochSec: Int,
        onDone: (String?) -> Unit
    ) {
        val (replyTo, options) = buildReplyAndOptions(replyToMessageId, disableNotification, scheduleEpochSec)
        val topic = tdRepo.activeSendTopic(chatId)
        tdRepo.sendTd(TdApi.SendMessage(chatId, topic, replyTo, options, null, content)) { res ->
            if (res is TdApi.Message) {
                tdRepo.onLocalMessageQueued(res)
                tdRepo.noteMessageSentForSlowMode(chatId)
            }
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun sendPhoto(
        chatId: Long,
        localPath: String,
        caption: String,
        width: Int,
        height: Int,
        replyToMessageId: Long?,
        silent: Boolean,
        scheduleEpochSec: Int,
        selfDestructType: TdApi.MessageSelfDestructType? = null,
        onDone: (String?) -> Unit
    ) {
        tdRepo.registerTempUploadPath(localPath)
        tdRepo.preliminaryUpload(localPath, PendingAttachmentKind.PHOTO)
        val formatted = if (caption.isNotBlank()) TdApi.FormattedText(caption.trim(), null) else null
        val photo = TdApi.InputPhoto(TdApi.InputFileLocal(localPath), null, null, intArrayOf(), width, height)
        val content = TdApi.InputMessagePhoto(photo, formatted, false, selfDestructType, false)
        sendContent(chatId, content, replyToMessageId, silent, scheduleEpochSec, onDone)
    }

    fun sendVideo(
        chatId: Long,
        localPath: String,
        caption: String,
        durationSec: Int,
        width: Int,
        height: Int,
        replyToMessageId: Long?,
        silent: Boolean,
        scheduleEpochSec: Int,
        selfDestructType: TdApi.MessageSelfDestructType? = null,
        onDone: (String?) -> Unit
    ) {
        tdRepo.registerTempUploadPath(localPath)
        tdRepo.preliminaryUpload(localPath, PendingAttachmentKind.VIDEO)
        val formatted = if (caption.isNotBlank()) TdApi.FormattedText(caption.trim(), null) else null
        val video = TdApi.InputVideo(TdApi.InputFileLocal(localPath), null, null, 0, intArrayOf(), durationSec, width, height, true)
        val content = TdApi.InputMessageVideo(video, formatted, false, selfDestructType, false)
        sendContent(chatId, content, replyToMessageId, silent, scheduleEpochSec, onDone)
    }

    fun sendAudio(
        chatId: Long,
        localPath: String,
        caption: String,
        title: String,
        durationSec: Int,
        replyToMessageId: Long?,
        silent: Boolean,
        scheduleEpochSec: Int,
        onDone: (String?) -> Unit
    ) {
        tdRepo.registerTempUploadPath(localPath)
        tdRepo.preliminaryUpload(localPath, PendingAttachmentKind.AUDIO)
        val formatted = if (caption.isNotBlank()) TdApi.FormattedText(caption.trim(), null) else null
        val cleanTitle = title.substringBeforeLast('.').ifBlank { title }
        val audio = TdApi.InputAudio(TdApi.InputFileLocal(localPath), null, durationSec, cleanTitle, "")
        val content = TdApi.InputMessageAudio(audio, formatted)
        sendContent(chatId, content, replyToMessageId, silent, scheduleEpochSec, onDone)
    }

    fun sendDocument(
        chatId: Long,
        localPath: String,
        caption: String,
        replyToMessageId: Long?,
        silent: Boolean,
        scheduleEpochSec: Int,
        onDone: (String?) -> Unit
    ) {
        tdRepo.registerTempUploadPath(localPath)
        // Documents go up uncompressed at max priority, with no app-side
        // size limit (Telegram allows 2GB, 4GB with Premium).
        tdRepo.preliminaryUpload(localPath, PendingAttachmentKind.DOCUMENT)
        val formatted = if (caption.isNotBlank()) TdApi.FormattedText(caption.trim(), null) else null
        val doc = TdApi.InputDocument(TdApi.InputFileLocal(localPath), null, false)
        val content = TdApi.InputMessageDocument(doc, formatted)
        sendContent(chatId, content, replyToMessageId, silent, scheduleEpochSec, onDone)
    }

    fun sendVoiceNote(
        chatId: Long,
        localPath: String,
        durationSec: Int,
        waveform: ByteArray,
        replyToMessageId: Long?,
        silent: Boolean = false,
        scheduleEpochSec: Int = 0,
        selfDestructType: TdApi.MessageSelfDestructType? = null,
        onDone: (String?) -> Unit
    ) {
        tdRepo.registerTempUploadPath(localPath)
        val voice = TdApi.InputVoiceNote(TdApi.InputFileLocal(localPath), durationSec, waveform)
        val content = TdApi.InputMessageVoiceNote(voice, null, selfDestructType)
        sendContent(chatId, content, replyToMessageId, silent, scheduleEpochSec, onDone)
    }

    fun sendVideoNote(
        chatId: Long,
        localPath: String,
        durationSec: Int,
        lengthPx: Int,
        replyToMessageId: Long?,
        silent: Boolean = false,
        scheduleEpochSec: Int = 0,
        selfDestructType: TdApi.MessageSelfDestructType? = null,
        onDone: (String?) -> Unit
    ) {
        tdRepo.registerTempUploadPath(localPath)
        val side = lengthPx.coerceIn(240, 640)
        val note = TdApi.InputVideoNote(TdApi.InputFileLocal(localPath), null, durationSec, side)
        val content = TdApi.InputMessageVideoNote(note, selfDestructType)
        sendContent(chatId, content, replyToMessageId, silent, scheduleEpochSec, onDone)
    }

    fun sendLocation(
        chatId: Long,
        latitude: Double,
        longitude: Double,
        replyToMessageId: Long?,
        onDone: (String?) -> Unit
    ) {
        val content = TdApi.InputMessageLocation(TdApi.Location(latitude, longitude, 0.0))
        sendContent(chatId, content, replyToMessageId, disableNotification = false, scheduleEpochSec = 0, onDone = onDone)
    }

    fun sendContact(
        chatId: Long,
        contact: ContactUi,
        replyToMessageId: Long?,
        onDone: (String?) -> Unit
    ) {
        val parts = contact.fullName.trim().split(" ", limit = 2)
        val first = parts.firstOrNull().orEmpty().ifBlank { contact.fullName }
        val last = parts.getOrNull(1).orEmpty()
        val tdContact = TdApi.Contact(contact.phone, first, last, "", contact.userId)
        val content = TdApi.InputMessageContact(tdContact)
        sendContent(chatId, content, replyToMessageId, disableNotification = false, scheduleEpochSec = 0, onDone = onDone)
    }

    fun sendSticker(
        chatId: Long,
        fileId: Int,
        emoji: String,
        replyToMessageId: Long?,
        onDone: (String?) -> Unit
    ) {
        val sticker = TdApi.InputSticker(TdApi.InputFileId(fileId), null, 512, 512)
        val content = TdApi.InputMessageSticker(sticker, emoji)
        sendContent(chatId, content, replyToMessageId, disableNotification = false, scheduleEpochSec = 0, onDone = onDone)
    }

    /** 6.3: send a locally-made sticker file (webp) as a real sticker. */
    fun sendStickerFile(
        chatId: Long,
        localPath: String,
        emoji: String = "⭐",
        onDone: (String?) -> Unit
    ) {
        val sticker = TdApi.InputSticker(TdApi.InputFileLocal(localPath), null, 512, 512)
        val content = TdApi.InputMessageSticker(sticker, emoji)
        sendContent(chatId, content, null, disableNotification = false, scheduleEpochSec = 0, onDone = onDone)
    }

    fun sendSavedAnimation(
        chatId: Long,
        gif: SavedGifUi,
        replyToMessageId: Long?,
        onDone: (String?) -> Unit
    ) {
        val anim = TdApi.InputAnimation(
            TdApi.InputFileId(gif.fileId),
            null,
            intArrayOf(),
            gif.durationSec,
            gif.width,
            gif.height
        )
        val content = TdApi.InputMessageAnimation(anim, null, false, false)
        sendContent(chatId, content, replyToMessageId, disableNotification = false, scheduleEpochSec = 0, onDone = onDone)
    }

    fun loadInstalledStickerSets(onLoaded: (List<StickerSetUi>) -> Unit) {
        tdRepo.sendTd(TdApi.GetInstalledStickerSets(TdApi.StickerTypeRegular())) { res ->
            if (res !is TdApi.StickerSets) {
                tdRepo.scope.launch(Dispatchers.Main) { onLoaded(emptyList()) }
                return@sendTd
            }
            val infos = res.sets?.take(8).orEmpty()
            if (infos.isEmpty()) {
                tdRepo.scope.launch(Dispatchers.Main) { onLoaded(emptyList()) }
                return@sendTd
            }
            val map = ConcurrentHashMap<Long, StickerSetUi>()
            var remaining = infos.size
            infos.forEach { info ->
                tdRepo.sendTd(TdApi.GetStickerSet(info.id)) { setObj ->
                    if (setObj is TdApi.StickerSet) {
                        val stickers = setObj.stickers?.take(36)?.map { st ->
                            val stFile = st.sticker
                            val thFile = st.thumbnail?.file
                            thFile?.id?.let { tdRepo.registerStickerOrGifFileId(it) }
                            stFile?.id?.let { tdRepo.registerStickerOrGifFileId(it) }
                            tdRepo.requestFileDownloadIfSmall(thFile)
                            if (st.format is TdApi.StickerFormatWebp) {
                                tdRepo.requestFileDownloadIfSmall(stFile)
                            }
                            StickerUi(
                                id = st.id,
                                setId = st.setId,
                                emoji = st.emoji.orEmpty(),
                                fileId = stFile?.id ?: 0,
                                thumbFileId = thFile?.id ?: 0,
                                localPath = tdRepo.resolveFilePath(stFile),
                                thumbPath = tdRepo.resolveFilePath(thFile)
                            )
                        }.orEmpty()
                        map[info.id] = StickerSetUi(
                            id = setObj.id,
                            title = setObj.title.orEmpty().ifBlank { info.title.orEmpty() },
                            stickers = stickers
                        )
                    }
                    synchronized(map) {
                        remaining--
                        if (remaining <= 0) {
                            val ordered = infos.mapNotNull { map[it.id] }
                            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(ordered) }
                        }
                    }
                }
            }
        }
    }

    fun loadSavedAnimations(onLoaded: (List<SavedGifUi>) -> Unit) {
        tdRepo.sendTd(TdApi.GetSavedAnimations()) { res ->
            if (res !is TdApi.Animations) {
                tdRepo.scope.launch(Dispatchers.Main) { onLoaded(emptyList()) }
                return@sendTd
            }
            val list = res.animations?.take(40)?.map { anim ->
                val thFile = anim.thumbnail?.file
                val mainFile = anim.animation
                thFile?.id?.let { tdRepo.registerStickerOrGifFileId(it) }
                tdRepo.requestFileDownloadIfSmall(thFile)
                SavedGifUi(
                    fileId = mainFile?.id ?: 0,
                    thumbFileId = thFile?.id ?: 0,
                    localPath = tdRepo.resolveFilePath(mainFile),
                    thumbPath = tdRepo.resolveFilePath(thFile),
                    mimeType = anim.mimeType.orEmpty(),
                    width = anim.width,
                    height = anim.height,
                    durationSec = anim.duration
                )
            }.orEmpty()
            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(list) }
        }
    }

    companion object {
        fun prepareQueuedAttachment(
            context: Context,
            uri: Uri,
            forcedKind: PendingAttachmentKind? = null
        ): QueuedAttachment? {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri).orEmpty()
            var rawDisplayName = ""
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        rawDisplayName = cursor.getString(idx).orEmpty()
                    }
                }
            }
            if (rawDisplayName.isBlank()) {
                rawDisplayName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':').orEmpty()
            }
            val safeBaseName = rawDisplayName
                .replace(Regex("[\\\\/:*?\"<>|\\u0000]"), "_")
                .trim()
                .ifBlank { "file_${System.currentTimeMillis()}" }

            val kind = forcedKind ?: when {
                mime.startsWith("image/") -> PendingAttachmentKind.PHOTO
                mime.startsWith("video/") -> PendingAttachmentKind.VIDEO
                mime.startsWith("audio/") -> PendingAttachmentKind.AUDIO
                else -> PendingAttachmentKind.DOCUMENT
            }
            val ext = when {
                safeBaseName.contains('.') -> ""
                kind == PendingAttachmentKind.PHOTO -> ".jpg"
                kind == PendingAttachmentKind.VIDEO || kind == PendingAttachmentKind.VIDEO_NOTE -> ".mp4"
                kind == PendingAttachmentKind.AUDIO -> ".mp3"
                else -> ""
            }
            val finalName = "$safeBaseName$ext"
            val uploadSubDir = File(context.cacheDir, "uploads/${System.currentTimeMillis()}").apply { mkdirs() }
            val outFile = File(uploadSubDir, finalName)
            val copied = runCatching {
                resolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output, bufferSize = 256 * 1024) }
                }
                outFile.exists() && outFile.length() > 0L
            }.getOrDefault(false)
            if (!copied) {
                runCatching { outFile.delete(); uploadSubDir.delete() }
                return null
            }

            var width = 0
            var height = 0
            var durationSec = 0
            if (kind == PendingAttachmentKind.PHOTO) {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(outFile.absolutePath, opts)
                width = opts.outWidth.coerceAtLeast(0)
                height = opts.outHeight.coerceAtLeast(0)
            } else if (
                kind == PendingAttachmentKind.VIDEO ||
                kind == PendingAttachmentKind.VIDEO_NOTE ||
                kind == PendingAttachmentKind.AUDIO
            ) {
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(outFile.absolutePath)
                    durationSec = ((mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000L).toInt().coerceAtLeast(1)
                    width = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    height = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                } catch (_: Throwable) {
                } finally {
                    runCatching { mmr.release() }
                }
            }

            return QueuedAttachment(
                kind = kind,
                localPath = outFile.absolutePath,
                displayName = finalName,
                mimeType = mime,
                fileSize = outFile.length(),
                width = width,
                height = height,
                durationSec = durationSec
            )
        }
    }
}
