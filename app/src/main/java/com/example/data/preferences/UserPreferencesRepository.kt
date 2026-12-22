package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_prefs")

data class UserPreferences(
    val gaplessPlayback: Boolean = true,
    val autoResumeOnHeadset: Boolean = true,
    val audioQuality: String = "Lossless",
    val repeatMode: Int = 0, // 0 off, 1 all, 2 one
    val shuffleEnabled: Boolean = false,
    val lastSongId: String? = null,
    val lastPositionMs: Long = 0L,
    val recentYouTubeSearches: List<String> = emptyList(),
    val preferYouTubeMusic: Boolean = false,
    /** Set once the first-run intro on Home has been dismissed. */
    val introDismissed: Boolean = false,
    /** Stronger text, borders and focus colours for low-vision users. */
    val highContrast: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val GAPLESS = booleanPreferencesKey("gapless_playback")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume_headset")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val LAST_SONG_ID = stringPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val RECENT_YT_SEARCHES = stringPreferencesKey("recent_youtube_searches")
        val PREFER_YT_MUSIC = booleanPreferencesKey("prefer_youtube_music")
        val INTRO_DISMISSED = booleanPreferencesKey("intro_dismissed")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
    }

    private companion object {
        const val SEARCH_SEPARATOR = "\u001F"
        const val MAX_RECENT_SEARCHES = 10
    }

    val preferencesFlow: Flow<UserPreferences> = context.sonoraDataStore.data.map { prefs ->
        val rawHistory = prefs[Keys.RECENT_YT_SEARCHES].orEmpty()
        val parsedHistory = if (rawHistory.isBlank()) {
            emptyList()
        } else {
            rawHistory.split(SEARCH_SEPARATOR).filter { it.isNotBlank() }
        }
        UserPreferences(
            gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
            autoResumeOnHeadset = prefs[Keys.AUTO_RESUME] ?: true,
            audioQuality = prefs[Keys.AUDIO_QUALITY] ?: "Lossless",
            repeatMode = prefs[Keys.REPEAT_MODE] ?: 0,
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            lastSongId = prefs[Keys.LAST_SONG_ID],
            lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            recentYouTubeSearches = parsedHistory,
            preferYouTubeMusic = prefs[Keys.PREFER_YT_MUSIC] ?: false,
            introDismissed = prefs[Keys.INTRO_DISMISSED] ?: false,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
        )
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.GAPLESS] = enabled }
    }

    suspend fun setAutoResumeOnHeadset(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    }

    suspend fun setAudioQuality(quality: String) {
        context.sonoraDataStore.edit { it[Keys.AUDIO_QUALITY] = quality }
    }

    suspend fun setRepeatMode(mode: Int) {
        context.sonoraDataStore.edit { it[Keys.REPEAT_MODE] = mode }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun saveLastPlayback(songId: String, positionMs: Long) {
        context.sonoraDataStore.edit {
            it[Keys.LAST_SONG_ID] = songId
            it[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun setPreferYouTubeMusic(preferMusic: Boolean) {
        context.sonoraDataStore.edit { it[Keys.PREFER_YT_MUSIC] = preferMusic }
    }

    suspend fun setIntroDismissed() {
        context.sonoraDataStore.edit { it[Keys.INTRO_DISMISSED] = true }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun addRecentYouTubeSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        context.sonoraDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_YT_SEARCHES].orEmpty()
                .split(SEARCH_SEPARATOR)
                .filter { it.isNotBlank() }
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) })
                .take(MAX_RECENT_SEARCHES)
            prefs[Keys.RECENT_YT_SEARCHES] = updated.joinToString(SEARCH_SEPARATOR)
        }
    }

    suspend fun removeRecentYouTubeSearch(query: String) {
        context.sonoraDataStore.edit { prefs ->
            val updated = prefs[Keys.RECENT_YT_SEARCHES].orEmpty()
                .split(SEARCH_SEPARATOR)
                .filter { it.isNotBlank() && !it.equals(query, ignoreCase = true) }
            prefs[Keys.RECENT_YT_SEARCHES] = updated.joinToString(SEARCH_SEPARATOR)
        }
    }

    suspend fun clearRecentYouTubeSearches() {
        context.sonoraDataStore.edit { it.remove(Keys.RECENT_YT_SEARCHES) }
    }
}
