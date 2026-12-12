package com.example.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

private const val TAG = "MessagingManager"

class MessagingManager(private val context: Context) {

    fun sendSms(recipient: String, message: String): ActionExecutionResult {
        val cleanRecipient = recipient.trim()
        val cleanMessage = message.trim()
        if (cleanMessage.isBlank()) {
            return ActionExecutionResult(
                success = false,
                message = "براہِ کرم SMS بھیجنے کے لیے پیغام درج کریں۔"
            )
        }
        val uri = if (cleanRecipient.isNotEmpty()) {
            Uri.parse("smsto:${Uri.encode(cleanRecipient)}")
        } else {
            Uri.parse("smsto:")
        }
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", cleanMessage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            ActionExecutionResult(
                success = true,
                message = "SMS ایپ پیغام کے ساتھ کھول دی گئی ہے — بھیجنے کے لیے Send دبائیں۔"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open SMS app", e)
            ActionExecutionResult(
                success = false,
                message = "SMS ایپ دستیاب نہیں ہے: ${e.localizedMessage ?: "No SMS handler"}"
            )
        }
    }

    fun sendWhatsApp(recipient: String, message: String): ActionExecutionResult {
        val cleanMessage = message.trim()
        val normalizedPhone = normalizeWhatsAppPhone(recipient)

        if (cleanMessage.isBlank() && normalizedPhone.isBlank()) {
            return ActionExecutionResult(
                success = false,
                message = "براہِ کرم WhatsApp پیغام یا فون نمبر درج کریں۔"
            )
        }

        // Case 1: Specific phone number provided -> open direct chat via wa.me / api.whatsapp.com
        if (normalizedPhone.isNotBlank()) {
            val url = "https://api.whatsapp.com/send?phone=$normalizedPhone&text=${Uri.encode(cleanMessage)}"
            val whatsappIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(whatsappIntent)
                return ActionExecutionResult(
                    success = true,
                    message = "WhatsApp چیٹ پیغام کے ساتھ کھولی جا رہی ہے۔"
                )
            } catch (_: Exception) {
                // Fallback to WhatsApp Business or browser handler
                val genericIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return try {
                    context.startActivity(genericIntent)
                    ActionExecutionResult(
                        success = true,
                        message = "WhatsApp لنک کھولا جا رہا ہے۔"
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to open WhatsApp chat URL", e)
                    ActionExecutionResult(
                        success = false,
                        message = "WhatsApp کھولنے میں مسئلہ آیا: ${e.localizedMessage ?: "Unavailable"}"
                    )
                }
            }
        }

        // Case 2: No phone number -> open WhatsApp contact picker with drafted message
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, cleanMessage)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(shareIntent)
            ActionExecutionResult(
                success = true,
                message = "WhatsApp کھل گیا ہے — رابطہ منتخب کر کے پیغام بھیجیں۔"
            )
        } catch (_: Exception) {
            val chooserIntent = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, cleanMessage)
                },
                "WhatsApp یا میسجنگ ایپ منتخب کریں"
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(chooserIntent)
                ActionExecutionResult(
                    success = true,
                    message = "شیئر مینو کھولا گیا ہے تاکہ آپ پیغام بھیج سکیں۔"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to launch WhatsApp share intent", e)
                ActionExecutionResult(
                    success = false,
                    message = "WhatsApp اس ڈیوائس پر انسٹال نہیں ہے۔"
                )
            }
        }
    }

    private fun normalizeWhatsAppPhone(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        if (digitsOnly.isBlank()) return ""
        // Convert common local 03XXXXXXXXX format to international 923XXXXXXXXX while preserving explicit country codes.
        return if (digitsOnly.startsWith("03") && digitsOnly.length == 11) {
            "92" + digitsOnly.drop(1)
        } else {
            digitsOnly
        }
    }
}
