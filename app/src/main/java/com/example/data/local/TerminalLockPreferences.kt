package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lockDataStore: DataStore<Preferences> by preferencesDataStore(name = "aaisha_lock_prefs")

data class TerminalLockConfig(
    val lockEnabled: Boolean = true,
    val authMethod: String = "password", // pattern | pin | password | face | voice
    val username: String = DEFAULT_USERNAME,
    val password: String = DEFAULT_PASSWORD,
    val pin: String = DEFAULT_PIN,
    val pattern: String = DEFAULT_PATTERN,
    val voicePhrase: String = DEFAULT_VOICE_PHRASE,
    val voiceMode: String = "phrase_mic", // phrase_mic | voice_pass | voice_command
    val faceEnrolled: Boolean = false,
    val faceEnrolledAtLabel: String = "",
    val rememberPassword: Boolean = false,
    val rememberedUsername: String = "",
    val savedPassword: String = ""
) {
    companion object {
        const val DEFAULT_USERNAME = "admin"
        const val DEFAULT_PASSWORD = "admin"
        const val DEFAULT_PIN = "1234"
        const val DEFAULT_PATTERN = "0-1-2"
        const val DEFAULT_VOICE_PHRASE = "عائشة سوفت"
    }
}

class TerminalLockPreferences(private val context: Context) {

    private object Keys {
        val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
        val AUTH_METHOD = stringPreferencesKey("auth_method")
        val USERNAME = stringPreferencesKey("auth_username")
        val PASSWORD = stringPreferencesKey("auth_password")
        val PIN = stringPreferencesKey("auth_pin")
        val PATTERN = stringPreferencesKey("auth_pattern")
        val VOICE_PHRASE = stringPreferencesKey("auth_voice_phrase")
        val VOICE_MODE = stringPreferencesKey("auth_voice_mode")
        val FACE_ENROLLED = booleanPreferencesKey("auth_face_enrolled")
        val FACE_ENROLLED_AT = stringPreferencesKey("auth_face_enrolled_at")
        val REMEMBER_PASSWORD = booleanPreferencesKey("auth_remember_password")
        val REMEMBERED_USERNAME = stringPreferencesKey("auth_remembered_username")
        val SAVED_PASSWORD = stringPreferencesKey("auth_saved_password")
    }

    val lockConfig: Flow<TerminalLockConfig> = context.lockDataStore.data.map { prefs ->
        TerminalLockConfig(
            lockEnabled = prefs[Keys.LOCK_ENABLED] ?: true,
            authMethod = prefs[Keys.AUTH_METHOD] ?: "password",
            username = prefs[Keys.USERNAME] ?: TerminalLockConfig.DEFAULT_USERNAME,
            password = prefs[Keys.PASSWORD] ?: TerminalLockConfig.DEFAULT_PASSWORD,
            pin = prefs[Keys.PIN] ?: TerminalLockConfig.DEFAULT_PIN,
            pattern = prefs[Keys.PATTERN] ?: TerminalLockConfig.DEFAULT_PATTERN,
            voicePhrase = prefs[Keys.VOICE_PHRASE] ?: TerminalLockConfig.DEFAULT_VOICE_PHRASE,
            voiceMode = prefs[Keys.VOICE_MODE] ?: "phrase_mic",
            faceEnrolled = prefs[Keys.FACE_ENROLLED] ?: false,
            faceEnrolledAtLabel = prefs[Keys.FACE_ENROLLED_AT] ?: "",
            rememberPassword = prefs[Keys.REMEMBER_PASSWORD] ?: false,
            rememberedUsername = prefs[Keys.REMEMBERED_USERNAME] ?: "",
            savedPassword = prefs[Keys.SAVED_PASSWORD] ?: ""
        )
    }

    suspend fun setLockEnabled(enabled: Boolean) {
        context.lockDataStore.edit { it[Keys.LOCK_ENABLED] = enabled }
    }

    suspend fun setAuthMethod(method: String) {
        context.lockDataStore.edit { it[Keys.AUTH_METHOD] = method }
    }

    suspend fun saveRememberedLogin(remember: Boolean, username: String, password: String) {
        context.lockDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_PASSWORD] = remember
            if (remember) {
                prefs[Keys.REMEMBERED_USERNAME] = username.trim()
                prefs[Keys.SAVED_PASSWORD] = password
            } else {
                prefs[Keys.REMEMBERED_USERNAME] = ""
                prefs[Keys.SAVED_PASSWORD] = ""
            }
        }
    }

    suspend fun updateVoiceSettings(voiceMode: String, voicePhrase: String) {
        context.lockDataStore.edit { prefs ->
            prefs[Keys.VOICE_MODE] = voiceMode
            if (voicePhrase.isNotBlank()) {
                prefs[Keys.VOICE_PHRASE] = voicePhrase.trim()
            }
        }
    }

    suspend fun enrollFacePrint(timestampLabel: String) {
        context.lockDataStore.edit { prefs ->
            prefs[Keys.FACE_ENROLLED] = true
            prefs[Keys.FACE_ENROLLED_AT] = timestampLabel
        }
    }

    suspend fun updateCredentials(
        method: String,
        username: String? = null,
        password: String? = null,
        pin: String? = null,
        pattern: String? = null,
        voicePhrase: String? = null
    ) {
        context.lockDataStore.edit { prefs ->
            prefs[Keys.AUTH_METHOD] = method
            if (!username.isNullOrBlank()) prefs[Keys.USERNAME] = username.trim()
            if (!password.isNullOrBlank()) prefs[Keys.PASSWORD] = password
            if (!pin.isNullOrBlank()) prefs[Keys.PIN] = pin.trim()
            if (!pattern.isNullOrBlank()) prefs[Keys.PATTERN] = pattern.trim()
            if (!voicePhrase.isNullOrBlank()) prefs[Keys.VOICE_PHRASE] = voicePhrase.trim()
        }
    }
}
