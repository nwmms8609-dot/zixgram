package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.data.ai.ZixStopWords
import com.example.data.firebase.ZixAiBotProfile
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassDialog
import com.example.data.ai.zixAiRemoteReply
import com.example.data.ai.zixDictionaryTranslate
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ZixAnim
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixAccentBlueBright
import com.example.ui.theme.ZixAccentBlueDeep
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Zix AI — assistant chat connected to free, keyless AI models over the
// network (see zixRemoteReply below). No API key is stored in the app.
// If every free provider fails or returns an empty answer, the small
// Hebrew keyword engine at the bottom of this file answers locally
// (summarize / translate / writing templates / jokes / time / calculator).

private data class ZixAiMessage(
    val id: Int,
    val fromUser: Boolean,
    val text: String,
    val time: String
)

private val ZixQuickChips = listOf(
    "סכם צ'אט",
    "תרגם צ'אט",
    "סכם לי",
    "תרגם",
    "עזור לכתוב",
    "שאל שאלה",
    "רעיון לפוסט",
    "בדיחת היום"
)

// Whole-chat summarize / translate are started from inside a chat, not
// from here: tapping these chips (or typing the exact words) explains
// where the action lives instead of sending a meaningless request to
// the model. The chat screen's menu items must use these exact labels.
private val ZixChatActionExplanations = mapOf(
    "סכם צ'אט" to
        "כדי לסכם צ'אט שלם 📝\n\n" +
        "1. פתחו את הצ'אט שרוצים לסכם\n" +
        "2. פתחו את תפריט הצ'אט (⋮ למעלה)\n" +
        "3. בחרו \"סכם צ'אט\"\n\n" +
        "Zix AI יקרא את ההודעות האחרונות בצ'אט ויחזיר סיכום בעברית: " +
        "נושאים עיקריים, החלטות, משימות ושאלות פתוחות.\n" +
        "אם אין רשת או שהשירות החינמי עמוס, יוצג סיכום מקומי בסיסי — וייאמר זאת במפורש.",
    "תרגם צ'אט" to
        "כדי לתרגם צ'אט שלם לעברית 🌐\n\n" +
        "1. פתחו את הצ'אט שרוצים לתרגם\n" +
        "2. פתחו את תפריט הצ'אט (⋮ למעלה)\n" +
        "3. בחרו \"תרגם צ'אט\"\n\n" +
        "Zix AI יתרגם את ההודעות האחרונות לעברית, עם שמות השולחים ובאותו סדר.\n" +
        "אם אין רשת או שהשירות החינמי עמוס, יוצג תרגום מילוני מקומי בסיסי — וייאמר זאת במפורש."
)

// Messages survive rotation / process recreation as plain strings:
// "U|HH:mm|text" for the user, "B|HH:mm|text" for the bot. The first two
// fields have a fixed width, so the text itself may contain any character.
// Saved-state cap: an unbounded history can blow the saved-state
// bundle (TransactionTooLargeException) after a long conversation.
// Keep the greeting plus the most recent messages, and trim any
// single huge message in the saved copy.
private const val ZIX_AI_MAX_SAVED_MESSAGES = 100
private const val ZIX_AI_MAX_SAVED_MESSAGE_CHARS = 8_000

private fun zixCapSavedMessages(messages: List<String>): List<String> {
    val capped = if (messages.size <= ZIX_AI_MAX_SAVED_MESSAGES) {
        messages
    } else {
        listOf(messages.first()) + messages.takeLast(ZIX_AI_MAX_SAVED_MESSAGES - 1)
    }
    return capped.map { it.take(ZIX_AI_MAX_SAVED_MESSAGE_CHARS) }
}

private val ZixMessagesSaver = listSaver<List<String>, String>(
    save = { zixCapSavedMessages(it) },
    restore = { zixCapSavedMessages(it) }
)

private fun zixEncodeMessage(fromUser: Boolean, time: String, text: String): String =
    (if (fromUser) "U" else "B") + "|" + time + "|" + text

private fun zixDecodeMessage(id: Int, encoded: String): ZixAiMessage {
    if (encoded.length < 8) return ZixAiMessage(id, false, encoded, "")
    return ZixAiMessage(
        id = id,
        fromUser = encoded[0] == 'U',
        time = encoded.substring(2, 7),
        text = encoded.substring(8)
    )
}

