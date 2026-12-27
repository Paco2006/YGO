package com.duelscan.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.duelscan.app.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.store by preferencesDataStore("settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val condition = stringPreferencesKey("condition")
        val language = stringPreferencesKey("language")
        val edition = stringPreferencesKey("edition")
        val autoSave = booleanPreferencesKey("auto_save")
        val haptics = booleanPreferencesKey("haptics")
        val customTabs = booleanPreferencesKey("custom_tabs")
        val autoCopy = booleanPreferencesKey("auto_copy")
        val keyword = stringPreferencesKey("keyword")
    }

    val settings: Flow<AppSettings> = context.store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
        enumValues<T>().firstOrNull { it.name == this } ?: default

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            themeMode = this[Keys.theme].toEnum(d.themeMode),
            accent = this[Keys.accent].toEnum(d.accent),
            condition = this[Keys.condition].toEnum(d.condition),
            language = this[Keys.language].toEnum(d.language),
            edition = this[Keys.edition].toEnum(d.edition),
            autoSave = this[Keys.autoSave] ?: d.autoSave,
            haptics = this[Keys.haptics] ?: d.haptics,
            customTabs = this[Keys.customTabs] ?: d.customTabs,
            autoCopy = this[Keys.autoCopy] ?: d.autoCopy,
            extraKeyword = this[Keys.keyword] ?: d.extraKeyword,
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.store.edit { p ->
            val s = transform(p.toSettings())
            p[Keys.theme] = s.themeMode.name
            p[Keys.accent] = s.accent.name
            p[Keys.condition] = s.condition.name
            p[Keys.language] = s.language.name
            p[Keys.edition] = s.edition.name
            p[Keys.autoSave] = s.autoSave
            p[Keys.haptics] = s.haptics
            p[Keys.customTabs] = s.customTabs
            p[Keys.autoCopy] = s.autoCopy
            p[Keys.keyword] = s.extraKeyword
        }
    }
}
