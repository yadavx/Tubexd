package com.example.engine

import android.content.Context
import android.webkit.CookieManager
import java.net.URI

object YouTubeAuthStore {
    private const val PREF_NAME = "yt_auth_prefs"
    private const val KEY_COOKIES = "yt_cookies"

    private val allowedHostSuffixes = listOf(
        "youtube.com",
        "music.youtube.com",
        "youtu.be",
        "googlevideo.com",
        "youtubei.googleapis.com"
    )

    fun saveCookies(context: Context, cookies: String) {
        val sanitized = cookies.trim()
        if (sanitized.isEmpty()) return
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COOKIES, sanitized)
            .apply()
    }

    fun getCookies(context: Context): String? {
        return context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_COOKIES, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun clearCookies(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_COOKIES)
            .apply()
        runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
        }
    }

    fun isLoggedIn(context: Context): Boolean = getCookies(context) != null

    fun isYouTubeHttpsUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return allowedHostSuffixes.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }
}
