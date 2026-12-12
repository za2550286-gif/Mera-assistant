package com.example.assistant.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AssistantRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class CodingLanguage(val displayName: String, val extension: String) {
    KOTLIN("Kotlin", "kt"),
    PYTHON("Python", "py"),
    JAVA("Java", "java"),
    HTML_CSS("HTML/CSS", "html"),
    JAVASCRIPT("JavaScript", "js"),
    CPP("C++", "cpp"),
    SQL("SQL", "sql")
}

enum class CodingTaskMode(val urduLabel: String, val englishLabel: String, val directive: String) {
    GENERATE(
        urduLabel = "کوڈ لکھیں",
        englishLabel = "Generate",
        directive = "Write clean, production-ready, well-commented code that solves the user's request."
    ),
    FIX_ERRORS(
        urduLabel = "ایرر ٹھیک کریں",
        englishLabel = "Fix Errors",
        directive = "Diagnose all bugs, syntax issues, or runtime errors in the provided code/error trace, explain the root cause briefly, and provide the complete corrected code."
    ),
    EXPLAIN(
        urduLabel = "وضاحت کریں",
        englishLabel = "Explain",
        directive = "Explain clearly step by step how the provided code works, including time/space complexity and any edge cases."
    ),
    OPTIMIZE(
        urduLabel = "بہتر بنائیں",
        englishLabel = "Optimize",
        directive = "Refactor and optimize the code for readability, safety, and performance, then provide the improved code."
    )
}

class AssistantRepository {

    private fun buildSystemInstruction(
        userSystemPrompt: String,
        languageMode: ResponseLanguageMode
    ): Content = content {
        text(
            """
            $userSystemPrompt

            [Operational Rules]
            - Language preference: ${languageMode.instruction}
            - You have real Android device action integrations through this app.
            - Supported actions:
              1) Flashlight ON/OFF -> append [[ACTION|{"type":"FLASHLIGHT","state":true}]] or state:false
              2) Open App (WhatsApp, YouTube, Chrome, Settings, Camera, Phone) -> append [[ACTION|{"type":"OPEN_APP","app":"whatsapp"}]]
              3) Close App (opens App Info for Force Stop or returns Home) -> append [[ACTION|{"type":"CLOSE_APP","app":"youtube"}]]
              4) Open Wi-Fi Settings / Panel -> append [[ACTION|{"type":"WIFI_SETTINGS"}]]
              5) Open Bluetooth Settings -> append [[ACTION|{"type":"BLUETOOTH_SETTINGS"}]]
              6) Place Phone Call / Open Dialer -> append [[ACTION|{"type":"CALL_PHONE","number":"<phone or empty>"}]]
              7) Send SMS -> append [[ACTION|{"type":"SEND_SMS","recipient":"<phone or empty>","message":"<drafted message>"}]]
              8) Send WhatsApp -> append [[ACTION|{"type":"SEND_WHATSAPP","recipient":"<phone or empty>","message":"<drafted message>"}]]
            - When the user asks to perform one of those actions, give a concise, helpful confirmation in your reply and include AT MOST ONE [[ACTION|{...}]] tag on the very last line with valid JSON.
            - For programming/coding requests, provide clean, accurate, well-explained code inside fenced markdown code blocks (e.g., ```kotlin ... ```). Do NOT append an [[ACTION|...]] tag for pure coding or Q&A replies.
            - Never claim to have silently killed another app; explain if needed that Android opens App Info to force-stop or returns to the Home screen.
            """.trimIndent()
        )
    }

    private fun createModel(
        modelName: String,
        thinkingLevelValue: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelValue
            }
        },
        systemInstruction = systemInstruction
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        systemInstruction: Content,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary by lazy {
            createModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction)
        }
        val fallback by lazy {
            createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction)
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamAssistantReply(
        history: List<ChatMessageEntity>,
        userMessage: String,
        systemPrompt: String,
        languageMode: ResponseLanguageMode
    ): Flow<String> = flow {
        val sysInstruction = buildSystemInstruction(systemPrompt, languageMode)
        val geminiHistory = history.takeLast(16).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }

        val fullText = runWithFallback(sysInstruction) { model ->
            val chat = model.startChat(history = geminiHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("ماڈل کی جانب سے کوئی جواب موصول نہیں ہوا (Empty response).")
        }
    }

    fun streamCodingAssistance(
        codingLanguage: CodingLanguage,
        taskMode: CodingTaskMode,
        prompt: String,
        codeOrError: String,
        systemPrompt: String,
        languageMode: ResponseLanguageMode
    ): Flow<String> = flow {
        val sysInstruction = content {
            text(
                """
                $systemPrompt
                You are a senior software engineer and coding mentor inside Mera Assistant's Professional Coding Studio.
                - Explanation language preference: ${languageMode.instruction}
                - Target programming language: ${codingLanguage.displayName}.
                - Task mode: ${taskMode.englishLabel} — ${taskMode.directive}
                - Always place code inside properly tagged markdown fenced blocks like ```${codingLanguage.extension} ... ``` so the user can copy or save it in one tap.
                - Never include [[ACTION|...]] tags in Coding Studio responses.
                """.trimIndent()
            )
        }

        val userPrompt = buildString {
            appendLine("Language: ${codingLanguage.displayName}")
            appendLine("Task: ${taskMode.englishLabel}")
            if (prompt.isNotBlank()) {
                appendLine("Request:")
                appendLine(prompt.trim())
            }
            if (codeOrError.isNotBlank()) {
                appendLine()
                appendLine("Code / Error Input:")
                appendLine("```")
                appendLine(codeOrError.trim())
                appendLine("```")
            }
        }

        val fullText = runWithFallback(sysInstruction) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("کوڈنگ اسسٹنٹ سے کوئی جواب موصول نہیں ہوا (Empty response).")
        }
    }

    suspend fun draftMessageWithAi(
        channel: String,
        recipientHint: String,
        topic: String,
        systemPrompt: String,
        languageMode: ResponseLanguageMode
    ): String {
        val sysInstruction = content {
            text(
                """
                $systemPrompt
                ${languageMode.instruction}
                Write ONLY the ready-to-send message body text without quotes, labels, or explanations. Keep it natural, polite, and concise.
                """.trimIndent()
            )
        }

        val prompt = buildString {
            append("Draft a $channel message")
            if (recipientHint.isNotBlank()) {
                append(" to $recipientHint")
            }
            append(" about: $topic")
        }

        val draft = runWithFallback(sysInstruction) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }

        if (draft.isBlank()) {
            throw IllegalStateException("پیغام تیار نہیں ہو سکا (Empty draft).")
        }
        return draft
    }
}
