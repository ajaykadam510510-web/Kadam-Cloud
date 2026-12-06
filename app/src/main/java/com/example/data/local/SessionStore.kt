package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuthSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kadam_cloud_prefs")

class SessionStore(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
        val EXPIRES_AT = longPreferencesKey("expires_at_epoch_sec")
        val CAMERA_UPLOADS_ENABLED = booleanPreferencesKey("camera_uploads_enabled")
        val HIDE_CAMERA_BANNER = booleanPreferencesKey("hide_camera_banner")
        val HIDE_SYNC_BANNER = booleanPreferencesKey("hide_sync_banner")
        val VIEW_GRID_MODE = booleanPreferencesKey("view_grid_mode")
    }

    val sessionFlow: Flow<AuthSession?> = context.dataStore.data.map { prefs ->
        val access = prefs[Keys.ACCESS_TOKEN] ?: return@map null
        val refresh = prefs[Keys.REFRESH_TOKEN] ?: return@map null
        val userId = prefs[Keys.USER_ID] ?: return@map null
        val email = prefs[Keys.USER_EMAIL] ?: ""
        val name = prefs[Keys.USER_NAME] ?: email.substringBefore("@")
        val expiresAt = prefs[Keys.EXPIRES_AT] ?: 0L
        if (access.isBlank() || userId.isBlank()) null
        else AuthSession(access, refresh, userId, email, name, expiresAt)
    }

    val cameraUploadsEnabledFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.CAMERA_UPLOADS_ENABLED] ?: false }

    val hideCameraBannerFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.HIDE_CAMERA_BANNER] ?: false }

    val hideSyncBannerFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.HIDE_SYNC_BANNER] ?: false }

    val gridModeFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.VIEW_GRID_MODE] ?: false }

    suspend fun getSession(): AuthSession? = sessionFlow.first()

    suspend fun saveSession(session: AuthSession) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.USER_EMAIL] = session.email
            prefs[Keys.USER_NAME] = session.fullName
            prefs[Keys.EXPIRES_AT] = session.expiresAtEpochSec
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
            prefs.remove(Keys.EXPIRES_AT)
        }
    }

    suspend fun setCameraUploadsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAMERA_UPLOADS_ENABLED] = enabled }
    }

    suspend fun setHideCameraBanner(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_CAMERA_BANNER] = hide }
    }

    suspend fun setHideSyncBanner(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_SYNC_BANNER] = hide }
    }

    suspend fun setGridMode(grid: Boolean) {
        context.dataStore.edit { it[Keys.VIEW_GRID_MODE] = grid }
    }
}
