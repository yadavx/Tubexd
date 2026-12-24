package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "streamvault_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val EMBED_THUMBNAIL = booleanPreferencesKey("embed_thumbnail")
        val USE_ARIA2C = booleanPreferencesKey("use_aria2c")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            defaultVideoQuality = runCatching {
                VideoQualityPreset.valueOf(prefs[Keys.VIDEO_QUALITY] ?: VideoQualityPreset.BEST.name)
            }.getOrDefault(VideoQualityPreset.BEST),
            defaultAudioQuality = runCatching {
                AudioQualityPreset.valueOf(prefs[Keys.AUDIO_QUALITY] ?: AudioQualityPreset.BEST.name)
            }.getOrDefault(AudioQualityPreset.BEST),
            embedThumbnail = prefs[Keys.EMBED_THUMBNAIL] ?: true,
            useAria2c = prefs[Keys.USE_ARIA2C] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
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

    suspend fun setUseAria2c(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_ARIA2C] = enabled }
    }
}
