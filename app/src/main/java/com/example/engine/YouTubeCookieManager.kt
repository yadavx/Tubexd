package com.example.engine

import android.content.Context
import android.webkit.CookieManager
import java.io.File

object YouTubeCookieManager {

    private const val COOKIE_FILE_NAME = "cookies.txt"
    private const val YOUTUBE_URL = "https://www.youtube.com"
    private const val NETSCAPE_HEADER = "# Netscape HTTP Cookie File\n"

    /**
     * Reads YouTube cookies from Android's WebView CookieManager and writes them
     * in Netscape HTTP Cookie File format to app-private filesDir/cookies.txt for yt-dlp.
     */
    fun saveCookiesToFile(context: Context): File? {
        val cookieManager = CookieManager.getInstance()
        cookieManager.flush()
        val cookieString = cookieManager.getCookie(YOUTUBE_URL) ?: return null
        if (cookieString.isBlank()) return null

        val cookieFile = File(context.filesDir, COOKIE_FILE_NAME)
        val builder = StringBuilder(NETSCAPE_HEADER)
        var savedCount = 0

        cookieString.split(";").forEach { rawCookie ->
            val parts = rawCookie.trim().split("=", limit = 2)
            if (parts.size == 2) {
                val name = parts[0].trim()
                val value = parts[1].trim()
                if (name.isNotEmpty()) {
                    // domain, includeSubdomains, path, secure, expiry, name, value
                    builder.append(".youtube.com\tTRUE\t/\tTRUE\t0\t$name\t$value\n")
                    savedCount++
                }
            }
        }

        if (savedCount == 0) return null
        cookieFile.writeText(builder.toString())
        return cookieFile
    }

    /**
     * Returns the saved cookies.txt if it exists and contains at least one cookie line.
     */
    fun getExistingCookieFile(context: Context): File? {
        val file = File(context.filesDir, COOKIE_FILE_NAME)
        if (!file.exists() || !file.isFile || file.length() == 0L) return null
        return if (getCookieCount(context) > 0) file else null
    }

    /**
     * Returns the number of cookies stored in cookies.txt without exposing cookie values.
     */
    fun getCookieCount(context: Context): Int {
        val file = File(context.filesDir, COOKIE_FILE_NAME)
        if (!file.exists() || !file.isFile) return 0
        return runCatching {
            file.useLines { lines ->
                lines.count { line ->
                    line.isNotBlank() && !line.startsWith("#") && line.contains("\t")
                }
            }
        }.getOrDefault(0)
    }

    /**
     * Removes cookies.txt from app-private storage and clears WebView cookies.
     */
    fun clearCookies(context: Context) {
        runCatching {
            val file = File(context.filesDir, COOKIE_FILE_NAME)
            if (file.exists()) file.delete()
        }
        runCatching {
            val manager = CookieManager.getInstance()
            manager.removeAllCookies(null)
            manager.flush()
        }
    }
}
