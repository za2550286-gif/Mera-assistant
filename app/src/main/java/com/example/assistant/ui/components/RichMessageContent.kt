package com.example.assistant.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CodeMonoFontFamily
import com.example.ui.theme.CodeTerminalBg
import kotlinx.coroutines.delay

private sealed interface MessageSegment {
    data class Prose(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

private fun parseMessageSegments(markdown: String): List<MessageSegment> {
    val segments = mutableListOf<MessageSegment>()
    val fenceRegex = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")
    var lastIndex = 0

    for (match in fenceRegex.findAll(markdown)) {
        if (match.range.first > lastIndex) {
            val prose = markdown.substring(lastIndex, match.range.first).trim()
            if (prose.isNotEmpty()) {
                segments.add(MessageSegment.Prose(prose))
            }
        }
        val lang = match.groupValues[1].trim().ifEmpty { "code" }
        val code = match.groupValues[2].trimEnd()
        segments.add(MessageSegment.CodeBlock(language = lang, code = code))
        lastIndex = match.range.last + 1
    }

    if (lastIndex < markdown.length) {
        val tail = markdown.substring(lastIndex).trim()
        if (tail.isNotEmpty()) {
            segments.add(MessageSegment.Prose(tail))
        }
    }

    if (segments.isEmpty() && markdown.isNotBlank()) {
        segments.add(MessageSegment.Prose(markdown))
    }
    return segments
}

@Composable
fun RichMessageContent(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier,
    onSaveCode: ((language: String, code: String) -> Unit)? = null
) {
    val segments = remember(text) { parseMessageSegments(text) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MessageSegment.Prose -> {
                    Text(
                        text = segment.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }

                is MessageSegment.CodeBlock -> {
                    CodeBlockCard(
                        language = segment.language,
                        code = segment.code,
                        onSaveCode = onSaveCode
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onSaveCode: ((language: String, code: String) -> Unit)?
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }

    LaunchedEffect(saved) {
        if (saved) {
            delay(2_200)
            saved = false
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CodeTerminalBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = language.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onSaveCode != null) {
                        TextButton(
                            onClick = {
                                onSaveCode(language, code)
                                saved = true
                            }
                        ) {
                            Icon(
                                imageVector = if (saved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                contentDescription = "Save code",
                                tint = if (saved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = if (saved) "محفوظ" else "محفوظ کریں",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (saved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            copied = true
                        }
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copy code",
                            tint = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = if (copied) "کاپی ہو گیا" else "کاپی",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = code,
                fontFamily = CodeMonoFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = Color(0xFFE2E8F0),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}
