package com.example.assistant.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.assistantDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "assistant_settings"
)

enum class ResponseLanguageMode(val labelUrdu: String, val labelEnglish: String, val instruction: String) {
    AUTO(
        labelUrdu = "خودکار (اردو / English)",
        labelEnglish = "Auto Match",
        instruction = "Reply in the same language the user uses (Urdu script for Urdu queries, English for English queries, or natural Roman Urdu if they write in Roman Urdu)."
    ),
    URDU(
        labelUrdu = "صرف اردو",
        labelEnglish = "Urdu Primary",
        instruction = "Always reply primarily in clear, natural Urdu script (keep programming code blocks and technical identifiers in English/monospace)."
    ),
    ENGLISH(
        labelUrdu = "انگریزی (English)",
        labelEnglish = "English Primary",
        instruction = "Reply primarily in clear, concise English."
    )
}

object PromptDefaults {
    val DEFAULT_SYSTEM_PROMPT = """
        تم میرے موبائل کے پرسنل اسسٹنٹ ہو۔ تمہارا کام درج ذیل ہدایات پر عمل کرنا ہے:
        ہارڈویئر اور ایپس: فلیش لائٹ کو کنٹرول کرو، ایپس کو کھولو یا بند کرو (بشمول واٹس ایپ اور یوٹیوب)۔
        میسجنگ: ایس ایم ایس اور واٹس ایپ پر پیغامات ٹائپ کرو اور بھیجو۔
        کوڈنگ: پروگرامنگ اور کوڈنگ میں میری معاونت کرو۔
    """.trimIndent()
}

class PromptPreferences(private val context: Context) {

    private object Keys {
        val SYSTEM_PROMPT = stringPreferencesKey("system_prompt")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val AUTO_FLASHLIGHT = booleanPreferencesKey("auto_flashlight")
    }

    val systemPrompt: Flow<String> = context.assistantDataStore.data.map { prefs ->
        prefs[Keys.SYSTEM_PROMPT]?.takeIf { it.isNotBlank() } ?: PromptDefaults.DEFAULT_SYSTEM_PROMPT
    }

    val languageMode: Flow<ResponseLanguageMode> = context.assistantDataStore.data.map { prefs ->
        val raw = prefs[Keys.LANGUAGE_MODE]
        ResponseLanguageMode.entries.firstOrNull { it.name == raw } ?: ResponseLanguageMode.AUTO
    }

    val autoExecuteFlashlight: Flow<Boolean> = context.assistantDataStore.data.map { prefs ->
        prefs[Keys.AUTO_FLASHLIGHT] ?: true
    }

    suspend fun saveSystemPrompt(prompt: String) {
        context.assistantDataStore.edit { prefs ->
            prefs[Keys.SYSTEM_PROMPT] = prompt.trim().ifBlank { PromptDefaults.DEFAULT_SYSTEM_PROMPT }
        }
    }

    suspend fun resetSystemPrompt() {
        context.assistantDataStore.edit { prefs ->
            prefs[Keys.SYSTEM_PROMPT] = PromptDefaults.DEFAULT_SYSTEM_PROMPT
        }
    }

    suspend fun setLanguageMode(mode: ResponseLanguageMode) {
        context.assistantDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_MODE] = mode.name
        }
    }

    suspend fun setAutoExecuteFlashlight(enabled: Boolean) {
        context.assistantDataStore.edit { prefs ->
            prefs[Keys.AUTO_FLASHLIGHT] = enabled
        }
    }
}
