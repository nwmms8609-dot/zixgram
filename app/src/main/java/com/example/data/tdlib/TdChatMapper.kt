package com.example.data.tdlib

import com.example.ui.theme.ZixAvatarPalette
import org.drinkless.tdlib.TdApi

internal object TdChatMapper {

    fun toChatSummary(
        chat: TdApi.Chat,
        resolveFilePath: (TdApi.File?) -> String?,
        isForumChat: Boolean = false
    ): ChatSummary? {
        val mainPos = chat.positions?.firstOrNull { it.list is TdApi.ChatListMain }
        val archivePos = chat.positions?.firstOrNull { it.list is TdApi.ChatListArchive }
        val isArchived = archivePos != null && archivePos.order > 0L
        val folderIds = chat.positions
            ?.mapNotNull { pos ->
                val list = pos.list
                if (list is TdApi.ChatListFolder && pos.order > 0L) list.chatFolderId else null
            }
            .orEmpty()

        val effectiveOrder = mainPos?.order?.takeIf { it > 0L }
            ?: archivePos?.order?.takeIf { it > 0L }
            ?: chat.positions?.maxOfOrNull { it.order }
            ?: 0L
        if (effectiveOrder <= 0L) return null

        val lastMsg = chat.lastMessage
        val preview = if (lastMsg != null) {
            TdMessageFormatter.formatMessagePreview(lastMsg.content, lastMsg.isOutgoing)
        } else {
            ""
        }
        val dateSec = lastMsg?.date ?: 0
        val title = chat.title?.ifBlank { "צ’אט" } ?: "צ’אט"
        val isMuted = (chat.notificationSettings?.muteFor ?: 0) > 0

        val chatTypeLabel = when (val t = chat.type) {
            is TdApi.ChatTypePrivate -> "צ’אט פרטי"
            is TdApi.ChatTypeBasicGroup -> "קבוצה"
            is TdApi.ChatTypeSupergroup -> if (t.isChannel) "ערוץ" else "קבוצה"
            is TdApi.ChatTypeSecret -> "צ’אט סודי"
            else -> ""
        }

        return ChatSummary(
            id = chat.id,
            title = title,
            lastMessagePreview = preview,
            lastMessageDateSec = dateSec,
            formattedTime = TdMessageFormatter.formatChatTime(dateSec),
            unreadCount = chat.unreadCount,
            isMarkedAsUnread = chat.isMarkedAsUnread,
            isMuted = isMuted,
            isArchived = isArchived,
            canDeleteForAll = chat.canBeDeletedForAllUsers,
            lastReadOutboxMessageId = chat.lastReadOutboxMessageId,
            avatarPath = resolveFilePath(chat.photo?.small),
            initials = TdMessageFormatter.initialsOf(title),
            avatarColorIndex = TdMessageFormatter.colorIndexFor(chat.id, ZixAvatarPalette.size),
            order = effectiveOrder,
            isPinned = mainPos?.isPinned == true,
            folderIds = folderIds,
            isBotOrChannelOrGroup = chatTypeLabel,
            isPrivateChat = chat.type is TdApi.ChatTypePrivate || chat.type is TdApi.ChatTypeSecret,
            isForum = isForumChat
        )
    }

