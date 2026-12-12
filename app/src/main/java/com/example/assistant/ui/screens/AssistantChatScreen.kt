package com.example.assistant.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assistant.ChatUiState
import com.example.assistant.data.AssistantAction
import com.example.assistant.data.AssistantActionParser
import com.example.assistant.data.ChatMessageEntity
import com.example.assistant.ui.components.AssistantActionCard
import com.example.assistant.ui.components.RichMessageContent

private data class StarterPrompt(
    val label: String,
    val prompt: String,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantChatScreen(
    messages: List<ChatMessageEntity>,
    chatUiState: ChatUiState,
    isFlashlightOn: Boolean,
    voiceLanguageTag: String,
    onToggleVoiceLanguage: () -> Unit,
    onSendPrompt: (String, Boolean) -> Unit,
    onExecuteAction: (AssistantAction) -> Unit,
    onSaveCode: (title: String, language: String, code: String) -> Unit,
    onGoHome: () -> Unit,
    onDismissError: () -> Unit,
    onVoiceUnavailable: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                // Auto-submit spoken voice commands with auto-execution enabled
                onSendPrompt(spoken, true)
            }
        }
    }

    val starterPrompts = remember {
        listOf(
            StarterPrompt(
                label = "فلیش لائٹ آن کریں",
                prompt = "میری موبائل کی فلیش لائٹ آن کر دو",
                icon = Icons.Rounded.FlashlightOn
            ),
            StarterPrompt(
                label = "YouTube کھولیں",
                prompt = "یوٹیوب ایپ کھول دو",
                icon = Icons.Rounded.PlayCircleOutline
            ),
            StarterPrompt(
                label = "وائی فائی سیٹنگز",
                prompt = "وائی فائی کی سیٹنگز کھول دو",
                icon = Icons.Rounded.Wifi
            ),
            StarterPrompt(
                label = "WhatsApp پیغام لکھیں",
                prompt = "واٹس ایپ پر بھیجنے کے لیے سلام اور خیریت دریافت کرنے کا خوبصورت اردو پیغام ٹائپ کرو",
                icon = Icons.Rounded.Sms
            ),
            StarterPrompt(
                label = "Python کوڈ مدد",
                prompt = "Python میں فہرست سے ڈپلیکیٹ ہٹانے کا صاف فنکشن اور مثال لکھیں",
                icon = Icons.Rounded.Code
            )
        )
    }

    val isBusy = chatUiState is ChatUiState.Loading || chatUiState is ChatUiState.Streaming

    LaunchedEffect(messages.size, chatUiState) {
        val targetIndex = when {
            chatUiState is ChatUiState.Streaming || chatUiState is ChatUiState.Loading -> messages.size
            messages.isNotEmpty() -> messages.size - 1
            else -> 0
        }
        if (messages.isNotEmpty() || isBusy) {
            listState.animateScrollToItem(targetIndex.coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && !isBusy) {
                item(key = "welcome_hero") {
                    WelcomeHeroCard(
                        starterPrompts = starterPrompts,
                        onSelectPrompt = { prompt -> onSendPrompt(prompt, false) }
                    )
                }
            }

            items(items = messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    isFlashlightOn = isFlashlightOn,
                    onExecuteAction = onExecuteAction,
                    onSaveCode = onSaveCode,
                    onGoHome = onGoHome
                )
            }

            if (chatUiState is ChatUiState.Loading) {
                item(key = "loading_bubble") {
                    AssistantStatusBubble(
                        text = "اسسٹنٹ سوچ رہا ہے…",
                        isStreaming = false,
                        onSaveCode = onSaveCode
                    )
                }
            } else if (chatUiState is ChatUiState.Streaming) {
                item(key = "streaming_bubble") {
                    AssistantStatusBubble(
                        text = chatUiState.partialText,
                        isStreaming = true,
                        onSaveCode = onSaveCode
                    )
                }
            }

            if (chatUiState is ChatUiState.Error) {
                item(key = "error_card") {
                    ErrorNoticeCard(
                        message = chatUiState.message,
                        onDismiss = onDismissError
                    )
                }
            }
        }

        AnimatedVisibility(visible = messages.isNotEmpty() && !isBusy) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                starterPrompts.take(3).forEach { item ->
                    AssistChip(
                        onClick = { onSendPrompt(item.prompt, false) },
                        label = {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }

        // Message & Voice Command Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = onToggleVoiceLanguage,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .testTag("voice_lang_toggle")
                ) {
                    Text(
                        text = if (voiceLanguageTag == "ur-PK") "UR" else "EN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLanguageTag)
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                if (voiceLanguageTag == "ur-PK") "اردو میں کمانڈ بولیں" else "Speak your command"
                            )
                        }
                        try {
                            speechLauncher.launch(intent)
                        } catch (_: Exception) {
                            onVoiceUnavailable()
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_input_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.voice_input_desc),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.input_placeholder),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isBusy) {
                                val toSend = inputText
                                inputText = ""
                                onSendPrompt(toSend, false)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input")
                )

                FilledIconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !isBusy) {
                            val toSend = inputText
                            inputText = ""
                            onSendPrompt(toSend, false)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isBusy,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("send_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.send_message_desc)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeHeroCard(
    starterPrompts: List<StarterPrompt>,
    onSelectPrompt: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_assistant_banner_1797070289237),
                    contentDescription = "Assistant command center artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_assistant_logo_1797070288954),
                        contentDescription = "Assistant avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                    Column {
                        Text(
                            text = "السلام علیکم! میں آپ کا پرسنل اسسٹنٹ ہوں",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Voice • Hardware • Messaging • Coding",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "آواز (Mic) یا ٹائپ کر کے فلیش لائٹ، وائی فائی/بلوٹوتھ، فون کال، WhatsApp/YouTube، SMS اور کوڈنگ میں فوراً مدد لیں:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    starterPrompts.forEach { item ->
                        AssistChip(
                            onClick = { onSelectPrompt(item.prompt) },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    isFlashlightOn: Boolean,
    onExecuteAction: (AssistantAction) -> Unit,
    onSaveCode: (title: String, language: String, code: String) -> Unit,
    onGoHome: () -> Unit
) {
    val isUser = message.role == "user"
    val parsedAction = remember(message.actionJson) {
        AssistantActionParser.parseJson(message.actionJson)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            border = if (isUser) {
                null
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            },
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RichMessageContent(
                    text = message.text,
                    textColor = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    onSaveCode = if (isUser) null else { lang, code ->
                        onSaveCode("چیٹ کوڈ ($lang)", lang, code)
                    }
                )

                if (parsedAction != null) {
                    AssistantActionCard(
                        action = parsedAction,
                        isFlashlightOn = isFlashlightOn,
                        onExecuteAction = onExecuteAction,
                        onGoHome = onGoHome
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantStatusBubble(
    text: String,
    isStreaming: Boolean,
    onSaveCode: (title: String, language: String, code: String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isStreaming) "جواب لکھا جا رہا ہے…" else "تیاری ہو رہی ہے…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (isStreaming) {
                    RichMessageContent(
                        text = text,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        onSaveCode = { lang, code -> onSaveCode("چیٹ کوڈ ($lang)", lang, code) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorNoticeCard(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("ٹھیک ہے")
            }
        }
    }
}
