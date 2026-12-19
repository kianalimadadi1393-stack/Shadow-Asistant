package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.core.ResponseStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shadowDataStore by preferencesDataStore(name = "shadow_preferences")

data class ShadowSettings(
    val language: AppLanguage = AppLanguage.PERSIAN,
    val assistantName: String = "SHADOW AI",
    val responseStyle: ResponseStyle = ResponseStyle.SHORT,
    val voiceSpeed: Float = 1.0f,
    val autoSpeakReplies: Boolean = false,
    val memoryEnabled: Boolean = true,
    val cloudAiApproved: Boolean = false,
    val forceOfflineMode: Boolean = false,
    val favoritePackages: Set<String> = emptySet(),
    val recentPackages: List<String> = emptyList(),
    val savedFolderUri: String? = null,
    val showQuickActionsPanel: Boolean = true,
    val showRecentChatsPanel: Boolean = true,
    val showAppShortcutsPanel: Boolean = true,
    val showWorkspaceSummaryPanel: Boolean = true
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val RESPONSE_STYLE = stringPreferencesKey("response_style")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val CLOUD_AI_APPROVED = booleanPreferencesKey("cloud_ai_approved")
        val FORCE_OFFLINE = booleanPreferencesKey("force_offline")
        val FAVORITE_PACKAGES = stringSetPreferencesKey("favorite_packages")
        val RECENT_PACKAGES = stringPreferencesKey("recent_packages_csv")
        val SAVED_FOLDER_URI = stringPreferencesKey("saved_folder_uri")
        val PANEL_QUICK = booleanPreferencesKey("panel_quick")
        val PANEL_RECENT = booleanPreferencesKey("panel_recent")
        val PANEL_APPS = booleanPreferencesKey("panel_apps")
        val PANEL_WORKSPACE = booleanPreferencesKey("panel_workspace")
    }

    val settingsFlow: Flow<ShadowSettings> = context.shadowDataStore.data.map { prefs ->
        val recentCsv = prefs[Keys.RECENT_PACKAGES].orEmpty()
        ShadowSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: "fa"),
            assistantName = prefs[Keys.ASSISTANT_NAME]?.takeIf { it.isNotBlank() } ?: "SHADOW AI",
            responseStyle = ResponseStyle.fromId(prefs[Keys.RESPONSE_STYLE] ?: "short"),
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            cloudAiApproved = prefs[Keys.CLOUD_AI_APPROVED] ?: false,
            forceOfflineMode = prefs[Keys.FORCE_OFFLINE] ?: false,
            favoritePackages = prefs[Keys.FAVORITE_PACKAGES] ?: emptySet(),
            recentPackages = recentCsv.split("|").filter { it.isNotBlank() },
            savedFolderUri = prefs[Keys.SAVED_FOLDER_URI],
            showQuickActionsPanel = prefs[Keys.PANEL_QUICK] ?: true,
            showRecentChatsPanel = prefs[Keys.PANEL_RECENT] ?: true,
            showAppShortcutsPanel = prefs[Keys.PANEL_APPS] ?: true,
            showWorkspaceSummaryPanel = prefs[Keys.PANEL_WORKSPACE] ?: true
        )
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.shadowDataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setAssistantName(name: String) {
        context.shadowDataStore.edit { it[Keys.ASSISTANT_NAME] = name.trim().ifBlank { "SHADOW AI" } }
    }

    suspend fun setResponseStyle(style: ResponseStyle) {
        context.shadowDataStore.edit { it[Keys.RESPONSE_STYLE] = style.id }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.shadowDataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.8f) }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.shadowDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.shadowDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setCloudAiApproved(approved: Boolean) {
        context.shadowDataStore.edit { it[Keys.CLOUD_AI_APPROVED] = approved }
    }

    suspend fun setForceOfflineMode(forced: Boolean) {
        context.shadowDataStore.edit { it[Keys.FORCE_OFFLINE] = forced }
    }

    suspend fun toggleFavoritePackage(packageName: String) {
        context.shadowDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.FAVORITE_PACKAGES] = current
        }
    }

    suspend fun recordRecentPackage(packageName: String) {
        context.shadowDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_PACKAGES].orEmpty()
                .split("|").filter { it.isNotBlank() && it != packageName }
            val updated = (listOf(packageName) + current).take(8)
            prefs[Keys.RECENT_PACKAGES] = updated.joinToString("|")
        }
    }

    suspend fun setSavedFolderUri(uriString: String?) {
        context.shadowDataStore.edit { prefs ->
            if (uriString == null) prefs.remove(Keys.SAVED_FOLDER_URI)
            else prefs[Keys.SAVED_FOLDER_URI] = uriString
        }
    }

    suspend fun setPanelVisibility(panel: String, visible: Boolean) {
        context.shadowDataStore.edit { prefs ->
            when (panel) {
                "quick" -> prefs[Keys.PANEL_QUICK] = visible
                "recent" -> prefs[Keys.PANEL_RECENT] = visible
                "apps" -> prefs[Keys.PANEL_APPS] = visible
                "workspace" -> prefs[Keys.PANEL_WORKSPACE] = visible
            }
        }
    }

    suspend fun resetAll() {
        context.shadowDataStore.edit { it.clear() }
    }
}
