package com.example.assistant.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.assistant.CodingUiState
import com.example.assistant.data.CodingLanguage
import com.example.assistant.data.CodingTaskMode
import com.example.assistant.data.SavedSnippetEntity
import com.example.assistant.ui.components.RichMessageContent
import com.example.ui.theme.CodeMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodingStudioScreen(
    codingUiState: CodingUiState,
    savedSnippets: List<SavedSnippetEntity>,
    onRunCodingRequest: (CodingLanguage, CodingTaskMode, String, String) -> Unit,
    onSaveSnippet: (title: String, language: String, code: String) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onDismissCodingError: () -> Unit,
    onExportNotice: (String) -> Unit,
    onNavigateBackToAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBackToAssistant)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedLanguage by rememberSaveable { mutableStateOf(CodingLanguage.KOTLIN) }
    var selectedTask by rememberSaveable { mutableStateOf(CodingTaskMode.GENERATE) }
    var promptInput by rememberSaveable { mutableStateOf("") }
    var codeOrErrorInput by rememberSaveable { mutableStateOf("") }
    var pendingExportCode by remember { mutableStateOf<String?>(null) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val content = pendingExportCode
        pendingExportCode = null
        if (uri != null && content != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
                onExportNotice("کوڈ فائل کامیابی سے محفوظ ہو گئی۔")
            } catch (e: Exception) {
                onExportNotice("فائل محفوظ نہیں ہو سکی: ${e.localizedMessage ?: "Error"}")
            }
        }
    }

    val isBusy = codingUiState is CodingUiState.Loading || codingUiState is CodingUiState.Streaming

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "coding_workspace_card") {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.coding_studio_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "کوڈ لکھیں، ایررز ٹھیک کروائیں، یا محفوظ کریں",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "پروگرامنگ زبان منتخب کریں:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CodingLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { selectedLanguage = lang },
                                label = { Text(lang.displayName) },
                                modifier = Modifier.testTag("coding_lang_${lang.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "ٹاسک منتخب کریں:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CodingTaskMode.entries.forEach { task ->
                            FilterChip(
                                selected = selectedTask == task,
                                onClick = { selectedTask = task },
                                label = { Text(task.urduLabel) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (task) {
                                            CodingTaskMode.GENERATE -> Icons.Rounded.AutoAwesome
                                            CodingTaskMode.FIX_ERRORS -> Icons.Rounded.BugReport
                                            CodingTaskMode.EXPLAIN -> Icons.Rounded.School
                                            CodingTaskMode.OPTIMIZE -> Icons.Rounded.Speed
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("coding_task_${task.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = {
                            Text(
                                when (selectedTask) {
                                    CodingTaskMode.GENERATE -> "آپ کو کس چیز کا کوڈ چاہیے؟ (مثلاً Login screen یا REST API)"
                                    CodingTaskMode.FIX_ERRORS -> "ایرر کی تفصیل یا مسئلہ لکھیں (اختیاری)"
                                    CodingTaskMode.EXPLAIN -> "کس حصے کی وضاحت چاہیے؟ (اختیاری)"
                                    CodingTaskMode.OPTIMIZE -> "کیا بہتر بنانا ہے؟ (مثلاً رفتار یا کلین کوڈ)"
                                }
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coding_prompt_input")
                    )

                    OutlinedTextField(
                        value = codeOrErrorInput,
                        onValueChange = { codeOrErrorInput = it },
                        label = { Text("موجودہ کوڈ یا Error Trace یہاں پیسٹ کریں (اختیاری)") },
                        textStyle = TextStyle(
                            fontFamily = CodeMonoFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        ),
                        minLines = 4,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coding_code_input")
                    )

                    Button(
                        onClick = {
                            onRunCodingRequest(
                                selectedLanguage,
                                selectedTask,
                                promptInput,
                                codeOrErrorInput
                            )
                        },
                        enabled = !isBusy && (promptInput.isNotBlank() || codeOrErrorInput.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("coding_run_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("کوڈ تیار ہو رہا ہے…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${selectedLanguage.displayName} • ${selectedTask.urduLabel}")
                        }
                    }
                }
            }
        }

        // Streaming / Result Card
        when (codingUiState) {
            is CodingUiState.Idle -> Unit
            is CodingUiState.Loading -> {
                item(key = "coding_loading") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("کوڈنگ ماڈل تجزیہ کر رہا ہے…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            is CodingUiState.Streaming, is CodingUiState.Success -> {
                val outputText = when (codingUiState) {
                    is CodingUiState.Streaming -> codingUiState.partialText
                    is CodingUiState.Success -> codingUiState.text
                    else -> ""
                }
                item(key = "coding_output") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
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
                                    text = if (codingUiState is CodingUiState.Streaming) "نتیجہ لکھا جا رہا ہے…" else "تیار کوڈ اور وضاحت",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (codingUiState is CodingUiState.Success) {
                                    OutlinedButton(
                                        onClick = {
                                            pendingExportCode = outputText
                                            exportFileLauncher.launch(
                                                "mera_code.${selectedLanguage.extension}"
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("فائل محفوظ")
                                    }
                                }
                            }

                            RichMessageContent(
                                text = outputText,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                onSaveCode = { lang, code ->
                                    val title = promptInput.trim().take(42).ifBlank {
                                        "${selectedLanguage.displayName} ${selectedTask.englishLabel}"
                                    }
                                    onSaveSnippet(title, lang, code)
                                }
                            )
                        }
                    }
                }
            }
            is CodingUiState.Error -> {
                item(key = "coding_error") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = codingUiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissCodingError) {
                                Text("بند")
                            }
                        }
                    }
                }
            }
        }

        // Saved Code Vault
        item(key = "vault_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "محفوظ کردہ کوڈز (Saved Code Vault)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (savedSnippets.isEmpty()) {
            item(key = "vault_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ابھی کوئی کوڈ محفوظ نہیں ہے۔ کسی بھی کوڈ بلاک پر 'محفوظ کریں' دبانے سے وہ یہاں جمع ہو جائے گا۔",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(items = savedSnippets, key = { it.id }) { snippet ->
                var copiedId by remember(snippet.id) { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snippet.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = snippet.language.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(snippet.code))
                                        copiedId = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (copiedId) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy saved snippet",
                                        tint = if (copiedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, snippet.title)
                                            putExtra(Intent.EXTRA_TEXT, snippet.code)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(share, "کوڈ شیئر کریں")
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Share saved snippet",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete saved snippet",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Text(
                            text = snippet.code.lines().take(6).joinToString("\n"),
                            fontFamily = CodeMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