    fun toChatMessageUi(
        msg: TdApi.Message,
        chatLastReadOutboxMessageId: Long,
        usersMap: Map<Long, TdApi.User>,
        chatsMap: Map<Long, TdApi.Chat>,
        messagesMap: Map<Long, TdApi.Message>,
        resolveFile: (TdApi.File?) -> Pair<String?, TdApi.File?>,
        requestDownloadIfThumb: (TdApi.File?) -> Unit,
        openedSelfDestructMessageIds: Set<Long> = emptySet(),
        failedMessageErrors: Map<Long, String> = emptyMap()
    ): ChatMessageUi {
        val senderName = resolveSenderName(msg.senderId, usersMap, chatsMap)
        val senderIdLong = when (val s = msg.senderId) {
            is TdApi.MessageSenderUser -> s.userId
            is TdApi.MessageSenderChat -> s.chatId
            else -> 0L
        }

        val (dayKey, dayLabel) = TdMessageFormatter.formatDateSeparator(msg.date)

        // Reply info
        var replyMsgId: Long? = null
        var replySender: String? = null
        var replyPreview: String? = null
        val r = msg.replyTo
        if (r is TdApi.MessageReplyToMessage) {
            replyMsgId = r.messageId
            val target = messagesMap[r.messageId]
            if (target != null) {
                replySender = resolveSenderName(target.senderId, usersMap, chatsMap).ifBlank { "הודעה" }
                replyPreview = TdMessageFormatter.formatMessagePreview(
                    target.content,
                    target.isOutgoing
                )
            } else {
                replySender = resolveOriginName(r.origin, usersMap, chatsMap) ?: "הודעה קודמת"
                replyPreview = r.quote?.text?.text
                    ?: r.content?.let { TdMessageFormatter.formatMessagePreview(it) }
                    ?: "טוען הודעה..."
            }
        }

        // Forwarded-from info
        val forwardedFrom = msg.forwardInfo?.origin?.let { resolveOriginName(it, usersMap, chatsMap) }

        // Link preview
        var linkPreview: LinkPreviewUi? = null
        val content = msg.content
        val linkPreviewContent = (content as? TdApi.MessageText)?.linkPreview
        if (linkPreviewContent != null) {
            val lp = linkPreviewContent
            val lpPhotoFile = when (val lt = lp.type) {
                is TdApi.LinkPreviewTypePhoto -> previewPhotoSize(lt.photo?.sizes)?.photo
                is TdApi.LinkPreviewTypeArticle -> previewPhotoSize(lt.photo?.sizes)?.photo
                else -> null
            }
            if (lpPhotoFile != null) requestDownloadIfThumb(lpPhotoFile)
            val (lpThumbPath, _) = resolveFile(lpPhotoFile)
            linkPreview = LinkPreviewUi(
                url = lp.url.orEmpty(),
                displayUrl = lp.displayUrl.orEmpty(),
                siteName = lp.siteName.orEmpty(),
                title = lp.title.orEmpty(),
                description = lp.description?.text.orEmpty(),
                thumbnailPath = lpThumbPath
            )
        }

        // Check expired or self-destructing/view-once state
        val isTdExpired = content is TdApi.MessageExpiredPhoto ||
            content is TdApi.MessageExpiredVideo ||
            content is TdApi.MessageExpiredVoiceNote ||
            content is TdApi.MessageExpiredVideoNote
        val selfDestructTimerSec = when (val sd = msg.selfDestructType) {
            is TdApi.MessageSelfDestructTypeImmediately -> 0
            is TdApi.MessageSelfDestructTypeTimer -> sd.selfDestructTime
            else -> -1
        }
        val contentMarkedSecret = (content is TdApi.MessagePhoto && content.isSecret) ||
            (content is TdApi.MessageVideo && content.isSecret) ||
            (content is TdApi.MessageVideoNote && content.isSecret)
        val isSelfDestruct = selfDestructTimerSec >= 0 || contentMarkedSecret
        val isLocallyExpired = isSelfDestruct && !msg.isOutgoing && openedSelfDestructMessageIds.contains(msg.id)
        val isExpiredMedia = isTdExpired || isLocallyExpired
        val expiredLabel = when {
            content is TdApi.MessageExpiredPhoto -> "תמונה חד-פעמית פגה"
            content is TdApi.MessageExpiredVideo -> "סרטון חד-פעמי פג"
            content is TdApi.MessageExpiredVoiceNote -> "הודעה קולית חד-פעמית פגה"
            content is TdApi.MessageExpiredVideoNote -> "הודעת וידאו חד-פעמית פגה"
            isLocallyExpired -> "המדיה נפתחה ונעלמה"
            else -> ""
        }

        // Media preview (never expose raw media when expired)
        val media = if (isExpiredMedia) {
            null
        } else {
            mapMedia(
                content = content,
                isSecretOrViewOnce = isSelfDestruct,
                selfDestructTimeSec = selfDestructTimerSec.coerceAtLeast(0),
                selfDestructRemainingSec = msg.selfDestructIn,
                isOutgoing = msg.isOutgoing,
                resolveFile = resolveFile,
                requestDownloadIfThumb = requestDownloadIfThumb
            )
        }

        // Reactions
        val reactions = msg.interactionInfo?.reactions?.reactions?.mapNotNull { react ->
            val emoji = (react.type as? TdApi.ReactionTypeEmoji)?.emoji ?: return@mapNotNull null
            ReactionUi(
                emoji = emoji,
                count = react.totalCount,
                isChosen = react.isChosen
            )
        }.orEmpty()

        val pollUi = if (!isExpiredMedia && content is TdApi.MessagePoll) {
            content.poll?.let { p ->
                PollUi(
                    id = p.id,
                    question = p.question?.text.orEmpty(),
                    options = p.options?.map { opt ->
                        PollOptionUi(
                            text = opt.text?.text.orEmpty(),
                            voterCount = opt.voterCount,
                            votePercentage = opt.votePercentage,
                            isChosen = opt.isChosen,
                            isBeingChosen = opt.isBeingChosen
                        )
                    }.orEmpty(),
                    totalVoterCount = p.totalVoterCount,
                    isAnonymous = p.isAnonymous,
                    allowsMultipleAnswers = p.allowsMultipleAnswers,
                    allowsRevoting = p.allowsRevoting,
                    isClosed = p.isClosed
                )
            }
        } else null

        val plainText = if (isExpiredMedia) {
            ""
        } else {
            TdMessageFormatter.extractPlainText(content, msg.isOutgoing)
        }
        val isSending = msg.sendingState is TdApi.MessageSendingStatePending
        val failedState = msg.sendingState as? TdApi.MessageSendingStateFailed
        val isFailed = failedState != null
        val sendErrorText = if (failedState != null) {
            failedMessageErrors[msg.id]
                ?: failedState.error?.let { e ->
                    val errMsg = e.message.orEmpty()
                    if (errMsg.isNotBlank()) "שגיאה ${e.code}: $errMsg" else "שגיאה ${e.code}"
                }
                ?: "השליחה נכשלה"
        } else null
        val isRead = msg.isOutgoing && !isSending && !isFailed && msg.id <= chatLastReadOutboxMessageId

        val forumTopicId = (msg.topicId as? TdApi.MessageTopicForum)?.forumTopicId ?: 0
        val replyInfo = msg.interactionInfo?.replyInfo
        val commentCount = replyInfo?.replyCount ?: 0
        val hasCommentThread = replyInfo != null

        return ChatMessageUi(
            id = msg.id,
            chatId = msg.chatId,
            senderName = senderName,
            senderId = senderIdLong,
            text = when {
                isExpiredMedia -> ""
                pollUi != null -> (content as? TdApi.MessagePoll)?.description?.text.orEmpty()
                media == null -> TdMessageFormatter.formatMessagePreview(content, msg.isOutgoing)
                else -> plainText
            },
            caption = plainText,
            formattedTime = TdMessageFormatter.formatMessageTime(msg.date),
            dateGroupLabel = dayLabel,
            dateDayKey = dayKey,
            isOutgoing = msg.isOutgoing,
            isSending = isSending,
            isFailed = isFailed,
            sendErrorText = sendErrorText,
            canRetry = failedState?.canRetry ?: false,
            isRead = isRead,
            isEdited = msg.editDate > 0,
            isPinned = msg.isPinned,
            dateSec = msg.date,
            replyToMessageId = replyMsgId,
            replySenderName = replySender,
            replyPreviewText = replyPreview,
            forwardedFrom = forwardedFrom,
            linkPreview = if (isExpiredMedia) null else linkPreview,
            media = media,
            poll = pollUi,
            reactions = reactions,
            isExpiredMedia = isExpiredMedia,
            expiredMediaLabel = expiredLabel,
            forumTopicId = forumTopicId,
            commentCount = commentCount,
            hasCommentThread = hasCommentThread
        )
    }

