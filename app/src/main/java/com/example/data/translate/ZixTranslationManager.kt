package com.example.data.translate

import android.util.LruCache
import androidx.compose.runtime.Immutable
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.PollUi
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Immutable
sealed interface MessageTranslationUiState {
    data object Detecting : MessageTranslationUiState
    data class DownloadingModel(
        val sourceLanguageCode: String,
        val sourceLanguageName: String
    ) : MessageTranslationUiState
    data class Translating(
        val sourceLanguageCode: String,
        val sourceLanguageName: String
    ) : MessageTranslationUiState
    data class Translated(
        val translatedText: String,
        val translatedPollQuestion: String = "",
        val translatedPollOptions: List<String> = emptyList(),
        val sourceLanguageCode: String,
        val sourceLanguageName: String,
        val isOnDevice: Boolean,
        val showTranslation: Boolean = true
    ) : MessageTranslationUiState
    data class AlreadyTargetLanguage(
        val targetLanguageName: String
    ) : MessageTranslationUiState
    data class Error(
        val message: String
    ) : MessageTranslationUiState
}

interface TranslationBackend {
    suspend fun identifyLanguage(text: String): String
    suspend fun translateViaServerMessage(chatId: Long, messageId: Long, targetLang: String): Result<String>
    suspend fun translateViaServerText(text: String, targetLang: String): Result<String>
    suspend fun isLocalModelDownloaded(sourceLang: String, targetLang: String): Boolean
    suspend fun ensureLocalModelDownloaded(sourceLang: String, targetLang: String): Result<Unit>
    suspend fun translateLocally(text: String, sourceLang: String, targetLang: String): Result<String>
}

class DefaultTranslationBackend(
    private val serverMessageTranslator: (chatId: Long, messageId: Long, toLang: String, (String?, String?) -> Unit) -> Unit,
    private val serverTextTranslator: (text: String, toLang: String, (String?, String?) -> Unit) -> Unit
) : TranslationBackend {

    private val languageIdentifier by lazy { LanguageIdentification.getClient() }

    override suspend fun identifyLanguage(text: String): String {
        val sample = text.trim().take(600)
        if (sample.isEmpty()) return "und"
        val mlCode = runCatching {
            awaitTask(languageIdentifier.identifyLanguage(sample))
        }.getOrNull()
        val normalized = ZixTranslationManager.normalizeLanguageCode(mlCode.orEmpty())
        return if (normalized.isBlank() || normalized == "und") {
            ZixTranslationManager.detectLanguageByScript(sample)
        } else {
            normalized
        }
    }

    override suspend fun translateViaServerMessage(
        chatId: Long,
        messageId: Long,
        targetLang: String
    ): Result<String> = suspendCancellableCoroutine { cont ->
        serverMessageTranslator(chatId, messageId, targetLang) { text, err ->
            if (!cont.isActive) return@serverMessageTranslator
            if (err == null && !text.isNullOrBlank()) {
                cont.resume(Result.success(text))
            } else {
                cont.resume(Result.failure(IllegalStateException(err ?: "תרגום שרת לא זמין")))
            }
        }
    }

    override suspend fun translateViaServerText(
        text: String,
        targetLang: String
    ): Result<String> = suspendCancellableCoroutine { cont ->
        serverTextTranslator(text, targetLang) { out, err ->
            if (!cont.isActive) return@serverTextTranslator
            if (err == null && !out.isNullOrBlank()) {
                cont.resume(Result.success(out))
            } else {
                cont.resume(Result.failure(IllegalStateException(err ?: "תרגום שרת לא זמין")))
            }
        }
    }

    override suspend fun isLocalModelDownloaded(sourceLang: String, targetLang: String): Boolean {
        val src = TranslateLanguage.fromLanguageTag(sourceLang) ?: return false
        val dst = TranslateLanguage.fromLanguageTag(targetLang) ?: return false
        return runCatching {
            val rm = RemoteModelManager.getInstance()
            val srcDone = awaitTask(rm.isModelDownloaded(TranslateRemoteModel.Builder(src).build()))
            val dstDone = awaitTask(rm.isModelDownloaded(TranslateRemoteModel.Builder(dst).build()))
            srcDone && dstDone
        }.getOrDefault(false)
    }

    override suspend fun ensureLocalModelDownloaded(sourceLang: String, targetLang: String): Result<Unit> {
        val src = TranslateLanguage.fromLanguageTag(sourceLang)
            ?: return Result.failure(IllegalArgumentException("שפת המקור ($sourceLang) אינה נתמכת בתרגום מקומי"))
        val dst = TranslateLanguage.fromLanguageTag(targetLang)
            ?: return Result.failure(IllegalArgumentException("שפת היעד ($targetLang) אינה נתמכת בתרגום מקומי"))
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(src)
            .setTargetLanguage(dst)
            .build()
        val translator = Translation.getClient(options)
        return try {
            val conditions = DownloadConditions.Builder().build()
            awaitTask(translator.downloadModelIfNeeded(conditions))
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { translator.close() }
        }
    }

    override suspend fun translateLocally(text: String, sourceLang: String, targetLang: String): Result<String> {
        val src = TranslateLanguage.fromLanguageTag(sourceLang)
            ?: return Result.failure(IllegalArgumentException("שפת המקור ($sourceLang) אינה נתמכת בתרגום מקומי"))
        val dst = TranslateLanguage.fromLanguageTag(targetLang)
            ?: return Result.failure(IllegalArgumentException("שפת היעד ($targetLang) אינה נתמכת בתרגום מקומי"))
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(src)
            .setTargetLanguage(dst)
            .build()
        val translator = Translation.getClient(options)
        return try {
            val conditions = DownloadConditions.Builder().build()
            awaitTask(translator.downloadModelIfNeeded(conditions))
            val out = awaitTask(translator.translate(text))
            Result.success(out)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { translator.close() }
        }
    }

    private suspend fun <T> awaitTask(task: Task<T>): T = suspendCancellableCoroutine { cont ->
        task.addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }.addOnFailureListener { e ->
            if (cont.isActive) cont.resumeWithException(e)
        }
    }
}

