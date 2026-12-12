package com.example.assistant.data

import org.json.JSONObject

sealed interface AssistantAction {
    data class Flashlight(val enabled: Boolean) : AssistantAction
    data class OpenApp(val appName: String) : AssistantAction
    data class CloseApp(val appName: String) : AssistantAction
    data class SendSms(val recipient: String, val message: String) : AssistantAction
    data class SendWhatsApp(val recipient: String, val message: String) : AssistantAction
    data object OpenWifiSettings : AssistantAction
    data object OpenBluetoothSettings : AssistantAction
    data class CallPhone(val number: String) : AssistantAction

    fun toJson(): String {
        val obj = JSONObject()
        when (this) {
            is Flashlight -> {
                obj.put("type", "FLASHLIGHT")
                obj.put("state", enabled)
            }
            is OpenApp -> {
                obj.put("type", "OPEN_APP")
                obj.put("app", appName)
            }
            is CloseApp -> {
                obj.put("type", "CLOSE_APP")
                obj.put("app", appName)
            }
            is SendSms -> {
                obj.put("type", "SEND_SMS")
                obj.put("recipient", recipient)
                obj.put("message", message)
            }
            is SendWhatsApp -> {
                obj.put("type", "SEND_WHATSAPP")
                obj.put("recipient", recipient)
                obj.put("message", message)
            }
            is OpenWifiSettings -> {
                obj.put("type", "WIFI_SETTINGS")
            }
            is OpenBluetoothSettings -> {
                obj.put("type", "BLUETOOTH_SETTINGS")
            }
            is CallPhone -> {
                obj.put("type", "CALL_PHONE")
                obj.put("number", number)
            }
        }
        return obj.toString()
    }
}

object AssistantActionParser {
    private val DIRECTIVE_REGEX = Regex("\\[\\[ACTION\\|(\\{.*?\\})\\]\\]", RegexOption.DOT_MATCHES_ALL)
    private const val MARKER_PREFIX = "[[ACTION"

    data class ParsedReply(
        val displayText: String,
        val action: AssistantAction?
    )

    fun stripPartialForStreaming(raw: String): String {
        val fullStripped = DIRECTIVE_REGEX.replace(raw, "")
        val idx = fullStripped.indexOf(MARKER_PREFIX)
        val clean = if (idx >= 0) fullStripped.substring(0, idx) else fullStripped
        return clean.trimEnd()
    }

    fun parseCompletedReply(raw: String): ParsedReply {
        val match = DIRECTIVE_REGEX.find(raw)
        val action = match?.groupValues?.getOrNull(1)?.let { parseJson(it) }
        val display = DIRECTIVE_REGEX.replace(raw, "").trim()
        return ParsedReply(displayText = display, action = action)
    }

    fun parseJson(jsonString: String?): AssistantAction? {
        if (jsonString.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(jsonString)
            when (obj.optString("type").uppercase()) {
                "FLASHLIGHT" -> AssistantAction.Flashlight(obj.optBoolean("state", true))
                "OPEN_APP" -> {
                    val app = obj.optString("app").trim()
                    if (app.isNotEmpty()) AssistantAction.OpenApp(app) else null
                }
                "CLOSE_APP" -> {
                    val app = obj.optString("app").trim()
                    if (app.isNotEmpty()) AssistantAction.CloseApp(app) else null
                }
                "SEND_SMS" -> AssistantAction.SendSms(
                    recipient = obj.optString("recipient").trim(),
                    message = obj.optString("message").trim()
                )
                "SEND_WHATSAPP" -> AssistantAction.SendWhatsApp(
                    recipient = obj.optString("recipient").trim(),
                    message = obj.optString("message").trim()
                )
                "WIFI_SETTINGS" -> AssistantAction.OpenWifiSettings
                "BLUETOOTH_SETTINGS" -> AssistantAction.OpenBluetoothSettings
                "CALL_PHONE" -> AssistantAction.CallPhone(
                    number = obj.optString("number").trim()
                )
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}