    private fun uploadStats(file: TdApi.File?): Triple<Boolean, Long, Float> {
        val remote = file?.remote ?: return Triple(false, 0L, 0f)
        if (!remote.isUploadingActive) return Triple(false, remote.uploadedSize, if (remote.isUploadingCompleted) 1f else 0f)
        val total = maxOf(file.size, file.expectedSize, 1L)
        val frac = (remote.uploadedSize.toFloat() / total.toFloat()).coerceIn(0.02f, 0.99f)
        return Triple(true, remote.uploadedSize, frac)
    }

    private fun mapMedia(
        content: TdApi.MessageContent?,
        isSecretOrViewOnce: Boolean,
        selfDestructTimeSec: Int,
        selfDestructRemainingSec: Double,
        isOutgoing: Boolean,
        resolveFile: (TdApi.File?) -> Pair<String?, TdApi.File?>,
        requestDownloadIfThumb: (TdApi.File?) -> Unit
    ): MediaPreviewUi? {
        return when (content) {
            is TdApi.MessagePhoto -> {
                val sizes = content.photo?.sizes
                val thumbSize = sizes?.firstOrNull()
                val bestSize = sizes?.lastOrNull()
                val previewSize = previewPhotoSize(sizes)
                val file = bestSize?.photo
                if (!isSecretOrViewOnce || isOutgoing) {
                    // Only the thumbnail and a bubble-sized preview
                    // download automatically. The full-size file
                    // used to download for every photo in the loaded
                    // history (up to the 2.5MB auto cap each); now
                    // the media viewer requests it on open, and the
                    // bubble/viewer show the preview until then.
                    requestDownloadIfThumb(thumbSize?.photo)
                    requestDownloadIfThumb(previewSize?.photo)
                }
                val (localPath, latestFile) = resolveFile(file)
                val (previewPath, _) = resolveFile(previewSize?.photo)
                val (thumbPath, _) = resolveFile(thumbSize?.photo)
                val (isUp, upBytes, upFrac) = uploadStats(latestFile)
                MediaPreviewUi(
                    kind = MediaKind.PHOTO,
                    fileId = latestFile?.id ?: file?.id ?: 0,
                    localPath = localPath,
                    thumbnailPath = previewPath ?: thumbPath ?: localPath,
                    fileSize = latestFile?.expectedSize ?: file?.expectedSize ?: 0L,
                    downloadedSize = latestFile?.local?.downloadedSize ?: 0L,
                    isDownloading = latestFile?.local?.isDownloadingActive == true,
                    isDownloaded = !localPath.isNullOrBlank(),
                    isUploading = isUp,
                    uploadedSize = upBytes,
                    uploadProgress = upFrac,
                    width = bestSize?.width ?: 0,
                    height = bestSize?.height ?: 0,
                    isSecretOrViewOnce = isSecretOrViewOnce,
                    selfDestructTimeSec = selfDestructTimeSec,
                    selfDestructRemainingSec = selfDestructRemainingSec
                )
            }
            is TdApi.MessageVideo -> {
                val v = content.video
                val file = v?.video
                val thumb = v?.thumbnail?.file
                if (!isSecretOrViewOnce || isOutgoing) {
                    requestDownloadIfThumb(thumb)
                }
                val (localPath, latestFile) = resolveFile(file)
                val (thumbPath, _) = resolveFile(thumb)
                val (isUp, upBytes, upFrac) = uploadStats(latestFile)
                MediaPreviewUi(
                    kind = MediaKind.VIDEO,
                    fileId = latestFile?.id ?: file?.id ?: 0,
                    localPath = localPath,
                    thumbnailPath = thumbPath,
                    fileName = v?.fileName.orEmpty(),
                    mimeType = v?.mimeType.orEmpty(),
                    fileSize = latestFile?.expectedSize ?: file?.expectedSize ?: 0L,
                    downloadedSize = latestFile?.local?.downloadedSize ?: 0L,
                    isDownloading = latestFile?.local?.isDownloadingActive == true,
                    isDownloaded = !localPath.isNullOrBlank(),
                    isUploading = isUp,
                    uploadedSize = upBytes,
                    uploadProgress = upFrac,
                    durationSec = v?.duration ?: 0,
                    width = v?.width ?: 0,
                    height = v?.height ?: 0,
                    isSecretOrViewOnce = isSecretOrViewOnce,
                    selfDestructTimeSec = selfDestructTimeSec,
                    selfDestructRemainingSec = selfDestructRemainingSec
                )
            }
            is TdApi.MessageVoiceNote -> {
                val vn = content.voiceNote
                val file = vn?.voice
                val (localPath, latestFile) = resolveFile(file)
                val (isUp, upBytes, upFrac) = uploadStats(latestFile)
                MediaPreviewUi(
                    kind = MediaKind.VOICE,
                    fileId = latestFile?.id ?: file?.id ?: 0,
                    localPath = localPath,
                    mimeType = vn?.mimeType.orEmpty(),
                    fileSize = latestFile?.expectedSize ?: file?.expectedSize ?: 0L,
                    downloadedSize = latestFile?.local?.downloadedSize ?: 0L,
                    isDownloading = latestFile?.local?.isDownloadingActive == true,
                    isDownloaded = !localPath.isNullOrBlank(),
                    isUploading = isUp,
                    uploadedSize = upBytes,
                    uploadProgress = upFrac,
                    durationSec = vn?.duration ?: 0,
                    waveform = vn?.waveform,
                    isSecretOrViewOnce = isSecretOrViewOnce,
                    selfDestructTimeSec = selfDestructTimeSec,
                    selfDestructRemainingSec = selfDestructRemainingSec
                )
            }
            is TdApi.MessageVideoNote -> {
                val vn = content.videoNote
                val file = vn?.video
                val thumb = vn?.thumbnail?.file
                if (!isSecretOrViewOnce || isOutgoing) {
                    requestDownloadIfThumb(thumb)
                }
                val (localPath, latestFile) = resolveFile(file)
                val (thumbPath, _) = resolveFile(thumb)
                val (isUp, upBytes, upFrac) = uploadStats(latestFile)
                MediaPreviewUi(
                    kind = MediaKind.VIDEO_NOTE,
                    fileId = latestFile?.id ?: file?.id ?: 0,
                    localPath = localPath,
                    thumbnailPath = thumbPath,
                    fileSize = latestFile?.expectedSize ?: file?.expectedSize ?: 0L,
                    downloadedSize = latestFile?.local?.downloadedSize ?: 0L,
                    isDownloading = latestFile?.local?.isDownloadingActive == true,
                    isDownloaded = !localPath.isNullOrBlank(),
                    isUploading = isUp,
                    uploadedSize = upBytes,
                    uploadProgress = upFrac,
                    durationSec = vn?.duration ?: 0,
                    isSecretOrViewOnce = isSecretOrViewOnce,
                    selfDestructTimeSec = selfDestructTimeSec,
                    selfDestructRemainingSec = selfDestructRemainingSec
                )
            }
            is TdApi.MessageAudio -> {
                val a = content.audio
                val file = a?.audio
                val (localPath, latestFile) = resolveFile(file)
                val (isUp, upBytes, upFrac) = uploadStats(latestFile)
                MediaPreviewUi(
                    kind = MediaKind.AUDIO,
                    fileId = latestFile?.id ?: file?.id ?: 0,
                    localPath = localPath,
                    fileName = a?.title?.ifBlank { a.fileName } ?: a?.fileName.orEmpty(),
                    mimeType = a?.mimeType.orEmpty(),
                    fileSize = latestFile?.expectedSize ?: file?.expectedSize ?: 0L,
                    downloadedSize = latestFile?.local?.downloadedSize ?: 0L,
                    isDownloading = latestFile?.local?.isDownloadingActive == true,
                    isDownloaded = !localPath.isNullOrBlank(),
                    isUploading = isUp,
                    uploadedSize = upBytes,
                    uploadProgress = upFrac,
                    durationSec = a?.duration ?: 0
                )
            }
            is TdApi.MessageDocument -> {
                val d = content.document
                val file = d?.document
                val thumb = d?.thumbnail?.file
                requestDownloadIfThumb(thumb)
                val (localPath, latestFile) = resolveFile(file)
                val (thumbPath, _) = resolveFile(thumb)
                val (isUp, upBytes, upFrac) = uploadStats(latestFile)
                MediaPreviewUi(
                    kind = MediaKind.DOCUMENT,
                    fileId = latestFile?.id ?: file?.id ?: 0,
                    localPath = localPath,
                    thumbnailPath = thumbPath,
                    fileName = d?.fileName.orEmpty().ifBlank { "קובץ" },
                    mimeType = d?.mimeType.orEmpty(),
                    fileSize = latestFile?.expectedSize ?: file?.expectedSize ?: 0L,
                    downloadedSize = latestFile?.local?.downloadedSize ?: 0L,
                    isDownloading = latestFile?.local?.isDownloadingActive == true,
                    isDownloaded = !localPath.isNullOrBlank(),
                    isUploading = isUp,
                    uploadedSize = upBytes,
                    uploadProgress = upFrac
                )
            }
            is TdApi.MessageSticker -> {
                val s = content.sticker
                val thumb = s?.thumbnail?.file
                requestDownloadIfThumb(thumb)
                requestDownloadIfThumb(s?.sticker)
                val (localPath, latestFile) = resolveFile(s?.sticker)
                val (thumbPath, _) = resolveFile(thumb)
                MediaPreviewUi(
                    kind = MediaKind.STICKER,
                    fileId = latestFile?.id ?: s?.sticker?.id ?: 0,
                    localPath = localPath,
                    thumbnailPath = thumbPath ?: localPath,
                    emoji = s?.emoji.orEmpty(),
                    isDownloaded = !localPath.isNullOrBlank()
                )
            }
            is TdApi.MessageAnimation -> {
                val a = content.animation
                val thumb = a?.thumbnail?.file
                requestDownloadIfThumb(thumb)
                val (localPath, latestFile) = resolveFile(a?.animation)
                val (thumbPath, _) = resolveFile(thumb)
                MediaPreviewUi(
                    kind = MediaKind.ANIMATION,
                    fileId = latestFile?.id ?: a?.animation?.id ?: 0,
                    localPath = localPath,
                    thumbnailPath = thumbPath,
                    fileName = a?.fileName.orEmpty(),
                    mimeType = a?.mimeType.orEmpty(),
                    fileSize = latestFile?.expectedSize ?: a?.animation?.expectedSize ?: 0L,
                    downloadedSize = latestFile?.local?.downloadedSize ?: 0L,
                    isDownloading = latestFile?.local?.isDownloadingActive == true,
                    isDownloaded = !localPath.isNullOrBlank(),
                    durationSec = a?.duration ?: 0
                )
            }
            is TdApi.MessageLocation -> {
                val loc = content.location
                MediaPreviewUi(
                    kind = MediaKind.LOCATION,
                    latitude = loc?.latitude ?: 0.0,
                    longitude = loc?.longitude ?: 0.0
                )
            }
            is TdApi.MessageContact -> {
                val ct = content.contact
                val name = listOfNotNull(ct?.firstName, ct?.lastName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { "איש קשר" }
                MediaPreviewUi(
                    kind = MediaKind.CONTACT,
                    contactName = name,
                    contactPhone = ct?.phoneNumber.orEmpty()
                )
            }
            else -> null
        }
    }

    fun resolveSenderName(
        sender: TdApi.MessageSender?,
        usersMap: Map<Long, TdApi.User>,
        chatsMap: Map<Long, TdApi.Chat>
    ): String {
        return when (sender) {
            is TdApi.MessageSenderUser -> {
                usersMap[sender.userId]?.let { u ->
                    listOfNotNull(u.firstName, u.lastName).filter { it.isNotBlank() }.joinToString(" ")
                        .ifBlank { u.usernames?.editableUsername.orEmpty() }
                }.orEmpty()
            }
            is TdApi.MessageSenderChat -> chatsMap[sender.chatId]?.title.orEmpty()
            else -> ""
        }
    }

    private fun resolveOriginName(
        origin: TdApi.MessageOrigin?,
        usersMap: Map<Long, TdApi.User>,
        chatsMap: Map<Long, TdApi.Chat>
    ): String? {
        return when (origin) {
            is TdApi.MessageOriginUser -> {
                usersMap[origin.senderUserId]?.let { u ->
                    listOfNotNull(u.firstName, u.lastName).filter { it.isNotBlank() }.joinToString(" ")
                } ?: "משתמש"
            }
            is TdApi.MessageOriginHiddenUser -> origin.senderName.takeIf { it.isNotBlank() } ?: "משתמש מוסתר"
            is TdApi.MessageOriginChat -> chatsMap[origin.senderChatId]?.title ?: "קבוצה"
            is TdApi.MessageOriginChannel -> chatsMap[origin.chatId]?.title ?: "ערוץ"
            else -> null
        }
    }

    /**
     * Largest photo size that is still bubble/preview-sized
     * (long edge <= 1024px), or the smallest size when every
     * size is larger. This is the biggest file that may download
     * automatically; anything bigger waits for an explicit open.
     */
    private fun previewPhotoSize(sizes: Array<TdApi.PhotoSize>?): TdApi.PhotoSize? {
        if (sizes.isNullOrEmpty()) return null
        return sizes
            .filter { maxOf(it.width, it.height) <= 1024 }
            .maxByOrNull { maxOf(it.width, it.height) }
            ?: sizes.minByOrNull { maxOf(it.width, it.height) }
    }
}