/** Translation UI state is keyed by chat + message: message ids are only
 *  unique inside one chat, so a bare message id can leak a translation
 *  onto a different chat's message with the same id. */
data class TranslationStateKey(val chatId: Long, val messageId: Long)

private data class TranslationCacheKey(
    val chatId: Long,
    val messageId: Long,
    val sourceHash: Int,
    val targetLang: String
)

class ZixTranslationManager(
    private val backend: TranslationBackend
) {
    private val cache = object : LruCache<TranslationCacheKey, MessageTranslationUiState>(400) {}
    private val cacheLock = Any()
    private val inFlightKeys = ConcurrentHashMap.newKeySet<TranslationCacheKey>()

    private val _states =
        MutableStateFlow<Map<TranslationStateKey, MessageTranslationUiState>>(emptyMap())
    val states: StateFlow<Map<TranslationStateKey, MessageTranslationUiState>> = _states

    // Negative cache: a failed auto-translation is not retried on every
    // message-list update. Manual translation always bypasses it.
    private val failedAtMs = ConcurrentHashMap<TranslationCacheKey, Long>()

    private fun updateMessageState(
        chatId: Long,
        messageId: Long,
        state: MessageTranslationUiState?
    ) {
        val key = TranslationStateKey(chatId, messageId)
        val current = _states.value.toMutableMap()
        if (state == null) current.remove(key) else current[key] = state
        _states.value = current
    }

    private fun updateMessageState(message: ChatMessageUi, state: MessageTranslationUiState?) =
        updateMessageState(message.chatId, message.id, state)

    /** Drops every translation state/cache entry (account switch/logout). */
    fun clearAll() {
        _states.value = emptyMap()
        synchronized(cacheLock) { cache.evictAll() }
        failedAtMs.clear()
        inFlightKeys.clear()
    }

    private fun recentFailure(key: TranslationCacheKey): Boolean {
        val at = failedAtMs[key] ?: return false
        if (System.currentTimeMillis() - at < FAILURE_TTL_MS) return true
        failedAtMs.remove(key)
        return false
    }

    private fun recordFailure(key: TranslationCacheKey) {
        failedAtMs[key] = System.currentTimeMillis()
    }

    fun getCachedState(message: ChatMessageUi, targetLangRaw: String): MessageTranslationUiState? {
        val targetLang = normalizeLanguageCode(targetLangRaw).ifBlank { "he" }
        val key = buildCacheKey(message, targetLang) ?: return null
        synchronized(cacheLock) { cache.get(key) }?.let { return it }
        return if (recentFailure(key)) {
            MessageTranslationUiState.Error("התרגום נכשל")
        } else {
            null
        }
    }

    fun toggleShowTranslation(chatId: Long, messageId: Long) {
        val key = TranslationStateKey(chatId, messageId)
        val cur = _states.value[key] as? MessageTranslationUiState.Translated ?: return
        val toggled = cur.copy(showTranslation = !cur.showTranslation)
        updateMessageState(chatId, messageId, toggled)
        synchronized(cacheLock) {
            val snapshot = cache.snapshot()
            snapshot.entries.firstOrNull {
                it.key.chatId == chatId && it.key.messageId == messageId
            }?.let { (k, _) ->
                cache.put(k, toggled)
            }
        }
    }

    fun hideOrClearState(chatId: Long, messageId: Long) {
        updateMessageState(chatId, messageId, null)
    }

    suspend fun translateMessage(
        message: ChatMessageUi,
        targetLangRaw: String,
        isAuto: Boolean,
        doNotTranslateLanguages: Set<String>
    ): MessageTranslationUiState? {
        val sourceBundle = extractTranslatableSource(message) ?: return null
        val targetLang = normalizeLanguageCode(targetLangRaw).ifBlank { "he" }
        val targetName = hebrewLanguageName(targetLang)
        val cacheKey = TranslationCacheKey(
            chatId = message.chatId,
            messageId = message.id,
            sourceHash = sourceBundle.hashCode(),
            targetLang = targetLang
        )

        synchronized(cacheLock) { cache.get(cacheKey) }?.let { cached ->
            if (isAuto && cached is MessageTranslationUiState.AlreadyTargetLanguage) {
                return cached
            }
            if (cached !is MessageTranslationUiState.Error) {
                updateMessageState(message, cached)
                return cached
            }
        }

        if (isAuto && recentFailure(cacheKey)) {
            return MessageTranslationUiState.Error("התרגום נכשל")
        }

        if (!inFlightKeys.add(cacheKey)) {
            return _states.value[TranslationStateKey(message.chatId, message.id)]
        }

        return try {
            withContext(Dispatchers.IO) {
                if (!isAuto) {
                    updateMessageState(message, MessageTranslationUiState.Detecting)
                }

                val combinedSample = buildCombinedSample(message.text, message.poll)
                val detected = normalizeLanguageCode(backend.identifyLanguage(combinedSample))
                val effectiveSourceCode = if (detected == "und" || detected.isBlank()) "en" else detected
                val sourceName = hebrewLanguageName(effectiveSourceCode)

                if (detected == targetLang) {
                    val already = MessageTranslationUiState.AlreadyTargetLanguage(targetName)
                    failedAtMs.remove(cacheKey)
                    synchronized(cacheLock) { cache.put(cacheKey, already) }
                    if (!isAuto) {
                        updateMessageState(message, already)
                    }
                    return@withContext already
                }

                if (isAuto && doNotTranslateLanguages.map { normalizeLanguageCode(it) }.contains(detected)) {
                    return@withContext null
                }

                updateMessageState(
                    message.id,
                    MessageTranslationUiState.Translating(effectiveSourceCode, sourceName)
                )

                // Step 1: Try TDLib translation first
                val tdResult = translateViaTdLib(message, targetLang)
                if (tdResult != null) {
                    val resultState = tdResult.copy(
                        sourceLanguageCode = effectiveSourceCode,
                        sourceLanguageName = sourceName,
                        isOnDevice = false,
                        showTranslation = true
                    )
                    failedAtMs.remove(cacheKey)
                    synchronized(cacheLock) { cache.put(cacheKey, resultState) }
                    updateMessageState(message, resultState)
                    return@withContext resultState
                }

                // Step 2: Fallback to on-device ML Kit Translate
                val mlSupportedSource = TranslateLanguage.fromLanguageTag(effectiveSourceCode) != null
                val mlSupportedTarget = TranslateLanguage.fromLanguageTag(targetLang) != null
                if (!mlSupportedSource || !mlSupportedTarget) {
                    val err = MessageTranslationUiState.Error("שפה זו ($sourceName ← $targetName) אינה נתמכת לתרגום במכשיר")
                    recordFailure(cacheKey)
                    if (!isAuto) updateMessageState(message, err)
                    return@withContext err
                }

                val downloaded = backend.isLocalModelDownloaded(effectiveSourceCode, targetLang)
                if (!downloaded) {
                    updateMessageState(
                        message.id,
                        MessageTranslationUiState.DownloadingModel(effectiveSourceCode, sourceName)
                    )
                    val dlRes = backend.ensureLocalModelDownloaded(effectiveSourceCode, targetLang)
                    if (dlRes.isFailure) {
                        val err = MessageTranslationUiState.Error(
                            dlRes.exceptionOrNull()?.localizedMessage ?: "הורדת מודל השפה נכשלה"
                        )
                        recordFailure(cacheKey)
                        if (!isAuto) updateMessageState(message, err) else updateMessageState(message, null)
                        return@withContext err
                    }
                }

                updateMessageState(
                    message.id,
                    MessageTranslationUiState.Translating(effectiveSourceCode, sourceName)
                )

                val mlResult = translateLocallyAllParts(message, effectiveSourceCode, targetLang)
                if (mlResult.isSuccess) {
                    val translatedState = mlResult.getOrThrow().copy(
                        sourceLanguageCode = effectiveSourceCode,
                        sourceLanguageName = sourceName,
                        isOnDevice = true,
                        showTranslation = true
                    )
                    failedAtMs.remove(cacheKey)
                    synchronized(cacheLock) { cache.put(cacheKey, translatedState) }
                    updateMessageState(message, translatedState)
                    translatedState
                } else {
                    val err = MessageTranslationUiState.Error(
                        mlResult.exceptionOrNull()?.localizedMessage ?: "התרגום נכשל"
                    )
                    recordFailure(cacheKey)
                    if (!isAuto) updateMessageState(message, err) else updateMessageState(message, null)
                    err
                }
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            recordFailure(cacheKey)
            val err = MessageTranslationUiState.Error(
                t.localizedMessage ?: "התרגום נכשל"
            )
            if (!isAuto) updateMessageState(message, err)
            err
        } finally {
            inFlightKeys.remove(cacheKey)
        }
    }

    private suspend fun translateViaTdLib(
        message: ChatMessageUi,
        targetLang: String
    ): MessageTranslationUiState.Translated? {
        val poll = message.poll
        if (poll == null) {
            if (message.text.isBlank()) return null
            val res = backend.translateViaServerMessage(message.chatId, message.id, targetLang)
            val txt = res.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
            return MessageTranslationUiState.Translated(
                translatedText = txt,
                sourceLanguageCode = "",
                sourceLanguageName = "",
                isOnDevice = false
            )
        }

        // Poll translation: question + each option + optional description via TranslateText
        val qRes = if (poll.question.isNotBlank()) {
            backend.translateViaServerText(poll.question, targetLang).getOrNull() ?: return null
        } else ""
        val translatedOpts = ArrayList<String>(poll.options.size)
        for (opt in poll.options) {
            val optTranslated = if (opt.text.isNotBlank()) {
                backend.translateViaServerText(opt.text, targetLang).getOrNull() ?: return null
            } else ""
            translatedOpts.add(optTranslated)
        }
        val descTranslated = if (message.text.isNotBlank()) {
            backend.translateViaServerText(message.text, targetLang).getOrNull().orEmpty()
        } else ""

        return MessageTranslationUiState.Translated(
            translatedText = descTranslated,
            translatedPollQuestion = qRes,
            translatedPollOptions = translatedOpts,
            sourceLanguageCode = "",
            sourceLanguageName = "",
            isOnDevice = false
        )
    }

    private suspend fun translateLocallyAllParts(
        message: ChatMessageUi,
        sourceLang: String,
        targetLang: String
    ): Result<MessageTranslationUiState.Translated> {
        val poll = message.poll
        if (poll == null) {
            val res = backend.translateLocally(message.text, sourceLang, targetLang)
            return res.map { txt ->
                MessageTranslationUiState.Translated(
                    translatedText = txt,
                    sourceLanguageCode = sourceLang,
                    sourceLanguageName = hebrewLanguageName(sourceLang),
                    isOnDevice = true
                )
            }
        }

        val qRes = if (poll.question.isNotBlank()) {
            val r = backend.translateLocally(poll.question, sourceLang, targetLang)
            if (r.isFailure) return Result.failure(r.exceptionOrNull() ?: IllegalStateException("שגיאה בתרגום"))
            r.getOrThrow()
        } else ""

        val translatedOpts = ArrayList<String>(poll.options.size)
        for (opt in poll.options) {
            val o = if (opt.text.isNotBlank()) {
                val r = backend.translateLocally(opt.text, sourceLang, targetLang)
                if (r.isFailure) return Result.failure(r.exceptionOrNull() ?: IllegalStateException("שגיאה בתרגום"))
                r.getOrThrow()
            } else ""
            translatedOpts.add(o)
        }

        val descRes = if (message.text.isNotBlank()) {
            backend.translateLocally(message.text, sourceLang, targetLang).getOrNull().orEmpty()
        } else ""

        return Result.success(
            MessageTranslationUiState.Translated(
                translatedText = descRes,
                translatedPollQuestion = qRes,
                translatedPollOptions = translatedOpts,
                sourceLanguageCode = sourceLang,
                sourceLanguageName = hebrewLanguageName(sourceLang),
                isOnDevice = true
            )
        )
    }

    private fun buildCacheKey(message: ChatMessageUi, targetLang: String): TranslationCacheKey? {
        val src = extractTranslatableSource(message) ?: return null
        return TranslationCacheKey(message.chatId, message.id, src.hashCode(), targetLang)
    }

    companion object {
        private const val FAILURE_TTL_MS = 10 * 60 * 1000L

        val commonSelectableLanguages: List<Pair<String, String>> = listOf(
            "he" to "עברית",
            "en" to "אנגלית",
            "ar" to "ערבית",
            "ru" to "רוסית",
            "fr" to "צרפתית",
            "es" to "ספרדית",
            "de" to "גרמנית",
            "uk" to "אוקראינית",
            "it" to "איטלקית",
            "pt" to "פורטוגזית",
            "tr" to "טורקית",
            "fa" to "פרסית"
        )

        fun hasTranslatableContent(message: ChatMessageUi): Boolean {
            if (message.isExpiredMedia) return false
            if (message.text.isNotBlank()) return true
            val p = message.poll
            return p != null && (p.question.isNotBlank() || p.options.any { it.text.isNotBlank() })
        }

        private fun extractTranslatableSource(message: ChatMessageUi): String? {
            if (!hasTranslatableContent(message)) return null
            return buildCombinedSample(message.text, message.poll)
        }

        private fun buildCombinedSample(text: String, poll: PollUi?): String {
            return if (poll == null) {
                text.trim()
            } else {
                buildString {
                    if (poll.question.isNotBlank()) append(poll.question.trim())
                    poll.options.forEach {
                        if (it.text.isNotBlank()) append('\n').append(it.text.trim())
                    }
                    if (text.isNotBlank()) append('\n').append(text.trim())
                }.trim()
            }
        }

        fun normalizeLanguageCode(raw: String): String {
            val primary = raw.trim()
                .lowercase()
                .substringBefore('-')
                .substringBefore('_')
            return when (primary) {
                "iw" -> "he"
                "in" -> "id"
                "ji" -> "yi"
                "" -> "und"
                else -> primary
            }
        }

        fun detectLanguageByScript(sample: String): String {
            var hebrew = 0
            var arabic = 0
            var cyrillic = 0
            var cjk = 0
            var latin = 0
            for (ch in sample) {
                when (ch.code) {
                    in 0x0590..0x05FF -> hebrew++
                    in 0x0600..0x06FF, in 0x0750..0x077F -> arabic++
                    in 0x0400..0x04FF -> cyrillic++
                    in 0x4E00..0x9FFF, in 0x3040..0x30FF -> cjk++
                    in 0x0041..0x007A, in 0x00C0..0x024F -> latin++
                }
            }
            val max = maxOf(hebrew, arabic, cyrillic, cjk, latin)
            if (max == 0) return "und"
            return when (max) {
                hebrew -> "he"
                arabic -> "ar"
                cyrillic -> "ru"
                cjk -> "zh"
                else -> "en"
            }
        }

        fun hebrewLanguageName(codeRaw: String): String {
            return when (normalizeLanguageCode(codeRaw)) {
                "he" -> "עברית"
                "en" -> "אנגלית"
                "ar" -> "ערבית"
                "ru" -> "רוסית"
                "fr" -> "צרפתית"
                "es" -> "ספרדית"
                "de" -> "גרמנית"
                "uk" -> "אוקראינית"
                "it" -> "איטלקית"
                "pt" -> "פורטוגזית"
                "tr" -> "טורקית"
                "fa" -> "פרסית"
                "zh" -> "סינית"
                "ja" -> "יפנית"
                "ko" -> "קוריאנית"
                "nl" -> "הולנדית"
                "pl" -> "פולנית"
                "el" -> "יוונית"
                "hi" -> "הינדית"
                "id" -> "אינדונזית"
                "yi" -> "יידיש"
                else -> codeRaw.uppercase()
            }
        }
    }
}
