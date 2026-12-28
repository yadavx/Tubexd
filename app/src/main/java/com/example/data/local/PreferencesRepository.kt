package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.PlayerStyle
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "streamvault_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PLAYER_STYLE = stringPreferencesKey("player_style")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val EMBED_THUMBNAIL = booleanPreferencesKey("embed_thumbnail")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val MUSIC_SEARCH_HISTORY = stringPreferencesKey("music_search_history")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            playerStyle = runCatching {
                PlayerStyle.valueOf(prefs[Keys.PLAYER_STYLE] ?: PlayerStyle.EXPRESSIVE.name)
            }.getOrDefault(PlayerStyle.EXPRESSIVE),
            defaultVideoQuality = runCatching {
                VideoQualityPreset.valueOf(prefs[Keys.VIDEO_QUALITY] ?: VideoQualityPreset.HD_720.name)
            }.getOrDefault(VideoQualityPreset.HD_720),
            audioQuality = runCatching {
                AudioQualityPreset.valueOf(prefs[Keys.AUDIO_QUALITY] ?: AudioQualityPreset.HIGH.name)
            }.getOrDefault(AudioQualityPreset.HIGH),
            embedThumbnail = prefs[Keys.EMBED_THUMBNAIL] ?: true,
            crossfadeSeconds = (prefs[Keys.CROSSFADE_SECONDS] ?: 0).coerceIn(0, 12),
            skipSilence = prefs[Keys.SKIP_SILENCE] ?: false,
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: false
        )
    }

    val musicSearchHistoryFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.MUSIC_SEARCH_HISTORY].orEmpty()
        if (raw.isBlank()) emptyList()
        else raw.split(HISTORY_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPlayerStyle(style: PlayerStyle) {
        context.dataStore.edit { it[Keys.PLAYER_STYLE] = style.name }
    }

    suspend fun setVideoQuality(preset: VideoQualityPreset) {
        context.dataStore.edit { it[Keys.VIDEO_QUALITY] = preset.name }
    }

    suspend fun setAudioQuality(preset: AudioQualityPreset) {
        context.dataStore.edit { it[Keys.AUDIO_QUALITY] = preset.name }
    }

    suspend fun setEmbedThumbnail(embed: Boolean) {
        context.dataStore.edit { it[Keys.EMBED_THUMBNAIL] = embed }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIQUID_GLASS_ENABLED] = enabled }
    }

    suspend fun addMusicSearchHistory(query: String) {
        val clean = query.trim().replace(HISTORY_SEPARATOR, " ")
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.MUSIC_SEARCH_HISTORY]
                .orEmpty()
                .split(HISTORY_SEPARATOR)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(MAX_HISTORY_ITEMS)
            prefs[Keys.MUSIC_SEARCH_HISTORY] = updated.joinToString(HISTORY_SEPARATOR)
        }
    }

    suspend fun removeMusicSearchHistory(query: String) {
        val clean = query.trim()
        context.dataStore.edit { prefs ->
            val updated = prefs[Keys.MUSIC_SEARCH_HISTORY]
                .orEmpty()
                .split(HISTORY_SEPARATOR)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
            prefs[Keys.MUSIC_SEARCH_HISTORY] = updated.joinToString(HISTORY_SEPARATOR)
        }
    }

    suspend fun clearMusicSearchHistory() {
        context.dataStore.edit { it.remove(Keys.MUSIC_SEARCH_HISTORY) }
    }

    companion object {
        private const val HISTORY_SEPARATOR = "\u001F"
        private const val MAX_HISTORY_ITEMS = 12
    }
}
