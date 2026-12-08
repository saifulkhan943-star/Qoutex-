package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.panelDataStore: DataStore<Preferences> by preferencesDataStore(name = "quotex_panel_prefs")

data class PanelSettings(
    val targetPackageName: String = "",
    val autoRepeatTimer: Boolean = true,
    val previewEverywhere: Boolean = false,
    val languageCode: String = "bn",
    val timerDurationSeconds: Int = DEFAULT_TIMER_SECONDS
) {
    companion object {
        const val DEFAULT_TIMER_SECONDS = 60
    }
}

class PanelPreferencesRepository(private val context: Context) {

    private object Keys {
        val TARGET_PACKAGE = stringPreferencesKey("target_package_name")
        val AUTO_REPEAT_TIMER = booleanPreferencesKey("auto_repeat_timer")
        val PREVIEW_EVERYWHERE = booleanPreferencesKey("preview_everywhere")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val TIMER_DURATION = intPreferencesKey("timer_duration_seconds")
    }

    val settingsFlow: Flow<PanelSettings> = context.panelDataStore.data.map { prefs ->
        PanelSettings(
            targetPackageName = prefs[Keys.TARGET_PACKAGE] ?: "",
            autoRepeatTimer = prefs[Keys.AUTO_REPEAT_TIMER] ?: true,
            previewEverywhere = prefs[Keys.PREVIEW_EVERYWHERE] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "bn",
            timerDurationSeconds = prefs[Keys.TIMER_DURATION] ?: PanelSettings.DEFAULT_TIMER_SECONDS
        )
    }

    suspend fun setTargetPackageName(packageName: String) {
        context.panelDataStore.edit { prefs ->
            prefs[Keys.TARGET_PACKAGE] = packageName.trim()
        }
    }

    suspend fun setAutoRepeatTimer(enabled: Boolean) {
        context.panelDataStore.edit { prefs ->
            prefs[Keys.AUTO_REPEAT_TIMER] = enabled
        }
    }

    suspend fun setPreviewEverywhere(enabled: Boolean) {
        context.panelDataStore.edit { prefs ->
            prefs[Keys.PREVIEW_EVERYWHERE] = enabled
        }
    }

    suspend fun setLanguageCode(code: String) {
        context.panelDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = if (code == "en") "en" else "bn"
        }
    }
}
