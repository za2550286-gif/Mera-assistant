package com.example.assistant.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assistant.AppShortcut

private enum class MessageChannel(val label: String) {
    WHATSAPP("WhatsApp"),
    SMS("SMS")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlsHubScreen(
    isFlashlightOn: Boolean,
    isFlashAvailable: Boolean,
    isWifiConnected: Boolean,
    hasCallPermission: Boolean,
    supportedApps: List<AppShortcut>,
    draftedMessageText: String,
    isDraftingMessage: Boolean,
    onToggleFlashlight: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onPlacePhoneCall: (String, Boolean) -> Unit,
    onOpenApp: (String) -> Unit,
    onCloseApp: (String) -> Unit,
    onGoHome: () -> Unit,
    onUpdateDraftMessage: (String) -> Unit,
    onDraftWithAi: (channel: String, recipient: String, topic: String) -> Unit,
    onSendSms: (recipient: String, message: String) -> Unit,
    onSendWhatsApp: (recipient: String, message: String) -> Unit,
    onNavigateBackToAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBackToAssistant)

    var selectedChannel by rememberSaveable { mutableStateOf(MessageChannel.WHATSAPP) }
    var recipient by rememberSaveable { mutableStateOf("") }
    var aiTopic by rememberSaveable { mutableStateOf("") }
    var messageBody by rememberSaveable { mutableStateOf("") }
    var phoneCallNumber by rememberSaveable { mutableStateOf("") }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPlacePhoneCall(phoneCallNumber, granted)
    }

    LaunchedEffect(draftedMessageText) {
        if (draftedMessageText.isNotBlank()) {
            messageBody = draftedMessageText
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hardware Flashlight + Wi-Fi + Bluetooth
        item(key = "flashlight_card") {
            val cardColor by animateColorAsState(
                targetValue = if (isFlashlightOn) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                label = "flashlight_card_bg"
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isFlashlightOn) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isFlashlightOn) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = if (isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = stringResource(R.string.flashlight_title),
                                tint = if (isFlashlightOn) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(13.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.flashlight_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    !isFlashAvailable -> stringResource(R.string.flashlight_unavailable)
                                    isFlashlightOn -> stringResource(R.string.flashlight_on)
                                    else -> stringResource(R.string.flashlight_off)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isFlashlightOn) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Switch(
                        checked = isFlashlightOn,
                        onCheckedChange = { onToggleFlashlight() },
                        enabled = isFlashAvailable,
                        modifier = Modifier.testTag("flashlight_toggle_button")
                    )
                }
            }
        }

        // 2. Connectivity & Phone Call Card
        item(key = "connectivity_and_call") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hardware_connectivity_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenWifiSettings,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wifi_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = if (isWifiConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isWifiConnected) "Wi-Fi (متصل)" else "Wi-Fi سیٹنگز")
                        }

                        OutlinedButton(
                            onClick = onOpenBluetoothSettings,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bluetooth_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bluetooth")
                        }
                    }

                    Text(
                        text = stringResource(R.string.phone_call_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = phoneCallNumber,
                            onValueChange = { phoneCallNumber = it },
                            label = { Text("فون نمبر درج کریں") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phone_call_input")
                        )

                        Button(
                            onClick = {
                                if (phoneCallNumber.isNotBlank() && !hasCallPermission) {
                                    callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                } else {
                                    onPlacePhoneCall(phoneCallNumber, true)
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("phone_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("کال")
                        }
                    }
                }
            }
        }

        // 3. Apps Launcher & Closer Grid
        item(key = "apps_section") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.apps_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = onGoHome,
                            modifier = Modifier.testTag("go_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ہوم اسکرین")
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 2
                    ) {
                        supportedApps.forEach { app ->
                            AppControlTile(
                                app = app,
                                icon = iconForApp(app.id),
                                onOpen = { onOpenApp(app.id) },
                                onClose = { onCloseApp(app.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. SMS & WhatsApp Quick Composer
        item(key = "messaging_section") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.messaging_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MessageChannel.entries.forEach { channel ->
                            FilterChip(
                                selected = selectedChannel == channel,
                                onClick = { selectedChannel = channel },
                                label = { Text(channel.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (channel == MessageChannel.WHATSAPP) Icons.Rounded.Chat else Icons.Rounded.Sms,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("channel_chip_${channel.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = {
                            Text(
                                if (selectedChannel == MessageChannel.WHATSAPP) {
                                    "فون نمبر (اختیاری، مثلاً +923001234567)"
                                } else {
                                    "فون نمبر (مثلاً 03001234567)"
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_recipient_input")
                    )

                    OutlinedTextField(
                        value = aiTopic,
                        onValueChange = { aiTopic = it },
                        label = { Text("AI سے لکھوانے کا موضوع (مثلاً میٹنگ میں تاخیر کی معذرت)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_ai_topic_input")
                    )

                    OutlinedButton(
                        onClick = {
                            onDraftWithAi(selectedChannel.label, recipient, aiTopic)
                        },
                        enabled = !isDraftingMessage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_with_ai_button")
                    ) {
                        if (isDraftingMessage) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isDraftingMessage) "AI پیغام لکھ رہا ہے…" else "AI سے پیغام ٹائپ کروائیں")
                    }

                    OutlinedTextField(
                        value = messageBody,
                        onValueChange = {
                            messageBody = it
                            onUpdateDraftMessage(it)
                        },
                        label = { Text("پیغام کا متن") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_body_input")
                    )

                    Button(
                        onClick = {
                            if (selectedChannel == MessageChannel.WHATSAPP) {
                                onSendWhatsApp(recipient, messageBody)
                            } else {
                                onSendSms(recipient, messageBody)
                            }
                        },
                        enabled = messageBody.isNotBlank() || (selectedChannel == MessageChannel.WHATSAPP && recipient.isNotBlank()),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_message_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (selectedChannel == MessageChannel.WHATSAPP) {
                                "WhatsApp پر بھیجیں"
                            } else {
                                "SMS ایپ میں بھیجیں"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppControlTile(
    app: AppShortcut,
    icon: ImageVector,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = app.displayName,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = app.urduName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onOpen,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_app_${app.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("کھولیں", style = MaterialTheme.typography.labelLarge)
                }

                if (app.packageNames.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClose,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("close_app_${app.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close ${app.displayName}",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun iconForApp(id: String): ImageVector = when (id) {
    "whatsapp" -> Icons.Rounded.Chat
    "youtube" -> Icons.Rounded.PlayCircleOutline
    "chrome" -> Icons.Rounded.Public
    "settings" -> Icons.Rounded.Settings
    "camera" -> Icons.Rounded.CameraAlt
    "phone" -> Icons.Rounded.Phone
    else -> Icons.AutoMirrored.Rounded.OpenInNew
}
