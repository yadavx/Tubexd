package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class YtAccountInfo(
    val name: String,
    val handle: String,
    val avatarUrl: String
)

private val defaultAccountClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
}

suspend fun fetchAccountInfo(
    cookie: String,
    client: OkHttpClient = defaultAccountClient
): Pair<Int, String> = withContext(Dispatchers.IO) {
    val origin = "https://music.youtube.com"
    val auth = InnerTubeAuth.buildSapisidHash(cookie, origin)
        ?: return@withContext (-1 to "SAPISID cookie missing!")

    val bodyJson = """
        {
          "context": {
            "client": {
              "clientName": "WEB_REMIX",
              "clientVersion": "1.20241201.01.00",
              "hl": "en",
              "gl": "IN"
            }
          }
        }
    """.trimIndent()

    val request = Request.Builder()
        .url("https://music.youtube.com/youtubei/v1/account/account_menu")
        .header("Cookie", cookie)
        .header("Authorization", auth)
        .header("Origin", origin)
        .header("X-Origin", origin)
        .header("X-Goog-AuthUser", "0")
        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
        .header("Content-Type", "application/json")
        .post(bodyJson.toRequestBody("application/json".toMediaType()))
        .build()

    runCatching {
        client.newCall(request).execute().use { res ->
            val text = res.body?.string().orEmpty()
            res.code to text
        }
    }.getOrElse { err ->
        -2 to (err.localizedMessage ?: "Network error")
    }
}

fun parseYtAccountInfo(rawJson: String): YtAccountInfo? {
    if (rawJson.isBlank()) return null
    val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null

    val header = findObjectByKey(root, "activeAccountHeaderRenderer")
        ?: findObjectByKey(root, "googleAccountHeaderRenderer")
        ?: findObjectByKey(root, "accountItemRenderer")
        ?: return null

    val name = extractInnerTubeText(header.optJSONObject("accountName"))
        .ifBlank { extractInnerTubeText(header.optJSONObject("title")) }

    val channelHandle = extractInnerTubeText(header.optJSONObject("channelHandle"))
    val email = extractInnerTubeText(header.optJSONObject("email"))
    val handle = when {
        channelHandle.isNotBlank() -> channelHandle
        email.isNotBlank() -> email
        else -> extractInnerTubeText(header.optJSONObject("accountByline"))
    }

    val avatarObj = header.optJSONObject("accountPhoto")
        ?: header.optJSONObject("thumbnail")
    val avatarUrl = extractLargestThumbnailUrl(avatarObj)

    if (name.isBlank() && handle.isBlank() && avatarUrl.isBlank()) {
        return null
    }

    return YtAccountInfo(
        name = name.ifBlank { "YouTube Music User" },
        handle = handle,
        avatarUrl = avatarUrl
    )
}

sealed interface YtAccountFetchResult {
    data class Success(val info: YtAccountInfo) : YtAccountFetchResult
    data class Failure(val code: Int, val message: String) : YtAccountFetchResult
}

suspend fun fetchAndParseAccountInfo(cookie: String): YtAccountFetchResult {
    val (code, body) = fetchAccountInfo(cookie)
    if (code != 200) {
        val msg = when (code) {
            -1 -> "SAPISID cookie missing — please re-login"
            -2 -> body.ifBlank { "Network error loading account" }
            401, 403 -> "Session expired ($code) — please re-login"
            else -> "Unable to load profile (HTTP $code)"
        }
        return YtAccountFetchResult.Failure(code, msg)
    }
    val parsed = parseYtAccountInfo(body)
        ?: return YtAccountFetchResult.Failure(code, "Account details unavailable — please re-login")
    return YtAccountFetchResult.Success(parsed)
}

private fun extractInnerTubeText(obj: JSONObject?): String {
    if (obj == null) return ""
    val simple = obj.optString("simpleText", "").trim()
    if (simple.isNotEmpty()) return simple
    val runs = obj.optJSONArray("runs") ?: return ""
    val sb = StringBuilder()
    for (i in 0 until runs.length()) {
        val run = runs.optJSONObject(i) ?: continue
        sb.append(run.optString("text", ""))
    }
    return sb.toString().trim()
}

private fun extractLargestThumbnailUrl(photoObj: JSONObject?): String {
    val thumbnails = photoObj?.optJSONArray("thumbnails") ?: return ""
    var bestUrl = ""
    var bestWidth = -1
    for (i in 0 until thumbnails.length()) {
        val thumb = thumbnails.optJSONObject(i) ?: continue
        val url = thumb.optString("url", "").trim()
        if (url.isEmpty()) continue
        val width = thumb.optInt("width", 0)
        if (width >= bestWidth) {
            bestWidth = width
            bestUrl = url
        }
    }
    return when {
        bestUrl.startsWith("//") -> "https:$bestUrl"
        bestUrl.startsWith("http://") -> bestUrl.replaceFirst("http://", "https://")
        else -> bestUrl
    }
}

private fun findObjectByKey(node: Any?, targetKey: String): JSONObject? {
    when (node) {
        is JSONObject -> {
            if (node.has(targetKey)) {
                node.optJSONObject(targetKey)?.let { return it }
            }
            val keys = node.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val found = findObjectByKey(node.opt(k), targetKey)
                if (found != null) return found
            }
        }
        is JSONArray -> {
            for (i in 0 until node.length()) {
                val found = findObjectByKey(node.opt(i), targetKey)
                if (found != null) return found
            }
        }
    }
    return null
}
