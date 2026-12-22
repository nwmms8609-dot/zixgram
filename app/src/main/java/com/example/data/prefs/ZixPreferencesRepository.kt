package com.example.data.prefs

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.AppLockManager
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.zixDataStore: DataStore<Preferences> by preferencesDataStore(name = "zix_prefs")

enum class ZixBackgroundType {
    NONE,
    IMAGE,
    VIDEO,
    LIVE_ANIMATED
}

enum class ZixBackgroundScope {
    CHATS_ONLY,
    WHOLE_APP
}

enum class ZixSendButtonStyle(val label: String) {
    CLASSIC("קלאסי"),
    PULSE("פעימה"),
    ROCKET("שיגור"),
    WAVE("גל")
}

@Immutable
data class ZixPrefsState(
    val featureStates: List<Boolean> = ZixFeaturesCatalog.all.map { it.defaultEnabled },
    val themeMode: ThemeMode = ThemeMode.DARK,
    val walletRegistered: Boolean = false,
    val chatWallpaperId: Int = 0,
    val chatFontSizeScale: Float = 1.0f,
    val animationsEnabled: Boolean = true,
    val inAppBrowser: Boolean = true,
    val sendByEnter: Boolean = false,
    val inAppSounds: Boolean = true,
    val inAppVibration: Boolean = true,
    val inAppPreviews: Boolean = true,
    val autoPlayGifs: Boolean = true,
    val autoPlayVideos: Boolean = true,
    val dataSaver: Boolean = false,
    val powerSavingMode: Boolean = false,
    val pinSaltBase64: String = "",
    val pinHashBase64: String = "",
    val biometricLockEnabled: Boolean = false,
    val lockTimeoutSec: Int = 60,
    val hideInRecents: Boolean = true,
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val selectedLanguageId: String = "he",
    val streamVideos: Boolean = true,
    val cacheLimitMb: Int = 2048,
    val autoTranslateForeign: Boolean = false,
    val doNotTranslateLanguages: Set<String> = emptySet(),
    val autoTranslatePerChat: Map<Long, Boolean> = emptyMap(),
    val customWallpaperPath: String = "",
    val chatThemeColors: Map<Long, Int> = emptyMap(),
    val backgroundType: ZixBackgroundType = ZixBackgroundType.NONE,
    val backgroundScope: ZixBackgroundScope = ZixBackgroundScope.CHATS_ONLY,
    val liveWallpaperPresetId: Int = 0,
    val backgroundVideoPath: String = "",
    val perChatBackgrounds: Map<Long, String> = emptyMap(),
    val animatedBubbleThemes: Boolean = true,
    val perChatAccentEnabled: Boolean = true,
    val sendButtonStyle: ZixSendButtonStyle = ZixSendButtonStyle.CLASSIC,
    val stickerQuickSwitchEnabled: Boolean = true,
    val perChatBackgroundEnabled: Boolean = true,
    val compactBubbleDensity: Boolean = false,
    val reportingConsentPrompted: Boolean = false,
    val reportingConsentEnabled: Boolean = false,
    val reportingEmail: String = "",
    val dismissedAnnouncementIds: Set<String> = emptySet(),
    val dismissedAlertIds: Set<String> = emptySet(),
    val firstLaunchIntroShown: Boolean = false,
    // Liquid-glass tuning (Glass Lab / appearance settings). The four
    // floats are multipliers in 0..1.5, 1 = the stock material.
    val glassIntensity: Float = 1f,
    val glassRefraction: Float = 1f,
    val glassBlur: Float = 1f,
    val glassRim: Float = 1f,
    val glassClear: Boolean = false,
    val glassPerformance: Boolean = false,
    // Privacy (triplet 1): ghost read = open/read chats without the
    // automatic ViewMessages read receipt; hidden chats are filtered out
    // of the chat list by the UI layer (ids only, nothing is deleted or
    // archived on Telegram's side).
    val ghostReadMode: Boolean = false,
    val hiddenChatIds: Set<Long> = emptySet(),
    val lockedChatIds: Set<Long> = emptySet(),
    // 6.3: 3D chat depth/parallax, user can turn it off.
    val chat3dEnabled: Boolean = false
) {
    val hasPasscode: Boolean get() = pinSaltBase64.isNotBlank() && pinHashBase64.isNotBlank()
}

class ZixPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLET_REGISTERED = booleanPreferencesKey("wallet_registered")
        val CHAT_WALLPAPER_ID = intPreferencesKey("chat_wallpaper_id")
        val CHAT_FONT_SCALE = floatPreferencesKey("chat_font_scale")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val IN_APP_BROWSER = booleanPreferencesKey("in_app_browser")
        val SEND_BY_ENTER = booleanPreferencesKey("send_by_enter")
        val IN_APP_SOUNDS = booleanPreferencesKey("in_app_sounds")
        val IN_APP_VIBRATION = booleanPreferencesKey("in_app_vibration")
        val IN_APP_PREVIEWS = booleanPreferencesKey("in_app_previews")
        val AUTO_PLAY_GIFS = booleanPreferencesKey("auto_play_gifs")
        val AUTO_PLAY_VIDEOS = booleanPreferencesKey("auto_play_videos")
        val DATA_SAVER = booleanPreferencesKey("data_saver")
        val POWER_SAVING = booleanPreferencesKey("power_saving")
        val LEGACY_PASSCODE_PIN = stringPreferencesKey("passcode_pin")
        val PIN_SALT_B64 = stringPreferencesKey("pin_salt_b64")
        val PIN_HASH_B64 = stringPreferencesKey("pin_hash_b64")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val LOCK_TIMEOUT_SEC = intPreferencesKey("lock_timeout_sec")
        val HIDE_IN_RECENTS = booleanPreferencesKey("hide_in_recents")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL_MS = longPreferencesKey("pin_lockout_until_ms")
        val SELECTED_LANG = stringPreferencesKey("selected_language_id")
        val STREAM_VIDEOS = booleanPreferencesKey("stream_videos")
        val CACHE_LIMIT_MB = intPreferencesKey("cache_limit_mb")
        val AUTO_TRANSLATE_FOREIGN = booleanPreferencesKey("auto_translate_foreign")
        val DO_NOT_TRANSLATE_LANGS = stringPreferencesKey("do_not_translate_langs")
        val AUTO_TRANSLATE_PER_CHAT = stringPreferencesKey("auto_translate_per_chat")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val CHAT_THEME_COLORS = stringPreferencesKey("chat_theme_colors")
        val BG_TYPE = stringPreferencesKey("zix_bg_type")
        val BG_SCOPE = stringPreferencesKey("zix_bg_scope")
        val LIVE_WALLPAPER_ID = intPreferencesKey("zix_live_wallpaper_id")
        val BG_VIDEO_PATH = stringPreferencesKey("zix_bg_video_path")
        val PER_CHAT_BG = stringPreferencesKey("zix_per_chat_bg")
        val ANIMATED_BUBBLE_THEMES = booleanPreferencesKey("zix_animated_bubble_themes")
        val PER_CHAT_ACCENT_ENABLED = booleanPreferencesKey("zix_per_chat_accent_enabled")
        val SEND_BUTTON_STYLE = stringPreferencesKey("zix_send_button_style")
        val STICKER_QUICK_SWITCH = booleanPreferencesKey("zix_sticker_quick_switch")
        val PER_CHAT_BG_ENABLED = booleanPreferencesKey("zix_per_chat_bg_enabled")
        val COMPACT_BUBBLE_DENSITY = booleanPreferencesKey("zix_compact_bubble_density")
        val REPORTING_PROMPTED = booleanPreferencesKey("zix_reporting_prompted")
        val REPORTING_ENABLED = booleanPreferencesKey("zix_reporting_enabled")
        val REPORTING_EMAIL = stringPreferencesKey("zix_reporting_email")
        val DISMISSED_ANNOUNCEMENTS = stringPreferencesKey("zix_dismissed_announcements")
        val DISMISSED_ALERTS = stringPreferencesKey("zix_dismissed_alerts")
        val FIRST_LAUNCH_INTRO_SHOWN = booleanPreferencesKey("zix_first_launch_intro_shown")
        val GLASS_INTENSITY = floatPreferencesKey("zix_glass_intensity")
        val GLASS_REFRACTION = floatPreferencesKey("zix_glass_refraction")
        val GLASS_BLUR = floatPreferencesKey("zix_glass_blur")
        val GLASS_RIM = floatPreferencesKey("zix_glass_rim")
        val GLASS_CLEAR = booleanPreferencesKey("zix_glass_clear")
        val GLASS_PERFORMANCE = booleanPreferencesKey("zix_glass_performance")
        val GHOST_READ_MODE = booleanPreferencesKey("zix_ghost_read_mode")
        val CHAT_3D_ENABLED = booleanPreferencesKey("zix_chat_3d_enabled")
        val HIDDEN_CHAT_IDS = stringPreferencesKey("zix_hidden_chat_ids")
        val LOCKED_CHAT_IDS = stringPreferencesKey("zix_locked_chat_ids")
        fun featureKey(index: Int) = if (index == ZixFeaturesCatalog.IDX_SNOW) {
            booleanPreferencesKey("feature_3_snow")
        } else {
            booleanPreferencesKey("feature_$index")
        }
    }

    val prefsFlow: Flow<ZixPrefsState> = context.zixDataStore.data.map { prefs ->
        val features = ZixFeaturesCatalog.all.map { item ->
            prefs[Keys.featureKey(item.index)] ?: item.defaultEnabled
        }
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        ZixPrefsState(
            featureStates = features,
            themeMode = themeMode,
            walletRegistered = prefs[Keys.WALLET_REGISTERED] ?: false,
            chatWallpaperId = prefs[Keys.CHAT_WALLPAPER_ID] ?: 0,
            chatFontSizeScale = prefs[Keys.CHAT_FONT_SCALE] ?: 1.0f,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            inAppBrowser = prefs[Keys.IN_APP_BROWSER] ?: true,
            sendByEnter = prefs[Keys.SEND_BY_ENTER] ?: false,
            inAppSounds = prefs[Keys.IN_APP_SOUNDS] ?: true,
            inAppVibration = prefs[Keys.IN_APP_VIBRATION] ?: true,
            inAppPreviews = prefs[Keys.IN_APP_PREVIEWS] ?: true,
            autoPlayGifs = prefs[Keys.AUTO_PLAY_GIFS] ?: true,
            autoPlayVideos = prefs[Keys.AUTO_PLAY_VIDEOS] ?: true,
            dataSaver = prefs[Keys.DATA_SAVER] ?: false,
            powerSavingMode = prefs[Keys.POWER_SAVING] ?: false,
            pinSaltBase64 = prefs[Keys.PIN_SALT_B64].orEmpty(),
            pinHashBase64 = prefs[Keys.PIN_HASH_B64].orEmpty(),
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            lockTimeoutSec = prefs[Keys.LOCK_TIMEOUT_SEC] ?: 60,
            hideInRecents = prefs[Keys.HIDE_IN_RECENTS] ?: true,
            pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
            pinLockoutUntilMs = prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L,
            selectedLanguageId = prefs[Keys.SELECTED_LANG] ?: "he",
            streamVideos = prefs[Keys.STREAM_VIDEOS] ?: true,
            cacheLimitMb = prefs[Keys.CACHE_LIMIT_MB] ?: 2048,
            autoTranslateForeign = prefs[Keys.AUTO_TRANSLATE_FOREIGN] ?: false,
            doNotTranslateLanguages = prefs[Keys.DO_NOT_TRANSLATE_LANGS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: emptySet(),
            autoTranslatePerChat = parseChatBooleanMap(prefs[Keys.AUTO_TRANSLATE_PER_CHAT].orEmpty()),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH].orEmpty(),
            chatThemeColors = parseChatIntMap(prefs[Keys.CHAT_THEME_COLORS].orEmpty()),
            backgroundType = runCatching {
                ZixBackgroundType.valueOf(prefs[Keys.BG_TYPE] ?: ZixBackgroundType.NONE.name)
            }.getOrDefault(ZixBackgroundType.NONE),
            backgroundScope = runCatching {
                ZixBackgroundScope.valueOf(prefs[Keys.BG_SCOPE] ?: ZixBackgroundScope.CHATS_ONLY.name)
            }.getOrDefault(ZixBackgroundScope.CHATS_ONLY),
            liveWallpaperPresetId = prefs[Keys.LIVE_WALLPAPER_ID] ?: 0,
            backgroundVideoPath = prefs[Keys.BG_VIDEO_PATH].orEmpty(),
            perChatBackgrounds = parseChatStringMap(prefs[Keys.PER_CHAT_BG].orEmpty()),
            animatedBubbleThemes = prefs[Keys.ANIMATED_BUBBLE_THEMES] ?: false,
            perChatAccentEnabled = prefs[Keys.PER_CHAT_ACCENT_ENABLED] ?: true,
            sendButtonStyle = runCatching {
                ZixSendButtonStyle.valueOf(prefs[Keys.SEND_BUTTON_STYLE] ?: ZixSendButtonStyle.CLASSIC.name)
            }.getOrDefault(ZixSendButtonStyle.CLASSIC),
            stickerQuickSwitchEnabled = prefs[Keys.STICKER_QUICK_SWITCH] ?: true,
            perChatBackgroundEnabled = prefs[Keys.PER_CHAT_BG_ENABLED] ?: true,
            compactBubbleDensity = prefs[Keys.COMPACT_BUBBLE_DENSITY] ?: false,
            reportingConsentPrompted = prefs[Keys.REPORTING_PROMPTED] ?: false,
            reportingConsentEnabled = prefs[Keys.REPORTING_ENABLED] ?: false,
            reportingEmail = prefs[Keys.REPORTING_EMAIL].orEmpty(),
            dismissedAnnouncementIds = parseIdSet(prefs[Keys.DISMISSED_ANNOUNCEMENTS].orEmpty()),
            dismissedAlertIds = parseIdSet(prefs[Keys.DISMISSED_ALERTS].orEmpty()),
            firstLaunchIntroShown = prefs[Keys.FIRST_LAUNCH_INTRO_SHOWN] ?: false,
            glassIntensity = (prefs[Keys.GLASS_INTENSITY] ?: 1f).coerceIn(0f, 1.5f),
            glassRefraction = (prefs[Keys.GLASS_REFRACTION] ?: 1f).coerceIn(0f, 1.5f),
            glassBlur = (prefs[Keys.GLASS_BLUR] ?: 1f).coerceIn(0f, 1.5f),
            glassRim = (prefs[Keys.GLASS_RIM] ?: 1f).coerceIn(0f, 1.5f),
            glassClear = prefs[Keys.GLASS_CLEAR] ?: false,
            glassPerformance = prefs[Keys.GLASS_PERFORMANCE] ?: false,
            ghostReadMode = prefs[Keys.GHOST_READ_MODE] ?: false,
            hiddenChatIds = parseChatIdSet(prefs[Keys.HIDDEN_CHAT_IDS].orEmpty()),
            lockedChatIds = parseChatIdSet(prefs[Keys.LOCKED_CHAT_IDS].orEmpty()),
            chat3dEnabled = prefs[Keys.CHAT_3D_ENABLED] ?: false
        )
    }

    suspend fun setFeatureEnabled(index: Int, enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.featureKey(index)] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.zixDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setWalletRegistered(registered: Boolean) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.WALLET_REGISTERED] = registered
            prefs[Keys.featureKey(ZixFeaturesCatalog.IDX_ZIX_WALLET)] = registered
        }
    }

    suspend fun setChatWallpaperId(id: Int) {
        context.zixDataStore.edit { it[Keys.CHAT_WALLPAPER_ID] = id }
    }

    suspend fun setChatFontScale(scale: Float) {
        context.zixDataStore.edit { it[Keys.CHAT_FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setInAppBrowser(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.IN_APP_BROWSER] = enabled }
    }

    suspend fun setSendByEnter(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.SEND_BY_ENTER] = enabled }
    }

    suspend fun setNotificationPrefs(sounds: Boolean, vibration: Boolean, previews: Boolean) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.IN_APP_SOUNDS] = sounds
            prefs[Keys.IN_APP_VIBRATION] = vibration
            prefs[Keys.IN_APP_PREVIEWS] = previews
        }
    }

    suspend fun setStorageMediaPrefs(autoPlayGifs: Boolean, autoPlayVideos: Boolean, dataSaver: Boolean) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.AUTO_PLAY_GIFS] = autoPlayGifs
            prefs[Keys.AUTO_PLAY_VIDEOS] = autoPlayVideos
            prefs[Keys.DATA_SAVER] = dataSaver
        }
    }

    suspend fun setPowerSavingMode(enabled: Boolean) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.POWER_SAVING] = enabled
            if (enabled) {
                prefs[Keys.ANIMATIONS_ENABLED] = false
                prefs[Keys.featureKey(ZixFeaturesCatalog.IDX_SNOW)] = false
                prefs[Keys.AUTO_PLAY_GIFS] = false
                prefs[Keys.AUTO_PLAY_VIDEOS] = false
            } else {
                prefs[Keys.ANIMATIONS_ENABLED] = true
            }
        }
    }

    suspend fun migrateLegacyPlaintextPinIfNeeded() {
        val current = context.zixDataStore.data.first()
        val legacy = current[Keys.LEGACY_PASSCODE_PIN].orEmpty()
        if (legacy.isNotBlank()) {
            context.zixDataStore.edit { prefs ->
                val pin4 = legacy.filter { it.isDigit() }.take(4)
                if (pin4.length == 4 && prefs[Keys.PIN_HASH_B64].isNullOrBlank()) {
                    val rec = AppLockManager.hashPin(pin4)
                    prefs[Keys.PIN_SALT_B64] = rec.saltBase64
                    prefs[Keys.PIN_HASH_B64] = rec.hashBase64
                }
                prefs.remove(Keys.LEGACY_PASSCODE_PIN)
            }
        }
    }

    suspend fun setHashedPin(saltBase64: String, hashBase64: String) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT_B64] = saltBase64
            prefs[Keys.PIN_HASH_B64] = hashBase64
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
            prefs.remove(Keys.LEGACY_PASSCODE_PIN)
        }
    }

    suspend fun clearPasscodePin() {
        context.zixDataStore.edit { prefs ->
            prefs.remove(Keys.PIN_SALT_B64)
            prefs.remove(Keys.PIN_HASH_B64)
            prefs.remove(Keys.LEGACY_PASSCODE_PIN)
            prefs[Keys.BIOMETRIC_LOCK_ENABLED] = false
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    suspend fun setLockTimeoutSec(seconds: Int) {
        context.zixDataStore.edit { it[Keys.LOCK_TIMEOUT_SEC] = seconds.coerceAtLeast(0) }
    }

    suspend fun setHideInRecents(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.HIDE_IN_RECENTS] = enabled }
    }

    suspend fun recordPinAttemptResult(failedAttempts: Int, lockoutUntilMs: Long) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.PIN_FAILED_ATTEMPTS] = failedAttempts
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = lockoutUntilMs
        }
    }

    suspend fun setSelectedLanguageId(langId: String) {
        context.zixDataStore.edit { it[Keys.SELECTED_LANG] = langId }
    }

    suspend fun setStreamVideos(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.STREAM_VIDEOS] = enabled }
    }

    suspend fun setCacheLimitMb(limitMb: Int) {
        context.zixDataStore.edit { it[Keys.CACHE_LIMIT_MB] = limitMb.coerceAtLeast(256) }
    }

    suspend fun setAutoTranslateForeign(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.AUTO_TRANSLATE_FOREIGN] = enabled }
    }

    suspend fun toggleDoNotTranslateLanguage(langCode: String) {
        val norm = langCode.trim().lowercase()
        if (norm.isEmpty()) return
        context.zixDataStore.edit { prefs ->
            val current = prefs[Keys.DO_NOT_TRANSLATE_LANGS]
                ?.split(",")
                ?.map { it.trim().lowercase() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (current.contains(norm)) current.remove(norm) else current.add(norm)
            prefs[Keys.DO_NOT_TRANSLATE_LANGS] = current.sorted().joinToString(",")
        }
    }

    suspend fun setChatAutoTranslateOverride(chatId: Long, enabled: Boolean?) {
        context.zixDataStore.edit { prefs ->
            val map = parseChatBooleanMap(prefs[Keys.AUTO_TRANSLATE_PER_CHAT].orEmpty()).toMutableMap()
            if (enabled == null) map.remove(chatId) else map[chatId] = enabled
            prefs[Keys.AUTO_TRANSLATE_PER_CHAT] = serializeChatBooleanMap(map)
        }
    }

    suspend fun setCustomWallpaperPath(path: String) {
        context.zixDataStore.edit { it[Keys.CUSTOM_WALLPAPER_PATH] = path }
    }

    suspend fun setChatThemeColor(chatId: Long, colorIndex: Int?) {
        context.zixDataStore.edit { prefs ->
            val map = parseChatIntMap(prefs[Keys.CHAT_THEME_COLORS].orEmpty()).toMutableMap()
            if (colorIndex == null || colorIndex <= 0) map.remove(chatId) else map[chatId] = colorIndex
            prefs[Keys.CHAT_THEME_COLORS] = map.entries.joinToString(",") { "${it.key}:${it.value}" }
        }
    }

    suspend fun setBackgroundType(type: ZixBackgroundType) {
        context.zixDataStore.edit { it[Keys.BG_TYPE] = type.name }
    }

    suspend fun setBackgroundScope(scope: ZixBackgroundScope) {
        context.zixDataStore.edit { it[Keys.BG_SCOPE] = scope.name }
    }

    suspend fun setLiveWallpaperPresetId(presetId: Int) {
        context.zixDataStore.edit {
            it[Keys.LIVE_WALLPAPER_ID] = presetId.coerceIn(0, 3)
            it[Keys.BG_TYPE] = ZixBackgroundType.LIVE_ANIMATED.name
        }
    }

    suspend fun setBackgroundVideoPath(path: String) {
        context.zixDataStore.edit {
            it[Keys.BG_VIDEO_PATH] = path
            it[Keys.BG_TYPE] = if (path.isNotBlank()) ZixBackgroundType.VIDEO.name else ZixBackgroundType.NONE.name
        }
    }

    suspend fun setPerChatBackground(chatId: Long, pathOrPreset: String?) {
        context.zixDataStore.edit { prefs ->
            val map = parseChatStringMap(prefs[Keys.PER_CHAT_BG].orEmpty()).toMutableMap()
            if (pathOrPreset.isNullOrBlank()) map.remove(chatId) else map[chatId] = pathOrPreset
            prefs[Keys.PER_CHAT_BG] = map.entries.joinToString("\n") { "${it.key}=${it.value}" }
        }
    }

    suspend fun setAnimatedBubbleThemes(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.ANIMATED_BUBBLE_THEMES] = enabled }
    }

    suspend fun setPerChatAccentEnabled(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.PER_CHAT_ACCENT_ENABLED] = enabled }
    }

    suspend fun setSendButtonStyle(style: ZixSendButtonStyle) {
        context.zixDataStore.edit { it[Keys.SEND_BUTTON_STYLE] = style.name }
    }

    suspend fun setStickerQuickSwitchEnabled(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.STICKER_QUICK_SWITCH] = enabled }
    }

    suspend fun setPerChatBackgroundEnabled(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.PER_CHAT_BG_ENABLED] = enabled }
    }

    suspend fun setCompactBubbleDensity(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.COMPACT_BUBBLE_DENSITY] = enabled }
    }

    suspend fun setReportingConsent(prompted: Boolean, enabled: Boolean, email: String? = null) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.REPORTING_PROMPTED] = prompted
            prefs[Keys.REPORTING_ENABLED] = enabled
            if (email != null) {
                prefs[Keys.REPORTING_EMAIL] = email.trim().take(160)
            }
        }
    }

    suspend fun setReportingEmail(email: String) {
        context.zixDataStore.edit { it[Keys.REPORTING_EMAIL] = email.trim().take(160) }
    }

    suspend fun markAnnouncementDismissed(id: String) {
        if (id.isBlank()) return
        context.zixDataStore.edit { prefs ->
            val set = parseIdSet(prefs[Keys.DISMISSED_ANNOUNCEMENTS].orEmpty()).toMutableSet()
            set.add(id)
            prefs[Keys.DISMISSED_ANNOUNCEMENTS] = set.joinToString(",")
        }
    }

    suspend fun markAlertDismissed(id: String) {
        if (id.isBlank()) return
        context.zixDataStore.edit { prefs ->
            val set = parseIdSet(prefs[Keys.DISMISSED_ALERTS].orEmpty()).toMutableSet()
            set.add(id)
            prefs[Keys.DISMISSED_ALERTS] = set.joinToString(",")
        }
    }

    suspend fun markFirstLaunchIntroShown() {
        context.zixDataStore.edit { it[Keys.FIRST_LAUNCH_INTRO_SHOWN] = true }
    }

    suspend fun setGlassIntensity(value: Float) {
        context.zixDataStore.edit { it[Keys.GLASS_INTENSITY] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setGlassRefraction(value: Float) {
        context.zixDataStore.edit { it[Keys.GLASS_REFRACTION] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setGlassBlur(value: Float) {
        context.zixDataStore.edit { it[Keys.GLASS_BLUR] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setGlassRim(value: Float) {
        context.zixDataStore.edit { it[Keys.GLASS_RIM] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setGlassClear(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.GLASS_CLEAR] = enabled }
    }

    suspend fun setGlassPerformance(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.GLASS_PERFORMANCE] = enabled }
    }

    /** All glass tuning in one write (Glass Lab reset / presets). */
    suspend fun setGlassSettings(
        intensity: Float,
        refraction: Float,
        blur: Float,
        rim: Float,
        clear: Boolean,
        performance: Boolean
    ) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.GLASS_INTENSITY] = intensity.coerceIn(0f, 1.5f)
            prefs[Keys.GLASS_REFRACTION] = refraction.coerceIn(0f, 1.5f)
            prefs[Keys.GLASS_BLUR] = blur.coerceIn(0f, 1.5f)
            prefs[Keys.GLASS_RIM] = rim.coerceIn(0f, 1.5f)
            prefs[Keys.GLASS_CLEAR] = clear
            prefs[Keys.GLASS_PERFORMANCE] = performance
        }
    }

    // --- Privacy: ghost read + hidden chats (triplet 1) ---

    suspend fun setGhostReadMode(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.GHOST_READ_MODE] = enabled }
    }

    suspend fun setHiddenChatIds(chatIds: Set<Long>) {
        context.zixDataStore.edit { prefs ->
            prefs[Keys.HIDDEN_CHAT_IDS] =
                chatIds.filter { it != 0L }.sorted().joinToString(",")
        }
    }

    /** Hide ([hidden] = true) or unhide a single chat. Idempotent. */
    suspend fun setChatHidden(chatId: Long, hidden: Boolean) {
        if (chatId == 0L) return
        context.zixDataStore.edit { prefs ->
            val set = parseChatIdSet(prefs[Keys.HIDDEN_CHAT_IDS].orEmpty()).toMutableSet()
            if (hidden) set.add(chatId) else set.remove(chatId)
            prefs[Keys.HIDDEN_CHAT_IDS] = set.sorted().joinToString(",")
        }
    }

    suspend fun setChat3dEnabled(enabled: Boolean) {
        context.zixDataStore.edit { it[Keys.CHAT_3D_ENABLED] = enabled }
    }

    suspend fun setChatLocked(chatId: Long, locked: Boolean) {
        if (chatId == 0L) return
        context.zixDataStore.edit { prefs ->
            val set = parseChatIdSet(prefs[Keys.LOCKED_CHAT_IDS].orEmpty()).toMutableSet()
            if (locked) set.add(chatId) else set.remove(chatId)
            prefs[Keys.LOCKED_CHAT_IDS] = set.sorted().joinToString(",")
        }
    }

    suspend fun toggleChatHidden(chatId: Long) {
        if (chatId == 0L) return
        context.zixDataStore.edit { prefs ->
            val set = parseChatIdSet(prefs[Keys.HIDDEN_CHAT_IDS].orEmpty()).toMutableSet()
            if (!set.add(chatId)) set.remove(chatId)
            prefs[Keys.HIDDEN_CHAT_IDS] = set.sorted().joinToString(",")
        }
    }

    suspend fun clearHiddenChats() {
        context.zixDataStore.edit { it.remove(Keys.HIDDEN_CHAT_IDS) }
    }

    private fun parseChatIdSet(raw: String): Set<Long> =
        raw.split(",").mapNotNull { it.trim().toLongOrNull() }
            .filter { it != 0L }.toSet()

    private fun parseIdSet(raw: String): Set<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    private fun parseChatStringMap(raw: String): Map<Long, String> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<Long, String>()
        raw.split("\n").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0) {
                val id = entry.substring(0, idx).toLongOrNull()
                val v = entry.substring(idx + 1).trim()
                if (id != null && v.isNotEmpty()) out[id] = v
            }
        }
        return out
    }

    private fun parseChatIntMap(raw: String): Map<Long, Int> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<Long, Int>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = parts[0].toLongOrNull()
                val v = parts[1].toIntOrNull()
                if (id != null && v != null) out[id] = v
            }
        }
        return out
    }

    private fun parseChatBooleanMap(raw: String): Map<Long, Boolean> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<Long, Boolean>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = parts[0].toLongOrNull()
                val v = parts[1].toBooleanStrictOrNull()
                if (id != null && v != null) out[id] = v
            }
        }
        return out
    }

    private fun serializeChatBooleanMap(map: Map<Long, Boolean>): String {
        return map.entries.joinToString(",") { "${it.key}:${it.value}" }
    }

    // 6.2 backup/restore: export every preference except secrets
    // (PIN salt/hash, legacy PIN, reporting email) as typed JSON.
    suspend fun exportBackupJson(): String {
        val prefs = context.zixDataStore.data.first()
        val excluded = setOf(
            Keys.PIN_SALT_B64.name, Keys.PIN_HASH_B64.name,
            Keys.LEGACY_PASSCODE_PIN.name, Keys.REPORTING_EMAIL.name
        )
        val values = org.json.JSONObject()
        prefs.asMap().forEach { (key, value) ->
            if (key.name in excluded) return@forEach
            val entry = org.json.JSONObject()
            when (value) {
                is Boolean -> entry.put("t", "b").put("v", value)
                is Int -> entry.put("t", "i").put("v", value)
                is Long -> entry.put("t", "l").put("v", value)
                is Float -> entry.put("t", "f").put("v", value.toDouble())
                is String -> entry.put("t", "s").put("v", value)
                else -> return@forEach
            }
            values.put(key.name, entry)
        }
        return org.json.JSONObject()
            .put("app", "2ixgram-backup")
            .put("version", 1)
            .put("values", values)
            .toString(2)
    }

    /** Returns number of restored settings, or -1 for a bad file. */
    suspend fun importBackupJson(raw: String): Int {
        val root = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: return -1
        if (root.optString("app") != "2ixgram-backup") return -1
        val values = root.optJSONObject("values") ?: return -1
        var count = 0
        context.zixDataStore.edit { prefs ->
            val names = values.keys()
            while (names.hasNext()) {
                val name = names.next()
                if (name in setOf(
                        Keys.PIN_SALT_B64.name, Keys.PIN_HASH_B64.name,
                        Keys.LEGACY_PASSCODE_PIN.name
                    )
                ) continue
                val entry = values.optJSONObject(name) ?: continue
                when (entry.optString("t")) {
                    "b" -> prefs[booleanPreferencesKey(name)] = entry.optBoolean("v")
                    "i" -> prefs[intPreferencesKey(name)] = entry.optInt("v")
                    "l" -> prefs[longPreferencesKey(name)] = entry.optLong("v")
                    "f" -> prefs[floatPreferencesKey(name)] = entry.optDouble("v").toFloat()
                    "s" -> prefs[stringPreferencesKey(name)] = entry.optString("v")
                    else -> continue
                }
                count++
            }
        }
        return count
    }
}
