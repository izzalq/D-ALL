package com.example.dl_all.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.NetworkRule
import com.example.dl_all.domain.model.ThemeMode
import com.example.dl_all.domain.model.UserPreferences
import com.example.dl_all.domain.model.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dlAllDataStore: DataStore<Preferences> by preferencesDataStore(name = "dl_all_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIDEO_QUALITY = stringPreferencesKey("default_video_quality")
        val AUDIO_QUALITY = stringPreferencesKey("default_audio_quality")
        val NETWORK_RULE = stringPreferencesKey("network_rule")
        val ADVANCED_SYNCED_OPEN = booleanPreferencesKey("advanced_option_synced_open")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dlAllDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                    runCatching { ThemeMode.valueOf(name) }.getOrNull()
                } ?: ThemeMode.DARK,
                defaultVideoQuality = prefs[Keys.VIDEO_QUALITY]?.let { name ->
                    runCatching { VideoQuality.valueOf(name) }.getOrNull()
                } ?: VideoQuality.P720,
                defaultAudioQuality = prefs[Keys.AUDIO_QUALITY]?.let { name ->
                    runCatching { AudioQuality.valueOf(name) }.getOrNull()
                } ?: AudioQuality.KBPS_192,
                networkRule = prefs[Keys.NETWORK_RULE]?.let { name ->
                    runCatching { NetworkRule.valueOf(name) }.getOrNull()
                } ?: NetworkRule.WIFI_ONLY,
                advancedOptionSyncedOpen = prefs[Keys.ADVANCED_SYNCED_OPEN] ?: false
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dlAllDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dlAllDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setVideoQuality(quality: VideoQuality) {
        context.dlAllDataStore.edit { it[Keys.VIDEO_QUALITY] = quality.name }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        context.dlAllDataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setNetworkRule(rule: NetworkRule) {
        context.dlAllDataStore.edit { it[Keys.NETWORK_RULE] = rule.name }
    }

    suspend fun setAdvancedSyncedOpen(isOpen: Boolean) {
        context.dlAllDataStore.edit { it[Keys.ADVANCED_SYNCED_OPEN] = isOpen }
    }

    suspend fun completeOnboarding(
        videoQuality: VideoQuality,
        audioQuality: AudioQuality,
        networkRule: NetworkRule,
        advancedSyncedOpen: Boolean
    ) {
        context.dlAllDataStore.edit { prefs ->
            prefs[Keys.VIDEO_QUALITY] = videoQuality.name
            prefs[Keys.AUDIO_QUALITY] = audioQuality.name
            prefs[Keys.NETWORK_RULE] = networkRule.name
            prefs[Keys.ADVANCED_SYNCED_OPEN] = advancedSyncedOpen
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }
}
