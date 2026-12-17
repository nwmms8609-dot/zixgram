package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.tdlib.GlobalSearchMessageUi
import com.example.data.tdlib.ProfileUi
import com.example.ui.ChatListFilter
import com.example.ui.ZixScreen
import com.example.ui.ZixViewModel
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZixTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ZixStabilityAndFeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `zixViewModel initializes uiState before init coroutines without NPE and preserves forum backstack`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = ZixViewModel(app)
        val initialState = vm.uiState.value
        assertNotNull(initialState)

        composeRule.setContent {
            // Keep a Compose frame loop active while DataStore (Dispatchers.IO) emits initial prefs
            androidx.compose.runtime.LaunchedEffect(vm) {
                vm.uiState.collect { }
            }
        }

        vm.openForumTopic(chatId = 999L, topic = null)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            val s = vm.uiState.value.currentScreen
            s is ZixScreen.ChatDetail && s.fromForumTopics
        }

        vm.openChatInfo(chatId = 999L)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            val s = vm.uiState.value.currentScreen
            s is ZixScreen.ChatInfo && s.fromForumTopics
        }

        vm.closeChatInfo(chatId = 999L)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            val s = vm.uiState.value.currentScreen
            s is ZixScreen.ChatDetail && s.fromForumTopics
        }
    }

    @Test
    fun `settingsScreen exposes quick theme mode chips and saved messages row`() {
        var selectedTheme: ThemeMode? = null
        var openedSavedMessages = false

        composeRule.setContent {
            ZixTheme {
                SettingsScreen(
                    profile = ProfileUi(userId = 42L, fullName = "ישראל ישראלי", phone = "+972501234567"),
                    glassEnabled = true,
                    onOpenSection = {},
                    onOpenProfile = {},
                    onOpenFeatures = {},
                    onOpenQr = {},
                    onLogOutClick = {},
                    onBackToChats = {},
                    themeMode = ThemeMode.SYSTEM,
                    onSelectThemeMode = { selectedTheme = it },
                    onOpenSavedMessages = { openedSavedMessages = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_theme_dark").assertIsDisplayed().performClick()
        assertEquals(ThemeMode.DARK, selectedTheme)

        composeRule.onNodeWithTag("settings_theme_light").assertIsDisplayed().performClick()
        assertEquals(ThemeMode.LIGHT, selectedTheme)

        composeRule.onNodeWithTag("setting_saved_messages").assertIsDisplayed().performClick()
        assertTrue(openedSavedMessages)
    }

    @Test
    fun `chatsScreen global message result click passes exact chatId and messageId`() {
        var clickedPair: Pair<Long, Long>? = null

        composeRule.setContent {
            ZixTheme {
                ChatsScreen(
                    chats = emptyList(),
                    archivedCount = 0,
                    chatFolders = emptyList(),
                    selectedFilter = ChatListFilter.All,
                    searchQuery = "פרויקט",
                    globalChatResults = emptyList(),
                    globalMessageResults = listOf(
                        GlobalSearchMessageUi(
                            chatId = 1234L,
                            messageId = 56789L,
                            chatTitle = "קבוצת עבודה",
                            preview = "סיכום פרויקט חדש",
                            formattedTime = "14:20"
                        )
                    ),
                    isLoading = false,
                    isSearching = false,
                    glassEnabled = true,
                    onSearchChange = {},
                    onSelectFilter = {},
                    onChatClick = {},
                    onPinChat = {},
                    onMuteChat = {},
                    onToggleReadChat = {},
                    onArchiveChat = {},
                    onAddChatToFolder = { _, _ -> },
                    onDeleteChat = { _, _ -> },
                    onQrClick = {},
                    onLoadMore = {},
                    onToggleTheme = {},
                    onLogOutClick = {},
                    onGlobalMessageClick = { cid, mid -> clickedPair = cid to mid }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("סיכום פרויקט חדש").assertIsDisplayed().performClick()
        assertEquals(1234L to 56789L, clickedPair)
    }
}
