package com.example.engine

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URI

object YouTubeAuthStore {
    private const val PREF_NAME = "yt_auth_prefs"
    private const val KEY_COOKIES = "yt_cookies"
    private const val KEY_ACCOUNT_NAME = "yt_account_name"
    private const val KEY_ACCOUNT_HANDLE = "yt_account_handle"
    private const val KEY_ACCOUNT_AVATAR = "yt_account_avatar"

    private val _authVersion = MutableStateFlow(0)
    val authVersion: StateFlow<Int> = _authVersion.asStateFlow()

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
        _authVersion.value += 1
    }

    fun getCookies(context: Context): String? {
        return context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_COOKIES, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun saveAccountInfo(context: Context, info: YtAccountInfo) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACCOUNT_NAME, info.name)
            .putString(KEY_ACCOUNT_HANDLE, info.handle)
            .putString(KEY_ACCOUNT_AVATAR, info.avatarUrl)
            .apply()
    }

    fun getAccountInfo(context: Context): YtAccountInfo? {
        val prefs = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_ACCOUNT_NAME, null)?.trim().orEmpty()
        val handle = prefs.getString(KEY_ACCOUNT_HANDLE, null)?.trim().orEmpty()
        val avatar = prefs.getString(KEY_ACCOUNT_AVATAR, null)?.trim().orEmpty()
        if (name.isEmpty() && handle.isEmpty() && avatar.isEmpty()) return null
        return YtAccountInfo(
            name = name.ifEmpty { "YouTube Music User" },
            handle = handle,
            avatarUrl = avatar
        )
    }

    fun clearCookies(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_COOKIES)
            .remove(KEY_ACCOUNT_NAME)
            .remove(KEY_ACCOUNT_HANDLE)
            .remove(KEY_ACCOUNT_AVATAR)
            .apply()
        runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
        }
        _authVersion.value += 1
    }

    fun isLoggedIn(context: Context): Boolean = getCookies(context) != null

    fun hasValidSapisid(cookieHeader: String?): Boolean {
        if (cookieHeader.isNullOrBlank()) return false
        return InnerTubeAuth.extractCookieValue(cookieHeader, "SAPISID") != null ||
            InnerTubeAuth.extractCookieValue(cookieHeader, "__Secure-3PAPISID") != null ||
            InnerTubeAuth.extractCookieValue(cookieHeader, "__Secure-1PAPISID") != null
    }

    fun mergeCookies(vararg headers: String?): String {
        val merged = LinkedHashMap<String, String>()
        for (header in headers) {
            if (header.isNullOrBlank()) continue
            header.split(";").forEach { pair ->
                val trimmed = pair.trim()
                val eq = trimmed.indexOf('=')
                if (eq > 0) {
                    val key = trimmed.substring(0, eq).trim()
                    val value = trimmed.substring(eq + 1).trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        merged[key] = value
                    }
                }
            }
        }
        return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun isYouTubeHttpsUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return allowedHostSuffixes.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }
}