private fun zixNowTime(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

private fun zixGreetingText(): String =
    "היי! אני Zix, העוזר החכם של 2ixgram 👋\n\n" +
        "אני מחובר עכשיו למודל AI חינמי אמיתי, אז אפשר לשאול אותי הכול:\n" +
        "• שאלות כלליות והסברים בכל נושא\n" +
        "• סיכום טקסטים ותרגום בין שפות\n" +
        "• סיכום ותרגום של צ'אט שלם — מתפריט הצ'אט עצמו (⋮)\n" +
        "• ניסוח הודעות, ברכות, שירים ורעיונות לפוסטים\n" +
        "• בדיחות, חידות, חישובים ועזרה בלימודים\n\n" +
        "בחרו צ'יפ למטה או כתבו לי מה שבא לכם 🙂\n" +
        "(אם אין רשת או שהשירות החינמי עמוס, אענה בינתיים במצב מקומי.)"

// ---------------------------------------------------------------------------
// Free AI over the network — no API key anywhere in the app.
//
// The chain tries each free provider in turn and uses the first real
// answer: Pollinations' OpenAI-compatible endpoint, then its classic
// endpoint (same host, plain-text or JSON answer), then OVHcloud's
// anonymous AI Endpoints. Keyless tiers are rate-limited per network
// (Pollinations classic allows roughly one reply every 45 seconds, OVH
// about two requests a minute per model), so a busy provider fails fast
// with an HTTP error and the next one gets its turn. If all of them fail
// or answer empty, send() falls back to the local engine below.
// ---------------------------------------------------------------------------

private val ZixSystemPrompt =
    "אתה Zix, העוזר החכם של אפליקציית 2ixgram. " +
        "ענה בעברית, בצורה ידידותית, ברורה וקצרה יחסית, אלא אם המשתמש כתב בשפה אחרת או ביקש תשובה ארוכה. " +
        "כתוב טקסט רגיל שמתאים לצ'אט בטלפון: בלי טבלאות ובלי עיצוב Markdown כבד, אימוג'י אחד מדי פעם זה בסדר. " +
        "אם המשתמש לוחץ על אפשרות מהירה כמו \"סכם לי\", \"תרגם\" או \"עזור לכתוב\" בלי פרטים, " +
        "בקש ממנו בקצרה את הטקסט או הנושא. " +
        "אם המשתמש מבקש לסכם או לתרגם צ'אט שלם, הסבר שפותחים את הצ'אט הרצוי ובוחרים \"סכם צ'אט\" או \"תרגם צ'אט\" מתפריט הצ'אט (⋮). " +
        "אם אתה לא יודע משהו או שזה דורש מידע עדכני מהרשת, אמור את זה בכנות במקום להמציא."

// The provider chain itself lives in data/ai/ZixAiProviders.kt and is
// shared with ZixAiEngine (whole-chat summarize / translate).
private fun zixRemoteReply(
    history: List<ZixAiMessage>,
    personality: String = ""
): String? =
    zixAiRemoteReply(
        systemPrompt = if (personality.isBlank()) {
            ZixSystemPrompt
        } else {
            ZixSystemPrompt + "\nאישיות שהמנהל הגדיר לך: " + personality
        },
        turns = history.map { message ->
            (if (message.fromUser) "user" else "assistant") to message.text
        }
    )

@Composable
fun ZixAiChatScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    botProfile: ZixAiBotProfile = ZixAiBotProfile()
) {
    val c = LocalZixColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var encodedMessages by rememberSaveable(stateSaver = ZixMessagesSaver) {
        mutableStateOf(listOf(zixEncodeMessage(false, zixNowTime(), zixGreetingText())))
    }
    var draft by rememberSaveable { mutableStateOf("") }
    var showBotProfile by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var rotation by rememberSaveable { mutableIntStateOf(0) }
    var pendingReplies by remember { mutableIntStateOf(0) }
    val isTyping = pendingReplies > 0

    val messages = remember(encodedMessages) {
        encodedMessages.mapIndexed { index, encoded -> zixDecodeMessage(index, encoded) }
    }
    // Messages that already existed when the screen opened (e.g. after a
    // rotation) appear instantly; only new ones animate in.
    val initialCount = remember { encodedMessages.size }

    fun send(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val chatActionExplanation = ZixChatActionExplanations[text]
        if (chatActionExplanation != null) {
            encodedMessages = zixCapSavedMessages(
                encodedMessages +
                    zixEncodeMessage(true, zixNowTime(), text) +
                    zixEncodeMessage(false, zixNowTime(), chatActionExplanation)
            )
            return
        }
        val rotationSnapshot = rotation
        rotation += 1
        val updated = zixCapSavedMessages(
            encodedMessages + zixEncodeMessage(true, zixNowTime(), text)
        )
        encodedMessages = updated
        // The model gets the system prompt plus the last 12 messages of
        // the conversation, without the opening greeting.
        val history = updated.drop(1).takeLast(12)
            .mapIndexed { index, encoded -> zixDecodeMessage(index, encoded) }
        pendingReplies += 1
        // rememberCoroutineScope is cancelled when the screen leaves
        // composition (and clearChat cancels its children), so a pending
        // reply can never leak or crash. The typing bubble stays up for
        // the real network wait.
        scope.launch {
            try {
                val reply = withContext(Dispatchers.IO) { zixRemoteReply(history, botProfile.personality) }
                    ?: zixLocalReply(text, rotationSnapshot)
                encodedMessages = zixCapSavedMessages(
                    encodedMessages + zixEncodeMessage(false, zixNowTime(), reply)
                )
            } finally {
                pendingReplies = (pendingReplies - 1).coerceAtLeast(0)
            }
        }
    }

    fun submitDraft() {
        val text = draft
        draft = ""
        send(text)
    }

    fun clearChat() {
        scope.coroutineContext.cancelChildren()
        pendingReplies = 0
        encodedMessages = listOf(zixEncodeMessage(false, zixNowTime(), zixGreetingText()))
    }

    val totalItems = messages.size + if (isTyping) 1 else 0
    LaunchedEffect(totalItems) {
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    // System back / navigation gesture returns to the chat list
    // instead of leaving the app (Noam, 5.6).
    BackHandler { onBack() }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(c.bg, c.acs.copy(alpha = 0.35f), c.bg)
                    )
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Floating rounded glass header.
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "חזרה",
                            onClick = onBack
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showBotProfile = true }
                                .testTag("zix_ai_profile_button")
                        ) {
                            ZixAiAvatar(sizeDp = 40)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showBotProfile = true }
                        ) {
                            Text(
                                text = botProfile.name.ifBlank { "Zix AI" },
                                color = c.ink,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isTyping) "מקליד..." else "עוזר חכם • מחובר",
                                color = if (isTyping) c.ac else c.mut,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.acs)
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3DAE5A))
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "AI חינמי",
                                color = c.ac,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        GlassCircleButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "נקה שיחה",
                            onClick = { clearChat() }
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = messages,
                        key = { _, message -> "zix_ai_msg_" + message.id },
                        contentType = { _, message -> if (message.fromUser) "user" else "bot" }
                    ) { _, message ->
                        ZixAiBubble(
                            message = message,
                            animateIn = message.id >= initialCount
                        )
                    }
                    if (isTyping) {
                        item(key = "zix_ai_typing", contentType = "typing") {
                            ZixAiTypingBubble()
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .navigationBarsPadding()
                ) {
                    // Quick-action chips above the composer.
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ZixQuickChips, key = { it }) { chip ->
                            val isChatAction = chip in ZixChatActionExplanations
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isChatAction) c.ac else c.acs)
                                    .border(1.dp, c.ac.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                    .clickable { send(chip) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = chip,
                                    color = if (isChatAction) Color.White else c.ac,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Disclosure before sending: the text goes to an
                    // external AI provider, not only on-device.
                    Text(
                        text = "ההודעות נשלחות לספק AI חיצוני (Gemini של Google, ובגיבוי OVH / LLM7 / Kilo / Pollinations)",
                        color = c.mut,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Pill composer + round send button.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        LiquidGlassSurface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(26.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (draft.isEmpty()) {
                                    Text(
                                        text = "הודעה ל-Zix AI...",
                                        color = c.mut,
                                        fontSize = 15.5.sp,
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        color = c.ink,
                                        fontSize = 15.5.sp,
                                        lineHeight = 21.sp
                                    ),
                                    cursorBrush = SolidColor(c.ac),
                                    maxLines = 4,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { submitDraft() })
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        val canSend = draft.isNotBlank()
                        val sendInteraction = remember { MutableInteractionSource() }
                        val sendPressed by sendInteraction.collectIsPressedAsState()
                        val sendScale by animateFloatAsState(
                            targetValue = if (sendPressed) 0.88f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.6f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "zixSendScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = sendScale
                                    scaleY = sendScale
                                }
                                .clip(CircleShape)
                                .background(
                                    if (canSend) {
                                        Brush.linearGradient(
                                            listOf(ZixAccentBlueBright, ZixAccentBlueDeep)
                                        )
                                    } else {
                                        Brush.linearGradient(listOf(c.card, c.card))
                                    }
                                )
                                .border(1.dp, c.line, CircleShape)
                                .clickable(
                                    interactionSource = sendInteraction,
                                    indication = null,
                                    enabled = canSend
                                ) { submitDraft() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "שלח",
                                tint = if (canSend) Color.White else c.mut,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    if (showBotProfile) {
        ZixGlassDialog(onDismiss = { showBotProfile = false }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZixAiAvatar(sizeDp = 72)
                Text(
                    text = botProfile.name.ifBlank { "Zix AI" },
                    color = c.ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (botProfile.bio.isNotBlank()) {
                    Text(
                        text = botProfile.bio,
                        color = c.mut,
                        fontSize = 14.sp
                    )
                }
                if (botProfile.buttonLabel.isNotBlank() && botProfile.buttonUrl.isNotBlank()) {
                    ZixGlassButton(
                        text = botProfile.buttonLabel,
                        onClick = {
                            val url = botProfile.buttonUrl.trim()
                            val full = if (url.startsWith("http://") || url.startsWith("https://")) {
                                url
                            } else {
                                "https://$url"
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(full)))
                            }
                        },
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("zix_ai_profile_link_button")
                    )
                }
                ZixGlassButton(
                    text = "סגור",
                    onClick = { showBotProfile = false },
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ZixAiAvatar(sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(ZixAccentBlueBright, ZixAccentBlueDeep))
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "Zix AI",
            tint = Color.White,
            modifier = Modifier.size((sizeDp * 0.55f).dp)
        )
    }
}

@Composable
private fun ZixAiBubble(message: ZixAiMessage, animateIn: Boolean) {
    val c = LocalZixColors.current
    var visible by remember(message.id) { mutableStateOf(!animateIn) }
    LaunchedEffect(message.id) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = ZixAnim.messageEnter(true)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (!message.fromUser) {
                ZixAiAvatar(sizeDp = 28)
                Spacer(modifier = Modifier.width(6.dp))
            }
            val bubbleShape = if (message.fromUser) {
                RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 6.dp
                )
            } else {
                RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 6.dp,
                    bottomEnd = 18.dp
                )
            }
            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .weight(1f, fill = false)
                    .clip(bubbleShape)
                    .background(
                        if (message.fromUser) {
                            Brush.linearGradient(listOf(c.ac, ZixAccentBlueDeep))
                        } else {
                            Brush.linearGradient(listOf(c.card, c.card))
                        }
                    )
                    .border(
                        1.dp,
                        if (message.fromUser) Color.Transparent else c.line,
                        bubbleShape
                    )
                    .padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Column {
                    Text(
                        text = message.text,
                        color = if (message.fromUser) Color.White else c.ink,
                        fontSize = 15.5.sp,
                        lineHeight = 21.sp
                    )
                    if (message.time.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = message.time,
                            color = if (message.fromUser) {
                                Color.White.copy(alpha = 0.75f)
                            } else {
                                c.mut
                            },
                            fontSize = 10.5.sp,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZixAiTypingBubble() {
    val c = LocalZixColors.current
    // The infinite transition only exists while this bubble is composed,
    // i.e. during the short wait before a reply — it is not always running.
    val transition = rememberInfiniteTransition(label = "zixTyping")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zixTypingProgress"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        ZixAiAvatar(sizeDp = 28)
        Spacer(modifier = Modifier.width(6.dp))
        Row(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 6.dp,
                        bottomEnd = 18.dp
                    )
                )
                .background(c.card)
                .border(
                    1.dp,
                    c.line,
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 6.dp,
                        bottomEnd = 18.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val phase = (progress + index * 0.18f) % 1f
                val lift = sin(phase * PI.toFloat() * 2f).coerceAtLeast(0f)
                Box(
                    modifier = Modifier
                        .offset(y = (-4f * lift).dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(c.mut)
                )
                if (index < 2) {
                    Spacer(modifier = Modifier.width(5.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Local reply engine (no network). Intent detection by Hebrew/English
// keywords; `rotation` cycles jokes / ideas / questions / fallback phrasing.
// ---------------------------------------------------------------------------

private fun zixLocalReply(rawInput: String, rotation: Int): String {
    val input = rawInput.trim()
    val lower = input.lowercase()
    fun has(vararg keys: String): Boolean = keys.any { lower.contains(it) }

    zixTryCalculate(input)?.let { return it }

    if (has("בדיח", "הצחק", "joke")) {
        val joke = ZixJokes[rotation % ZixJokes.size]
        return "😄 $joke\n\nרוצה עוד אחת? כתבו \"בדיחה\"."
    }

    if (has("סכם", "סיכום", "תקצר", "summar")) {
        return zixSummarize(input)
    }

    if (has("תרגם", "תרגום", "translate")) {
        return zixTranslate(input)
    }

    if (has("רעיון לפוסט", "רעיון", "מה לפרסם", "post idea")) {
        val idea = ZixPostIdeas[rotation % ZixPostIdeas.size]
        return "💡 רעיון לפוסט:\n$idea\n\nרוצה רעיון אחר? כתבו שוב \"רעיון לפוסט\"."
    }

    if (has("שאל שאלה", "שאלה מעניינת", "חידה", "טריוויה", "quiz")) {
        val (question, answer) = ZixQuestions[rotation % ZixQuestions.size]
        return "🤔 שאלה:\n$question\n\n.\n.\n.\n\nתשובה: $answer"
    }

    if (has("שיר אהבה", "כתוב שיר", "שיר קצר", "poem")) {
        return "🎵 הנה שיר קצר מקורי בשבילך:\n\n" +
            "בין כל ההודעות והמסכים,\n" +
            "מצאתי חיוך אחד שמאיר לי את הימים.\n" +
            "אם הלב הוא צ'אט שלא נסגר לעולם,\n" +
            "אתה ההודעה הראשונה בכל בוקר מחדש. 💙"
    }

    if (has("עזור לכתוב", "כתוב לי", "נסח", "ניסוח", "ברכה", "מכתב", "הודעה ל", "write")) {
        return zixWritingHelp(input)
    }

    if (has("מה השעה", "שעה עכשיו", "what time") || lower == "שעה") {
        return "🕐 השעה עכשיו ${zixNowTime()} (לפי שעון המכשיר)."
    }

    if (has("תאריך", "איזה יום", "מה היום", "what day", "date")) {
        val now = LocalDateTime.now()
        val dayNames = listOf("שני", "שלישי", "רביעי", "חמישי", "שישי", "שבת", "ראשון")
        val dayName = dayNames[(now.dayOfWeek.value - 1).coerceIn(0, 6)]
        val date = now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        return "📅 היום יום $dayName, $date."
    }

    if (has("מזג", "תחזית", "חדשות", "weather", "news")) {
        return "במצב המקומי אין לי חיבור לרשת, אז אני לא יכול לבדוק מזג אוויר או חדשות בזמן אמת 🌐\n" +
            "כשיגיע חיבור ה-AI המלא אוכל לענות גם על זה. בינתיים אני יכול לסכם, לתרגם, לנסח, לחשב ולספר בדיחה."
    }

    if (has("מי אתה", "מה אתה", "איך קוראים", "שמך", "בינה מלאכותית", "מחובר", "אינטרנט", "מקומי", "who are you")) {
        return "אני Zix, העוזר החכם של 2ixgram ✨\n\n" +
            "כרגע אני עובד במצב מקומי: כל התשובות נוצרות על המכשיר עצמו, בלי שרת ובלי מפתח AI. " +
            "לכן אני טוב בסיכום חילוצי, תרגום בסיסי, ניסוחים, חישובים, שעה/תאריך ובדיחות — " +
            "אבל עדיין לא מבין הכול כמו AI מלא. חיבור AI מלא יגיע בהמשך."
    }

    if (has("עזרה", "מה אתה יכול", "יכולות", "פקודות", "מה אפשר", "help")) {
        return "הנה מה שאני יודע לעשות במצב המקומי:\n\n" +
            "• סכם: <טקסט ארוך> — סיכום חילוצי קצר\n" +
            "• תרגם: hello my friend — תרגום מילוני בסיסי\n" +
            "• נסח: <נושא> — 3 ניסוחים להודעה או ברכה\n" +
            "• רעיון לפוסט / שאל שאלה / בדיחה\n" +
            "• כמה זה 12 * (3 + 4)? — מחשבון\n" +
            "• מה השעה? / מה התאריך?\n\n" +
            "אפשר גם פשוט ללחוץ על הצ'יפים שמעל שדה ההודעה."
    }

    if (has("שלום", "היי", "הלו", "בוקר טוב", "ערב טוב", "צהריים טובים", "hello", "hey") ||
        lower == "hi" || lower.startsWith("hi ")
    ) {
        val hour = LocalDateTime.now().hour
        val greeting = when {
            hour < 5 -> "לילה טוב"
            hour < 12 -> "בוקר טוב"
            hour < 17 -> "צהריים טובים"
            hour < 21 -> "ערב טוב"
            else -> "לילה טוב"
        }
        return "$greeting! 👋 אני Zix, העוזר המקומי של 2ixgram.\n" +
            "אפשר לבקש ממני לסכם, לתרגם, לנסח הודעה, לחשב, לתת רעיון לפוסט או לספר בדיחה. מה בא לך?"
    }

    if (has("תודה", "thanks", "thank you")) {
        return "בכיף! 😊 אם צריך עוד משהו — סיכום, תרגום, ניסוח או סתם בדיחה — אני כאן."
    }

    if (has("להתראות", "ביי", "לילה טוב", "bye")) {
        return "להתראות! 👋 היה כיף לדבר. אני כאן כשתחזור."
    }

    if (has("עצוב", "קשה לי", "עייף", "בודד", "לחוץ", "משעמם")) {
        return "שומע אותך 💙 ימים כאלה עוברים, גם אם עכשיו זה לא מרגיש ככה.\n" +
            "רוצה שאספר בדיחה להרים את המצב, אתן רעיון לפוסט, או אכתוב לך שיר קצר? פשוט כתבו: בדיחה / רעיון לפוסט / שיר אהבה."
    }

    if (has("אוהב אותך", "אהבה")) {
        return "💙 אהבה היא הדבר הכי יפה שיש. רוצה שאכתוב לך שיר אהבה קצר? כתבו: שיר אהבה."
    }

    val short = if (input.length > 60) input.take(60) + "..." else input
    return when (rotation % 3) {
        0 -> "קיבלתי: \"$short\"\n\n" +
            "במצב המקומי אני עדיין לא מבין הכול, אבל אני חזק בדברים האלה:\n" +
            "• סכם: <טקסט ארוך>\n" +
            "• תרגם: <מילה או ביטוי באנגלית>\n" +
            "• נסח: <נושא להודעה>\n" +
            "• כמה זה 45 + 17?\n" +
            "• בדיחה / רעיון לפוסט / שאל שאלה\n\n" +
            "נסו אחד מהם, או בחרו צ'יפ למטה."
        1 -> "הממ, על \"$short\" אין לי תשובה טובה במצב המקומי 🤔\n" +
            "אני רץ על המכשיר בלי רשת, וחיבור AI מלא יגיע בהמשך.\n" +
            "בינתיים אפשר לבקש: סיכום, תרגום, ניסוח, חישוב, שעה/תאריך, בדיחה או רעיון לפוסט."
        else -> "שאלה טובה! כרגע אני במצב מקומי ומוגבל, אז אין לי תשובה מלאה לזה.\n" +
            "מה כן אפשר עכשיו? כתבו \"עזרה\" לרשימת היכולות, או נסו צ'יפ מהיר למטה 👇"
    }
}

private fun zixPayload(input: String, vararg prefixes: String): String {
    val afterColon = input.substringAfter(':', "").trim()
    if (afterColon.isNotEmpty()) return afterColon
    var rest = input.trim()
    for (prefix in prefixes) {
        if (rest.startsWith(prefix)) {
            rest = rest.removePrefix(prefix).trim(' ', ':', '-', '–')
            break
        }
    }
    return if (rest == input.trim()) "" else rest
}

private fun zixSummarize(input: String): String {
    val payload = zixPayload(
        input,
        "סכם לי", "סכם", "סיכום של", "סיכום", "תקצר לי", "תקצר", "summarize", "summary"
    )
    if (payload.length < 60) {
        return "בשמחה! הדביקו טקסט ארוך אחרי נקודתיים ואסכם אותו כאן על המכשיר, למשל:\n\n" +
            "סכם: <הטקסט הארוך שלכם>\n\n" +
            "הסיכום המקומי הוא חילוצי: משפט פתיחה, משפט סיום ומילים מרכזיות."
    }
    val sentences = payload
        .split(Regex("[.!?\\n]+"))
        .map { it.trim() }
        .filter { it.length > 2 }
    val words = Regex("[\\u0590-\\u05FFa-zA-Z]{3,}")
        .findAll(payload.lowercase())
        .map { it.value }
        .filter { it !in ZixStopWords }
        .toList()
    val topWords = words
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(5)
        .map { it.key }
    val wordCount = payload.split(Regex("\\s+")).count { it.isNotBlank() }

    val lines = mutableListOf<String>()
    lines.add("📝 סיכום מקומי של הטקסט ($wordCount מילים, ${sentences.size} משפטים):")
    lines.add("")
    if (sentences.isNotEmpty()) {
        lines.add("• פתיחה: ${sentences.first()}")
        if (sentences.size > 1) {
            lines.add("• סיום: ${sentences.last()}")
        }
    }
    if (topWords.isNotEmpty()) {
        lines.add("• מילים מרכזיות: ${topWords.joinToString(", ")}")
    }
    lines.add("")
    lines.add("זה סיכום חילוצי פשוט שרץ על המכשיר — עם חיבור AI מלא בהמשך הסיכום יהיה חכם יותר.")
    return lines.joinToString("\n")
}

private fun zixTranslate(input: String): String {
    val payload = zixPayload(input, "תרגם לי", "תרגם", "תרגום של", "תרגום", "translate")
    if (payload.isEmpty()) {
        return "בשמחה! כתבו את מה לתרגם אחרי נקודתיים, למשל:\n\n" +
            "תרגם: hello my friend\n" +
            "תרגם: תודה רבה חבר\n\n" +
            "התרגום המקומי הוא מילוני ובסיסי (מילים נפוצות), בלי חיבור לרשת."
    }
    val toHebrew = payload.lowercase().any { it in 'a'..'z' }
    val result = zixDictionaryTranslate(payload, toHebrew)
    val known = result.knownWords
    val unknown = result.unknownWords
    val translated = result.text
    if (known == 0) {
        return "לא מצאתי את המילים האלה במילון המקומי הקטן שלי 📖\n" +
            "נסו מילים נפוצות באנגלית או בעברית, למשל: תרגם: good morning my friend.\n" +
            "תרגום מלא יגיע עם חיבור ה-AI בהמשך."
    }
    val note = if (unknown > 0) {
        "\n\n(מילים שלא במילון המקומי נשארו כמו שהן — התרגום כאן בסיסי ובלי רשת.)"
    } else {
        ""
    }
    return "🌐 תרגום:\n$translated$note"
}

private fun zixWritingHelp(input: String): String {
    val topic = zixPayload(
        input,
        "עזור לכתוב", "כתוב לי", "נסח לי", "נסח", "ניסוח ל", "ברכה ל", "ברכה", "מכתב ל", "הודעה ל"
    )
    if (topic.isEmpty()) {
        return "בשמחה! הנה תבניות מוכנות — ואפשר גם לכתוב נושא ספציפי: נסח: <הנושא>\n\n" +
            "• קצר וקולע: \"היי! רק רציתי להגיד תודה, ממש מעריך את זה 🙏\"\n" +
            "• חם ואישי: \"חשבתי עליך היום ורציתי לאחל לך יום מדהים, מגיע לך כל הטוב שבעולם 💙\"\n" +
            "• ברכה: \"מזל טוב! מאחל לך בריאות, אושר והרבה רגעים יפים השנה 🎉\"\n" +
            "• פתיחה לשיחה: \"היי, מה שלומך? מזמן לא דיברנו, איך עובר עליך השבוע?\"\n\n" +
            "כתבו למשל: נסח: ברכה ליום הולדת לחבר"
    }
    val shortTopic = if (topic.length > 60) topic.take(60) + "..." else topic
    return "✏️ הנה 3 ניסוחים על \"$shortTopic\":\n\n" +
        "• קצר וקולע: \"היי! בנוגע ל$shortTopic — ממש שמח לשתף, תודה על הכול 🙏\"\n" +
        "• חם ואישי: \"חשבתי עליך ועל $shortTopic, ורציתי להגיד שזה באמת חשוב לי. מאחל לנו רק טוב 💙\"\n" +
        "• רשמי ומכובד: \"שלום רב, בהמשך ל$shortTopic, אשמח לעדכן ולשתף פעולה. בברכה.\"\n\n" +
        "רוצה טון אחר? כתבו שוב: נסח: <נושא אחר>, או בקשו \"רעיון לפוסט\" להשראה."
}

private fun zixTryCalculate(input: String): String? {
    var expr = input.lowercase()
        .replace('×', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .replace('–', '-')
    val phrases = listOf(
        "כמה זה", "כמה שווה", "חשב לי", "חשב", "תוצאה של", "מה זה",
        "calculate", "=", "?", "!", "בבקשה"
    )
    for (phrase in phrases) {
        expr = expr.replace(phrase, " ")
    }
    expr = expr.trim()
    if (expr.length < 3) return null
    if (!expr.matches(Regex("[0-9+\\-*/().\\s]+"))) return null
    if (expr.none { it.isDigit() } || expr.none { it in "+-*/" }) return null
    val value = ZixCalcParser(expr.replace(" ", "")).evaluate()
        ?: return "לא הצלחתי לחשב את זה 🤔 בדקו את הביטוי, למשל: כמה זה 12 * (3 + 4)?"
    if (value.isNaN() || value.isInfinite()) {
        return "אי אפשר לחלק באפס 🙂 נסו ביטוי אחר, למשל: 100 / 4"
    }
    return "🧮 $expr = ${zixFormatNumber(value)}"
}

private fun zixFormatNumber(value: Double): String {
    return if (value == floor(value) && abs(value) < 1_000_000_000_000.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
    }
}

// Tiny recursive-descent calculator: + - * / parentheses, unary minus.
private class ZixCalcParser(private val text: String) {
    private var pos = 0

    fun evaluate(): Double? = try {
        val value = parseExpression()
        if (pos != text.length) null else value
    } catch (e: Exception) {
        null
    }

    private fun peek(): Char? = text.getOrNull(pos)

    private fun parseExpression(): Double {
        var value = parseTerm()
        while (true) {
            when (peek()) {
                '+' -> {
                    pos += 1
                    value += parseTerm()
                }
                '-' -> {
                    pos += 1
                    value -= parseTerm()
                }
                else -> return value
            }
        }
    }

    private fun parseTerm(): Double {
        var value = parseFactor()
        while (true) {
            when (peek()) {
                '*' -> {
                    pos += 1
                    value *= parseFactor()
                }
                '/' -> {
                    pos += 1
                    value /= parseFactor()
                }
                else -> return value
            }
        }
    }

    private fun parseFactor(): Double {
        return when (val ch = peek()) {
            '(' -> {
                pos += 1
                val value = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("missing )")
                pos += 1
                value
            }
            '-' -> {
                pos += 1
                -parseFactor()
            }
            '+' -> {
                pos += 1
                parseFactor()
            }
            null -> throw IllegalArgumentException("unexpected end")
            else -> {
                if (!ch.isDigit() && ch != '.') throw IllegalArgumentException("bad char")
                val start = pos
                while (pos < text.length && (text[pos].isDigit() || text[pos] == '.')) {
                    pos += 1
                }
                text.substring(start, pos).toDouble()
            }
        }
    }
}

private val ZixJokes = listOf(
    "למה המחשב הלך לרופא? כי היה לו וירוס! 🦠",
    "מה אמר הקיר לקיר השני? נפגש בפינה! 😄",
    "למה הדג לא משחק כדורגל? כי הוא מפחד מהרשת! 🐟",
    "איך קוראים לדג בלי עיניים? דג! (בלי ה-ע׳) 🐠",
    "מה עושה עכביש במחשב? גולש באינטרנט! 🕷️",
    "למה הספר עצוב? כי יש לו יותר מדי בעיות! 📚",
    "מה אמרה הכפית למזלג? אתה ממש חד היום! 🍴",
    "איך קוראים לארנב שמספר בדיחות? ארנב מצחיקן! 🐰"
)

private val ZixPostIdeas = listOf(
    "שקיעה + שיר אהוב: צלמו את השקיעה, הוסיפו שורת שיר שמרגשת אתכם, ושאלו את העוקבים: \"איזה שיר מתנגן לכם בראש עכשיו?\" 🌅",
    "\"3 דברים שלמדתי השבוע\" — פוסט קצר ואישי עם תמונה אחת טובה. אנשים אוהבים כנות. ✨",
    "לפני/אחרי: תמונה ישנה מול תמונה מהיום, עם כיתוב על מה השתנה. נוסטלגיה תמיד עובדת. 📸",
    "שאלה פתוחה לעוקבים: \"מה הדבר הקטן שעשה לכם את היום?\" — תגובות מובטחות. 💬",
    "סרטון קצר של 5 שניות: רגע יפה מהיום (קפה, נוף, חיוך) עם מוזיקה רגועה. 🎬",
    "\"השיר של היום שלי\" — שתפו שיר אחד שמרגש אתכם וכתבו במשפט למה. 🎵"
)

private val ZixQuestions = listOf(
    "כמה לבבות יש לתמנון?" to "שלושה! שניים שואבים דם לזימים ואחד לשאר הגוף. 🐙",
    "איזו מדינה היא הגדולה בעולם בשטח?" to "רוסיה — היא גדולה יותר משטח הפנים של פלוטו! 🌍",
    "כמה שניות יש ביום אחד?" to "86,400 שניות. ⏰",
    "מהו החיה היבשתית המהירה בעולם?" to "הצ׳יטה (ברדלס) — עד כ-100 קמ״ש למרחקים קצרים. 🐆",
    "איזה צבע מתקבל מערבוב כחול וצהוב?" to "ירוק! 🎨",
    "כמה ימים יש בשנה מעוברת?" to "366 ימים — פברואר מקבל יום נוסף. 📅"
)
