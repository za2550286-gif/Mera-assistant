package com.example.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "DeviceControlManager"

data class AppShortcut(
    val id: String,
    val displayName: String,
    val urduName: String,
    val packageNames: List<String>,
    val fallbackUrl: String? = null,
    val fallbackAction: String? = null
)

data class ActionExecutionResult(
    val success: Boolean,
    val message: String
)

class DeviceControlManager(private val context: Context) {

    private val cameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val torchCameraId: String? = findTorchCameraId()

    private val _isFlashAvailable = MutableStateFlow(torchCameraId != null)
    val isFlashAvailable: StateFlow<Boolean> = _isFlashAvailable.asStateFlow()

    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _isFlashlightOn.value = enabled
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) {
                _isFlashlightOn.value = false
            }
        }
    }

    init {
        if (torchCameraId != null) {
            try {
                cameraManager?.registerTorchCallback(
                    torchCallback,
                    Handler(Looper.getMainLooper())
                )
            } catch (e: Exception) {
                Log.w(TAG, "Unable to register TorchCallback", e)
            }
        }
    }

    fun release() {
        try {
            cameraManager?.unregisterTorchCallback(torchCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to unregister TorchCallback", e)
        }
    }

    fun isWifiConnected(): Boolean {
        val cm = connectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun findTorchCameraId(): String? {
        val manager = cameraManager ?: return null
        return try {
            manager.cameraIdList.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query camera flash hardware", e)
            null
        }
    }

    fun setFlashlight(enabled: Boolean): ActionExecutionResult {
        val manager = cameraManager
        val camId = torchCameraId
        if (manager == null || camId == null) {
            _isFlashAvailable.value = false
            return ActionExecutionResult(
                success = false,
                message = "اس ڈیوائس پر فلیش لائٹ دستیاب نہیں ہے (Flashlight hardware unavailable)۔"
            )
        }
        return try {
            manager.setTorchMode(camId, enabled)
            _isFlashlightOn.value = enabled
            ActionExecutionResult(
                success = true,
                message = if (enabled) {
                    "فلیش لائٹ آن کر دی گئی ہے (Flashlight ON)۔"
                } else {
                    "فلیش لائٹ بند کر دی گئی ہے (Flashlight OFF)۔"
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle flashlight", e)
            ActionExecutionResult(
                success = false,
                message = "فلیش لائٹ کنٹرول کرنے میں مسئلہ آیا: ${e.localizedMessage ?: "Camera error"}"
            )
        }
    }

    fun toggleFlashlight(): ActionExecutionResult = setFlashlight(!_isFlashlightOn.value)

    fun openWifiSettings(): ActionExecutionResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val panelIntent = Intent(Settings.Panel.ACTION_WIFI)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(panelIntent)
                return ActionExecutionResult(
                    success = true,
                    message = "وائی فائی (Wi-Fi) کنٹرول پینل کھولا جا رہا ہے۔"
                )
            } catch (_: Exception) {
                // Fall back to standard Wi-Fi settings activity
            }
        }
        val settingsIntent = Intent(Settings.ACTION_WIFI_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startActivitySafely(
            settingsIntent,
            "وائی فائی (Wi-Fi) سیٹنگز کھولی جا رہی ہیں۔"
        )
    }

    fun openBluetoothSettings(): ActionExecutionResult {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startActivitySafely(
            intent,
            "بلوٹوتھ (Bluetooth) سیٹنگز کھولی جا رہی ہیں۔"
        )
    }

    fun hasCallPhonePermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CALL_PHONE
    ) == PackageManager.PERMISSION_GRANTED

    fun placePhoneCall(phoneNumber: String, directCallIfPermitted: Boolean = true): ActionExecutionResult {
        val cleaned = phoneNumber.trim()
        if (cleaned.isBlank()) {
            val dialIntent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startActivitySafely(dialIntent, "فون ڈائلر کھولا جا رہا ہے۔")
        }

        val telUri = Uri.parse("tel:${Uri.encode(cleaned)}")
        if (directCallIfPermitted && hasCallPhonePermission()) {
            val callIntent = Intent(Intent.ACTION_CALL, telUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(callIntent)
                return ActionExecutionResult(
                    success = true,
                    message = "$cleaned پر براہِ راست کال ملائی جا رہی ہے۔"
                )
            } catch (e: SecurityException) {
                Log.w(TAG, "CALL_PHONE rejected at runtime; falling back to ACTION_DIAL", e)
            } catch (e: Exception) {
                Log.w(TAG, "ACTION_CALL failed; falling back to ACTION_DIAL", e)
            }
        }

        val dialIntent = Intent(Intent.ACTION_DIAL, telUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startActivitySafely(
            dialIntent,
            "$cleaned نمبر ڈائلر میں کھول دیا گیا ہے۔"
        )
    }

    val supportedApps: List<AppShortcut> = listOf(
        AppShortcut(
            id = "whatsapp",
            displayName = "WhatsApp",
            urduName = "واٹس ایپ",
            packageNames = listOf("com.whatsapp", "com.whatsapp.w4b"),
            fallbackUrl = "https://web.whatsapp.com"
        ),
        AppShortcut(
            id = "youtube",
            displayName = "YouTube",
            urduName = "یوٹیوب",
            packageNames = listOf("com.google.android.youtube"),
            fallbackUrl = "https://www.youtube.com"
        ),
        AppShortcut(
            id = "chrome",
            displayName = "Chrome",
            urduName = "کروم براؤزر",
            packageNames = listOf("com.android.chrome"),
            fallbackUrl = "https://www.google.com"
        ),
        AppShortcut(
            id = "settings",
            displayName = "Settings",
            urduName = "سیٹنگز",
            packageNames = listOf("com.android.settings"),
            fallbackAction = Settings.ACTION_SETTINGS
        ),
        AppShortcut(
            id = "camera",
            displayName = "Camera",
            urduName = "کیمرہ",
            packageNames = emptyList(),
            fallbackAction = MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
        ),
        AppShortcut(
            id = "phone",
            displayName = "Phone",
            urduName = "فون ڈائلر",
            packageNames = emptyList(),
            fallbackAction = Intent.ACTION_DIAL
        )
    )

    fun resolveShortcut(appQuery: String): AppShortcut? {
        val normalized = appQuery.trim().lowercase()
        return when {
            "whatsapp" in normalized || "واٹس" in normalized || "wa" == normalized ->
                supportedApps.first { it.id == "whatsapp" }
            "youtube" in normalized || "یوٹیوب" in normalized || "yt" == normalized ->
                supportedApps.first { it.id == "youtube" }
            "chrome" in normalized || "browser" in normalized || "کروم" in normalized ->
                supportedApps.first { it.id == "chrome" }
            "setting" in normalized || "سیٹنگ" in normalized ->
                supportedApps.first { it.id == "settings" }
            "camera" in normalized || "کیمرہ" in normalized ->
                supportedApps.first { it.id == "camera" }
            "phone" in normalized || "dial" in normalized || "فون" in normalized || "کال" in normalized ->
                supportedApps.first { it.id == "phone" }
            else -> supportedApps.firstOrNull {
                it.id == normalized || it.displayName.lowercase() == normalized
            }
        }
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            true
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openApp(appQuery: String): ActionExecutionResult {
        val shortcut = resolveShortcut(appQuery)
        val pm = context.packageManager

        if (shortcut != null) {
            for (pkg in shortcut.packageNames) {
                val launchIntent = pm.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    return startActivitySafely(
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        "${shortcut.urduName} (${shortcut.displayName}) کھولی جا رہی ہے۔"
                    )
                }
            }
            if (shortcut.fallbackAction != null) {
                val actionIntent = Intent(shortcut.fallbackAction)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return startActivitySafely(
                    actionIntent,
                    "${shortcut.urduName} (${shortcut.displayName}) کھولی جا رہی ہے۔"
                )
            }
            if (shortcut.fallbackUrl != null) {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(shortcut.fallbackUrl))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return startActivitySafely(
                    webIntent,
                    "${shortcut.displayName} ایپ انسٹال نہیں ملی، براؤزر میں کھولا جا رہا ہے۔"
                )
            }
        }

        return ActionExecutionResult(
            success = false,
            message = "\"$appQuery\" ایپ اس ڈیوائس پر نہیں ملی۔ براہِ کرم ایپ کا نام چیک کریں۔"
        )
    }

    fun openAppInfoToClose(appQuery: String): ActionExecutionResult {
        val shortcut = resolveShortcut(appQuery)
        val installedPkg = shortcut?.packageNames?.firstOrNull { isPackageInstalled(it) }
            ?: shortcut?.packageNames?.firstOrNull()

        if (installedPkg != null && isPackageInstalled(installedPkg)) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", installedPkg, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return startActivitySafely(
                intent,
                "${shortcut?.urduName ?: appQuery} کی سیٹنگز کھولی جا رہی ہیں — بند کرنے کے لیے 'Force Stop' دبائیں۔"
            )
        }

        return goToHomeScreen()
    }

    fun goToHomeScreen(): ActionExecutionResult {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(
            homeIntent,
            "موجودہ ایپ سے باہر نکل کر ہوم اسکرین پر جا رہے ہیں۔"
        )
    }

    private fun startActivitySafely(intent: Intent, successMessage: String): ActionExecutionResult {
        return try {
            context.startActivity(intent)
            ActionExecutionResult(success = true, message = successMessage)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch intent: $intent", e)
            ActionExecutionResult(
                success = false,
                message = "ایپ لانچ نہیں ہو سکی: ${e.localizedMessage ?: "No handler found"}"
            )
        }
    }
}
