package com.example.assistant.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.assistant.ActionExecutionResult
import com.example.assistant.AssistantTab
import com.example.assistant.AssistantViewModel
import com.example.assistant.ui.screens.AssistantChatScreen
import com.example.assistant.ui.screens.CodingStudioScreen
import com.example.assistant.ui.screens.ControlsHubScreen
import com.example.assistant.ui.screens.PromptStudioScreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeraAssistantApp(
    viewModel: AssistantViewModel = viewModel()
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val savedSnippets by viewModel.savedSnippets.collectAsStateWithLifecycle()
    val chatUiState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val codingUiState by viewModel.codingUiState.collectAsStateWithLifecycle()
    val isFlashlightOn by viewModel.isFlashlightOn.collectAsStateWithLifecycle()
    val isFlashAvailable by viewModel.isFlashAvailable.collectAsStateWithLifecycle()
    val systemPrompt by viewModel.systemPrompt.collectAsStateWithLifecycle()
    val languageMode by viewModel.languageMode.collectAsStateWithLifecycle()
    val autoExecuteFlashlight by viewModel.autoExecuteFlashlight.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isDraftingMessage by viewModel.isDraftingMessage.collectAsStateWithLifecycle()
    val draftedMessageText by viewModel.draftedMessageText.collectAsStateWithLifecycle()
    val voiceLanguageTag by viewModel.voiceLanguageTag.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3_500)
            viewModel.dismissStatusBanner()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        Image(
                            painter = painterResource(id = R.drawable.ic_assistant_logo_1797070288954),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.assistant_subtitle),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = { viewModel.toggleFlashlight() },
                            enabled = isFlashAvailable,
                            shape = RoundedCornerShape(50),
                            color = if (isFlashlightOn) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isFlashlightOn) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(end = 4.dp)
                                .testTag("topbar_flashlight_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                    contentDescription = stringResource(R.string.flashlight_title),
                                    tint = if (isFlashlightOn) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isFlashlightOn) "ON" else "OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFlashlightOn) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        if (activeTab == AssistantTab.ASSISTANT && messages.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.clearChatHistory() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = stringResource(R.string.clear_chat),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AssistantTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        AssistantTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                    ) {
                        AnimatedVisibility(visible = statusBanner != null) {
                            statusBanner?.let { banner ->
                                ActionStatusBanner(
                                    result = banner,
                                    onDismiss = { viewModel.dismissStatusBanner() }
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (activeTab) {
                                AssistantTab.ASSISTANT -> AssistantChatScreen(
                                    messages = messages,
                                    chatUiState = chatUiState,
                                    isFlashlightOn = isFlashlightOn,
                                    voiceLanguageTag = voiceLanguageTag,
                                    onToggleVoiceLanguage = viewModel::toggleVoiceLanguage,
                                    onSendPrompt = viewModel::sendUserPrompt,
                                    onExecuteAction = viewModel::executeAction,
                                    onSaveCode = viewModel::saveSnippet,
                                    onGoHome = viewModel::goToHomeScreen,
                                    onDismissError = viewModel::dismissError,
                                    onVoiceUnavailable = {
                                        viewModel.showNotice(
                                            "اس ڈیوائس پر وائس ریکگنیشن سروس دستیاب نہیں ہے۔",
                                            success = false
                                        )
                                    }
                                )

                                AssistantTab.CODING -> CodingStudioScreen(
                                    codingUiState = codingUiState,
                                    savedSnippets = savedSnippets,
                                    onRunCodingRequest = viewModel::runCodingRequest,
                                    onSaveSnippet = viewModel::saveSnippet,
                                    onDeleteSnippet = viewModel::deleteSnippet,
                                    onDismissCodingError = viewModel::dismissCodingError,
                                    onExportNotice = { msg -> viewModel.showNotice(msg) },
                                    onNavigateBackToAssistant = {
                                        viewModel.selectTab(AssistantTab.ASSISTANT)
                                    }
                                )

                                AssistantTab.CONTROLS -> ControlsHubScreen(
                                    isFlashlightOn = isFlashlightOn,
                                    isFlashAvailable = isFlashAvailable,
                                    isWifiConnected = viewModel.isWifiConnected(),
                                    hasCallPermission = viewModel.hasCallPhonePermission(),
                                    supportedApps = viewModel.deviceControlManager.supportedApps,
                                    draftedMessageText = draftedMessageText,
                                    isDraftingMessage = isDraftingMessage,
                                    onToggleFlashlight = viewModel::toggleFlashlight,
                                    onOpenWifiSettings = viewModel::openWifiSettings,
                                    onOpenBluetoothSettings = viewModel::openBluetoothSettings,
                                    onPlacePhoneCall = viewModel::placePhoneCall,
                                    onOpenApp = viewModel::openApp,
                                    onCloseApp = viewModel::closeApp,
                                    onGoHome = viewModel::goToHomeScreen,
                                    onUpdateDraftMessage = viewModel::updateDraftedMessage,
                                    onDraftWithAi = viewModel::draftMessageWithAi,
                                    onSendSms = viewModel::sendSms,
                                    onSendWhatsApp = viewModel::sendWhatsApp,
                                    onNavigateBackToAssistant = {
                                        viewModel.selectTab(AssistantTab.ASSISTANT)
                                    }
                                )

                                AssistantTab.PROMPT -> PromptStudioScreen(
                                    currentPrompt = systemPrompt,
                                    languageMode = languageMode,
                                    autoExecuteFlashlight = autoExecuteFlashlight,
                                    onSavePrompt = viewModel::saveSystemPrompt,
                                    onResetPrompt = viewModel::resetSystemPrompt,
                                    onSelectLanguageMode = viewModel::setLanguageMode,
                                    onSetAutoFlashlight = viewModel::setAutoExecuteFlashlight,
                                    onNavigateBackToAssistant = {
                                        viewModel.selectTab(AssistantTab.ASSISTANT)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionStatusBanner(
    result: ActionExecutionResult,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (result.success) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        border = BorderStroke(
            1.dp,
            if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (result.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = result.message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (result.success) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("بند")
            }
        }
    }
}

private fun tabIcon(tab: AssistantTab) = when (tab) {
    AssistantTab.ASSISTANT -> Icons.Rounded.AutoAwesome
    AssistantTab.CODING -> Icons.Rounded.Code
    AssistantTab.CONTROLS -> Icons.Rounded.Widgets
    AssistantTab.PROMPT -> Icons.Rounded.Tune
}

@Composable
private fun tabLabel(tab: AssistantTab): String = when (tab) {
    AssistantTab.ASSISTANT -> stringResource(R.string.nav_assistant)
    AssistantTab.CODING -> stringResource(R.string.nav_coding)
    AssistantTab.CONTROLS -> stringResource(R.string.nav_controls)
    AssistantTab.PROMPT -> stringResource(R.string.nav_prompt)
}
