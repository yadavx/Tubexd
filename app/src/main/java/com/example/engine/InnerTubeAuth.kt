package com.example.engine

import java.security.MessageDigest

object InnerTubeAuth {
    const val YT_MUSIC_ORIGIN = "https://music.youtube.com"

    fun extractCookieValue(cookieHeader: String, key: String): String? {
        return cookieHeader.split(";")
            .map { it.trim() }
            .firstOrNull { it.startsWith("$key=") }
            ?.substringAfter("$key=")
            ?.takeIf { it.isNotBlank() }
    }

    fun buildSapisidHash(
        cookieHeader: String,
        origin: String = YT_MUSIC_ORIGIN
    ): String? {
        val sapisid = extractCookieValue(cookieHeader, "SAPISID")
            ?: extractCookieValue(cookieHeader, "__Secure-3PAPISID")
            ?: extractCookieValue(cookieHeader, "__Secure-1PAPISID")
            ?: return null
        val timestamp = System.currentTimeMillis() / 1000
        val input = "$timestamp $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1")
            .digest(input.toByteArray(Charsets.UTF_8))
        val hashHex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestamp}_${hashHex}"
    }
}
