package com.example.assistant

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.assistant.data.AssistantAction
import com.example.assistant.data.AssistantActionParser
import com.example.assistant.data.AssistantDatabase
import com.example.assistant.data.AssistantRepository
import com.example.assistant.data.ChatMessageEntity
import com.example.assistant.data.CodingLanguage
import com.example.assistant.data.CodingTaskMode
import com.example.assistant.data.PromptDefaults
import com.example.assistant.data.PromptPreferences
import com.example.assistant.data.ResponseLanguageMode
import com.example.assistant.data.SavedSnippetEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AssistantViewModel"

sealed interface ChatUiState {
    data object Idle : ChatUiState
    data object Loading : ChatUiState
    data class Streaming(val partialText: String) : ChatUiState
    data class Error(val message: String) : ChatUiState
}

sealed interface CodingUiState {
    data object Idle : CodingUiState
    data object Loading : CodingUiState
    data class Streaming(val partialText: String) : CodingUiState
    data class Success(val text: String) : CodingUiState
    data class Error(val message: String) : CodingUiState
}

enum class AssistantTab {
    ASSISTANT,
    CODING,
    CONTROLS,
    PROMPT
}

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AssistantDatabase.getInstance(application)
    private val chatDao = database.chatMessageDao()
    private val snippetDao = database.savedSnippetDao()
    private val preferences = PromptPreferences(application)
    private val repository = AssistantRepository()

    val deviceControlManager = DeviceControlManager(application)
    val messagingManager = MessagingManager(application)

    val messages: StateFlow<List<ChatMessageEntity>> = chatDao.observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedSnippets: StateFlow<List<SavedSnippetEntity>> = snippetDao.observeSnippets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val systemPrompt: StateFlow<String> = preferences.systemPrompt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PromptDefaults.DEFAULT_SYSTEM_PROMPT)

    val languageMode: StateFlow<ResponseLanguageMode> = preferences.languageMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResponseLanguageMode.AUTO)

    val autoExecuteFlashlight: StateFlow<Boolean> = preferences.autoExecuteFlashlight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val isFlashlightOn: StateFlow<Boolean> = deviceControlManager.isFlashlightOn
    val isFlashAvailable: StateFlow<Boolean> = deviceControlManager.isFlashAvailable

    private val _chatUiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val chatUiState: StateFlow<ChatUiState> = _chatUiState.asStateFlow()

    private val _codingUiState = MutableStateFlow<CodingUiState>(CodingUiState.Idle)
    val codingUiState: StateFlow<CodingUiState> = _codingUiState.asStateFlow()

    private val _activeTab = MutableStateFlow(AssistantTab.ASSISTANT)
    val activeTab: StateFlow<AssistantTab> = _activeTab.asStateFlow()

    private val _statusBanner = MutableStateFlow<ActionExecutionResult?>(null)
    val statusBanner: StateFlow<ActionExecutionResult?> = _statusBanner.asStateFlow()

    private val _isDraftingMessage = MutableStateFlow(false)
    val isDraftingMessage: StateFlow<Boolean> = _isDraftingMessage.asStateFlow()

    private val _draftedMessageText = MutableStateFlow("")
    val draftedMessageText: StateFlow<String> = _draftedMessageText.asStateFlow()

    private val _voiceLanguageTag = MutableStateFlow("ur-PK")
    val voiceLanguageTag: StateFlow<String> = _voiceLanguageTag.asStateFlow()

    fun selectTab(tab: AssistantTab) {
        _activeTab.value = tab
    }

    fun toggleVoiceLanguage() {
        _voiceLanguageTag.value = if (_voiceLanguageTag.value == "ur-PK") "en-US" else "ur-PK"
    }

    fun showNotice(message: String, success: Boolean = true) {
        _statusBanner.value = ActionExecutionResult(success = success, message = message)
    }

    fun dismissStatusBanner() {
        _statusBanner.value = null
    }

    fun dismissError() {
        if (_chatUiState.value is ChatUiState.Error) {
            _chatUiState.value = ChatUiState.Idle
        }
    }

    fun dismissCodingError() {
        if (_codingUiState.value is CodingUiState.Error) {
            _codingUiState.value = CodingUiState.Idle
        }
    }

    fun sendUserPrompt(rawPrompt: String, autoExecuteAction: Boolean = false) {
        val promptText = rawPrompt.trim()
        if (promptText.isBlank()) return
        if (_chatUiState.value is ChatUiState.Loading || _chatUiState.value is ChatUiState.Streaming) {
            return
        }

        viewModelScope.launch {
            val historySnapshot = messages.value
            chatDao.insertMessage(ChatMessageEntity(role = "user", text = promptText))
            _chatUiState.value = ChatUiState.Loading

            try {
                var latestRaw = ""
                repository.streamAssistantReply(
                    history = historySnapshot,
                    userMessage = promptText,
                    systemPrompt = systemPrompt.value,
                    languageMode = languageMode.value
                ).collect { accumulated ->
                    latestRaw = accumulated
                    val visible = AssistantActionParser.stripPartialForStreaming(accumulated)
                    if (visible.isNotBlank()) {
                        _chatUiState.value = ChatUiState.Streaming(visible)
                    }
                }

                val parsed = AssistantActionParser.parseCompletedReply(latestRaw)
                val finalDisplay = parsed.displayText.ifBlank {
                    "حکم موصول ہو گیا ہے۔"
                }

                chatDao.insertMessage(
                    ChatMessageEntity(
                        role = "model",
                        text = finalDisplay,
                        actionJson = parsed.action?.toJson()
                    )
                )
                _chatUiState.value = ChatUiState.Idle

                val action = parsed.action
                if (action != null) {
                    val shouldAutoRun = autoExecuteAction ||
                        (action is AssistantAction.Flashlight && autoExecuteFlashlight.value)
                    if (shouldAutoRun) {
                        executeAction(action)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant reply timed out", e)
                _chatUiState.value = ChatUiState.Error(
                    "جواب میں وقت زیادہ لگ گیا (Request timed out)۔ براہِ کرم دوبارہ کوشش کریں۔"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant inference failed", e)
                _chatUiState.value = ChatUiState.Error(
                    e.localizedMessage ?: "AI سروس سے رابطہ نہیں ہو سکا۔"
                )
            }
        }
    }

    fun runCodingRequest(
        codingLanguage: CodingLanguage,
        taskMode: CodingTaskMode,
        prompt: String,
        codeOrError: String
    ) {
        if (prompt.isBlank() && codeOrError.isBlank()) return
        if (_codingUiState.value is CodingUiState.Loading || _codingUiState.value is CodingUiState.Streaming) {
            return
        }

        viewModelScope.launch {
            _codingUiState.value = CodingUiState.Loading
            try {
                var latestText = ""
                repository.streamCodingAssistance(
                    codingLanguage = codingLanguage,
                    taskMode = taskMode,
                    prompt = prompt,
                    codeOrError = codeOrError,
                    systemPrompt = systemPrompt.value,
                    languageMode = languageMode.value
                ).collect { accumulated ->
                    latestText = accumulated
                    if (accumulated.isNotBlank()) {
                        _codingUiState.value = CodingUiState.Streaming(accumulated)
                    }
                }

                if (latestText.isNotBlank()) {
                    _codingUiState.value = CodingUiState.Success(latestText)
                } else {
                    _codingUiState.value = CodingUiState.Error("کوڈنگ اسسٹنٹ سے خالی جواب موصول ہوا۔")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coding request timed out", e)
                _codingUiState.value = CodingUiState.Error(
                    "کوڈنگ جواب میں وقت زیادہ لگ گیا (Timed out)۔ براہِ کرم دوبارہ کوشش کریں۔"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coding request failed", e)
                _codingUiState.value = CodingUiState.Error(
                    e.localizedMessage ?: "کوڈنگ اسسٹنٹ سے رابطہ نہیں ہو سکا۔"
                )
            }
        }
    }

    fun saveSnippet(title: String, language: String, code: String) {
        if (code.isBlank()) return
        viewModelScope.launch {
            snippetDao.insertSnippet(
                SavedSnippetEntity(
                    title = title.trim().ifBlank { "Saved Code" },
                    language = language.trim().ifBlank { "code" },
                    code = code
                )
            )
            _statusBanner.value = ActionExecutionResult(
                success = true,
                message = "کوڈ اسنیپٹ محفوظ کر لیا گیا ہے۔"
            )
        }
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch {
            snippetDao.deleteSnippet(id)
        }
    }

    fun executeAction(action: AssistantAction) {
        val result = when (action) {
            is AssistantAction.Flashlight -> deviceControlManager.setFlashlight(action.enabled)
            is AssistantAction.OpenApp -> deviceControlManager.openApp(action.appName)
            is AssistantAction.CloseApp -> deviceControlManager.openAppInfoToClose(action.appName)
            is AssistantAction.SendSms -> messagingManager.sendSms(action.recipient, action.message)
            is AssistantAction.SendWhatsApp -> messagingManager.sendWhatsApp(action.recipient, action.message)
            is AssistantAction.OpenWifiSettings -> deviceControlManager.openWifiSettings()
            is AssistantAction.OpenBluetoothSettings -> deviceControlManager.openBluetoothSettings()
            is AssistantAction.CallPhone -> deviceControlManager.placePhoneCall(action.number)
        }
        _statusBanner.value = result
    }

    fun toggleFlashlight() {
        _statusBanner.value = deviceControlManager.toggleFlashlight()
    }

    fun openWifiSettings() {
        _statusBanner.value = deviceControlManager.openWifiSettings()
    }

    fun openBluetoothSettings() {
        _statusBanner.value = deviceControlManager.openBluetoothSettings()
    }

    fun placePhoneCall(number: String, directCallIfPermitted: Boolean = true) {
        _statusBanner.value = deviceControlManager.placePhoneCall(number, directCallIfPermitted)
    }

    fun hasCallPhonePermission(): Boolean = deviceControlManager.hasCallPhonePermission()

    fun isWifiConnected(): Boolean = deviceControlManager.isWifiConnected()

    fun openApp(appQuery: String) {
        _statusBanner.value = deviceControlManager.openApp(appQuery)
    }

    fun closeApp(appQuery: String) {
        _statusBanner.value = deviceControlManager.openAppInfoToClose(appQuery)
    }

    fun goToHomeScreen() {
        _statusBanner.value = deviceControlManager.goToHomeScreen()
    }

    fun sendSms(recipient: String, message: String) {
        _statusBanner.value = messagingManager.sendSms(recipient, message)
    }

    fun sendWhatsApp(recipient: String, message: String) {
        _statusBanner.value = messagingManager.sendWhatsApp(recipient, message)
    }

    fun updateDraftedMessage(text: String) {
        _draftedMessageText.value = text
    }

    fun draftMessageWithAi(channel: String, recipient: String, topic: String) {
        val cleanTopic = topic.trim().ifBlank { "Greeting and asking how they are" }
        viewModelScope.launch {
            _isDraftingMessage.value = true
            try {
                val drafted = repository.draftMessageWithAi(
                    channel = channel,
                    recipientHint = recipient,
                    topic = cleanTopic,
                    systemPrompt = systemPrompt.value,
                    languageMode = languageMode.value
                )
                _draftedMessageText.value = drafted
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Message drafting timed out", e)
                _statusBanner.value = ActionExecutionResult(
                    success = false,
                    message = "پیغام تیار کرنے میں وقت زیادہ لگ گیا (Timed out)۔"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Message drafting failed", e)
                _statusBanner.value = ActionExecutionResult(
                    success = false,
                    message = e.localizedMessage ?: "AI پیغام تیار نہیں کر سکا۔"
                )
            } finally {
                _isDraftingMessage.value = false
            }
        }
    }

    fun saveSystemPrompt(prompt: String) {
        viewModelScope.launch {
            preferences.saveSystemPrompt(prompt)
            _statusBanner.value = ActionExecutionResult(
                success = true,
                message = "سسٹم پرامپٹ محفوظ کر دیا گیا ہے۔"
            )
        }
    }

    fun resetSystemPrompt() {
        viewModelScope.launch {
            preferences.resetSystemPrompt()
            _statusBanner.value = ActionExecutionResult(
                success = true,
                message = "اصل اردو سسٹم پرامپٹ بحال کر دیا گیا ہے۔"
            )
        }
    }

    fun setLanguageMode(mode: ResponseLanguageMode) {
        viewModelScope.launch {
            preferences.setLanguageMode(mode)
        }
    }

    fun setAutoExecuteFlashlight(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoExecuteFlashlight(enabled)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            chatDao.clearAll()
            _chatUiState.value = ChatUiState.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        deviceControlManager.release()
    }
}
