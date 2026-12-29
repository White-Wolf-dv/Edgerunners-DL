package com.edgerunners.dl.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.edgerunners.dl.domain.AppSettings
import com.edgerunners.dl.domain.VideoContainer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "edgerunners_dl_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val FX_ENABLED = booleanPreferencesKey("fx_enabled")
        val EMBED_THUMBNAIL = booleanPreferencesKey("embed_thumbnail")
        val CONTAINER = stringPreferencesKey("container")
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .catch { err ->
            if (err is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw err
            }
        }
        .map { prefs ->
            AppSettings(
                isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
                fxEnabled = prefs[Keys.FX_ENABLED] ?: true,
                embedThumbnail = prefs[Keys.EMBED_THUMBNAIL] ?: true,
                selectedContainer = VideoContainer.fromId(prefs[Keys.CONTAINER] ?: VideoContainer.MP4.id),
            )
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun toggleDarkTheme(): Boolean {
        var next = true
        context.dataStore.edit { prefs ->
            next = !(prefs[Keys.DARK_THEME] ?: true)
            prefs[Keys.DARK_THEME] = next
        }
        return next
    }

    suspend fun setFxEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FX_ENABLED] = enabled }
    }

    suspend fun toggleFxEnabled(): Boolean {
        var next = true
        context.dataStore.edit { prefs ->
            next = !(prefs[Keys.FX_ENABLED] ?: true)
            prefs[Keys.FX_ENABLED] = next
        }
        return next
    }

    suspend fun setEmbedThumbnail(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EMBED_THUMBNAIL] = enabled }
    }

    suspend fun setContainer(container: VideoContainer) {
        context.dataStore.edit { it[Keys.CONTAINER] = container.id }
    }
}
