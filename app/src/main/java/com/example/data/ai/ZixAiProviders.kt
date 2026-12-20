package com.example.data.ai

import java.net.HttpURLConnection
import java.net.URL
import com.example.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

// ---------------------------------------------------------------------------
// Free AI over the network — no API key anywhere in the app.
//
// Extracted from ZixAiChatScreen so the assistant screen and ZixAiEngine
// (whole-chat summarize / translate) share one provider chain. The chain
// tries each free provider in turn and uses the first real answer:
// Pollinations' OpenAI-compatible endpoint, then its classic endpoint
// (same host, plain-text or JSON answer), then OVHcloud's anonymous AI
// Endpoints. Keyless tiers are rate-limited per network (Pollinations
// classic allows roughly one reply every 45 seconds, OVH about two
// requests a minute per model), so a busy provider fails fast with an
// HTTP error and the next one gets its turn. If all of them fail or
// answer empty, this returns null and the caller falls back locally —
// callers must say so honestly instead of faking a remote answer.
//
// Blocking I/O: call from Dispatchers.IO (or another background thread).
// Cancellation of the calling coroutine cannot interrupt a request that
// is already in flight; callers should check for cancellation between
// calls.
// ---------------------------------------------------------------------------

internal data class ZixAiProvider(
    val url: String,
    val model: String,
    val bearerKey: String? = null
)

// Order matters (verified live 2026-12-20): Pollinations' keyless
// endpoint is broken server-side (400 invalid model alias) and OVH/LLM7
// anonymous tiers rate-limit shared networks hard, so the reliable route
// is Gemini with the free AI Studio key injected at build time from the
// GEMINI_API_KEY GitHub secret (never committed). Keyless providers stay
// as fallbacks for builds without the key / quota exhaustion.
internal val ZixAiProviders: List<ZixAiProvider> = buildList {
    val geminiKey = BuildConfig.GEMINI_API_KEY.trim()
    if (geminiKey.isNotEmpty()) {
        add(ZixAiProvider(
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
            "gemini-3.5-flash-lite", geminiKey))
        add(ZixAiProvider(
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
            "gemini-3.8-flash", geminiKey))
    }
    add(ZixAiProvider(
        "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions", "gpt-oss-20b"))
    add(ZixAiProvider(
        "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions", "Qwen3.5-9B"))
    add(ZixAiProvider("https://api.llm7.io/v1/chat/completions", "default", "unused"))
    add(ZixAiProvider("https://api.kilo.ai/api/gateway/chat/completions", "kilo-auto/free"))
    add(ZixAiProvider("https://text.pollinations.ai/openai", "openai-fast"))
}

/**
 * Sends [systemPrompt] plus [turns] (role to content, role is "user" or
 * "assistant") through the free provider chain. Returns the first
 * non-blank reply, or null when every provider failed / answered empty
 * (no network, rate limit, timeout, ...).
 */
internal fun zixAiRemoteReply(
    systemPrompt: String,
    turns: List<Pair<String, String>>,
    connectTimeoutMs: Int = 15_000,
    readTimeoutMs: Int = 45_000
): String? {
    for (provider in ZixAiProviders) {
        val reply = zixAiChatCompletion(provider, systemPrompt, turns, connectTimeoutMs, readTimeoutMs)
        if (!reply.isNullOrBlank()) return reply.trim()
    }
    return null
}

private fun zixAiChatCompletion(
    provider: ZixAiProvider,
    systemPrompt: String,
    turns: List<Pair<String, String>>,
    connectTimeoutMs: Int,
    readTimeoutMs: Int
): String? {
    val messagesJson = JSONArray()
    messagesJson.put(
        JSONObject().put("role", "system").put("content", systemPrompt)
    )
    for ((role, content) in turns) {
        messagesJson.put(
            JSONObject()
                .put("role", role)
                .put("content", content)
        )
    }
    val body = JSONObject()
        .put("model", provider.model)
        .put("messages", messagesJson)
        .toString()

    return try {
        val connection = URL(provider.url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json, text/plain")
            connection.setRequestProperty("User-Agent", "2ixgram/1.0 (Android)")
            provider.bearerKey?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            connection.outputStream.use { stream ->
                stream.write(body.toByteArray(Charsets.UTF_8))
            }
            if (connection.responseCode !in 200..299) {
                null
            } else {
                val text = connection.inputStream
                    .bufferedReader(Charsets.UTF_8)
                    .use { reader -> reader.readText() }
                    .trim()
                zixAiParseReply(text)
            }
        } finally {
            connection.disconnect()
        }
    } catch (e: Exception) {
        // No network, timeout, reset connection — let the caller try the
        // next provider, and finally its local fallback.
        null
    }
}

internal fun zixAiParseReply(text: String): String? {
    if (text.isEmpty()) return null
    if (!text.startsWith("{")) return text // classic endpoint: plain text
    return try {
        val json = JSONObject(text)
        val content = json.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            .orEmpty()
            .trim()
        if (content.isEmpty()) null else content
    } catch (e: Exception) {
        null
    }
}
