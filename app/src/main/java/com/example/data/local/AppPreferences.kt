package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserSession
import com.example.data.model.WatchProgressRecord
import com.example.data.remote.NetworkModule
import com.example.ui.theme.AppLanguage
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.viewerDataStore: DataStore<Preferences> by preferencesDataStore(name = "kalar_flix_viewer_prefs")

data class PlayerPreferences(
    val defaultQuality: String = "1080p",
    val autoPlayNext: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val defaultSubtitle: String = "کوردی",
    val defaultAudioLanguage: String = "ئینگلیزی",
    val notificationsEnabled: Boolean = true
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val USERNAME = stringPreferencesKey("username")
        val ROLE = stringPreferencesKey("role")
        val IS_ACTIVE = booleanPreferencesKey("is_active")
        val MAX_DEVICES = intPreferencesKey("max_devices")
        val BLOCK_EXTRA_DEVICES = booleanPreferencesKey("block_extra_devices")
        val EXPIRES_AT = stringPreferencesKey("expires_at")
        val DEVICE_ID = stringPreferencesKey("persistent_device_id")

        val LANGUAGE = stringPreferencesKey("app_language")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val DEFAULT_SUBTITLE = stringPreferencesKey("default_subtitle")
        val DEFAULT_AUDIO = stringPreferencesKey("default_audio")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")

        val FAVORITES_IDS = stringSetPreferencesKey("cached_favorite_ids")
        val WATCH_PROGRESS_JSON = stringPreferencesKey("local_watch_progress_json")
    }

    private val progressListType = Types.newParameterizedType(List::class.java, WatchProgressRecord::class.java)
    private val progressAdapter = NetworkModule.moshi.adapter<List<WatchProgressRecord>>(progressListType)

    val languageFlow: Flow<AppLanguage> = context.viewerDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val playerPreferencesFlow: Flow<PlayerPreferences> = context.viewerDataStore.data.map { prefs ->
        PlayerPreferences(
            defaultQuality = prefs[Keys.DEFAULT_QUALITY] ?: "1080p",
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            defaultSubtitle = prefs[Keys.DEFAULT_SUBTITLE] ?: "کوردی",
            defaultAudioLanguage = prefs[Keys.DEFAULT_AUDIO] ?: "ئینگلیزی",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    val favoriteIdsFlow: Flow<Set<String>> = context.viewerDataStore.data.map { prefs ->
        prefs[Keys.FAVORITES_IDS] ?: emptySet()
    }

    val watchProgressFlow: Flow<List<WatchProgressRecord>> = context.viewerDataStore.data.map { prefs ->
        val raw = prefs[Keys.WATCH_PROGRESS_JSON] ?: return@map emptyList()
        try {
            progressAdapter.fromJson(raw).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getOrCreateDeviceId(): String {
        val current = context.viewerDataStore.data.first()[Keys.DEVICE_ID]
        if (!current.isNullOrBlank()) return current
        val generated = "kf-${UUID.randomUUID()}"
        context.viewerDataStore.edit { it[Keys.DEVICE_ID] = generated }
        return generated
    }

    suspend fun saveSession(session: UserSession) {
        context.viewerDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.USERNAME] = session.username
            prefs[Keys.ROLE] = session.role
            prefs[Keys.IS_ACTIVE] = session.isActive
            prefs[Keys.MAX_DEVICES] = session.maxDevices
            prefs[Keys.BLOCK_EXTRA_DEVICES] = session.blockExtraDevices
            if (session.expiresAt != null) {
                prefs[Keys.EXPIRES_AT] = session.expiresAt
            } else {
                prefs.remove(Keys.EXPIRES_AT)
            }
        }
    }

    suspend fun loadSession(): UserSession? {
        val prefs = context.viewerDataStore.data.first()
        val token = prefs[Keys.ACCESS_TOKEN] ?: return null
        val refresh = prefs[Keys.REFRESH_TOKEN] ?: return null
        val userId = prefs[Keys.USER_ID] ?: return null
        val email = prefs[Keys.EMAIL] ?: ""
        return UserSession(
            accessToken = token,
            refreshToken = refresh,
            userId = userId,
            email = email,
            username = prefs[Keys.USERNAME] ?: email,
            role = prefs[Keys.ROLE] ?: "user",
            isActive = prefs[Keys.IS_ACTIVE] ?: true,
            maxDevices = prefs[Keys.MAX_DEVICES] ?: 2,
            blockExtraDevices = prefs[Keys.BLOCK_EXTRA_DEVICES] ?: true,
            expiresAt = prefs[Keys.EXPIRES_AT]
        )
    }

    suspend fun clearSession() {
        context.viewerDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.ROLE)
            prefs.remove(Keys.IS_ACTIVE)
            prefs.remove(Keys.MAX_DEVICES)
            prefs.remove(Keys.BLOCK_EXTRA_DEVICES)
            prefs.remove(Keys.EXPIRES_AT)
            prefs.remove(Keys.FAVORITES_IDS)
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.viewerDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDefaultQuality(quality: String) {
        context.viewerDataStore.edit { it[Keys.DEFAULT_QUALITY] = quality }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.viewerDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.viewerDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }

    suspend fun setDefaultSubtitle(subtitle: String) {
        context.viewerDataStore.edit { it[Keys.DEFAULT_SUBTITLE] = subtitle }
    }

    suspend fun setDefaultAudioLanguage(audio: String) {
        context.viewerDataStore.edit { it[Keys.DEFAULT_AUDIO] = audio }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.viewerDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun saveFavoriteIds(ids: Set<String>) {
        context.viewerDataStore.edit { it[Keys.FAVORITES_IDS] = ids }
    }

    suspend fun saveWatchProgressList(records: List<WatchProgressRecord>) {
        context.viewerDataStore.edit { prefs ->
            prefs[Keys.WATCH_PROGRESS_JSON] = progressAdapter.toJson(records.take(30))
        }
    }
}
