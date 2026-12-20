package com.example.ui.paperkite

import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.paperkite.PaperKiteBookmark
import com.example.data.paperkite.PaperKiteDocument
import com.example.data.paperkite.PaperKiteParser
import com.example.data.paperkite.PaperKiteTheme
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TelemetryMonoSmall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaperKiteScreen(
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var document by remember { mutableStateOf<PaperKiteDocument?>(null) }
    var chapterIndex by remember { mutableIntStateOf(0) }
    var readingTheme by remember { mutableStateOf(PaperKiteTheme.CYBER_NIGHT) }
    var fontSizeSp by remember { mutableFloatStateOf(16f) }
    var lineHeightMultiplier by remember { mutableFloatStateOf(1.55f) }
    var searchQuery by remember { mutableStateOf("") }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    val bookmarks = remember { mutableStateListOf<PaperKiteBookmark>() }

    var ttsRef by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val instance = TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
        ttsRef = instance
        onDispose {
            runCatching {
                instance.stop()
                instance.shutdown()
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            var fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "document.txt"
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) fileName = c.getString(0) ?: fileName
                }
            }
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        PaperKiteParser.parseFromExtension(fileName, input)
                    } ?: error("Cannot open stream")
                }
            }
            parsed.onSuccess { doc ->
                document = doc
                chapterIndex = 0
                onNotice("Opened ${doc.formatLabel}: ${doc.title}")
            }.onFailure { err ->
                onNotice("Unable to open document: ${err.message}")
            }
        }
    }

    val currentDoc = document
    val currentChapter = currentDoc?.chapters?.getOrNull(chapterIndex)
    val searchHits = remember(currentDoc, searchQuery) {
        if (currentDoc != null && searchQuery.isNotBlank()) PaperKiteParser.searchInDocument(currentDoc, searchQuery)
        else emptyList()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("paperkite_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pk_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("PaperKite", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("READ, WRITE, ORGANIZE • EPUB • MD • HTML • RTF • TXT • TTS", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.testTag("paperkite_open_doc_button")
                    ) { Text(if (currentDoc == null) "Open Book / Document" else "Open Another") }
                    if (currentChapter != null) {
                        OutlinedButton(onClick = {
                            if (isSpeaking) {
                                ttsRef?.stop()
                                isSpeaking = false
                            } else if (ttsReady) {
                                ttsRef?.language = Locale.getDefault()
                                ttsRef?.speak(currentChapter.body.take(3500), TextToSpeech.QUEUE_FLUSH, null, "pk_ch_$chapterIndex")
                                isSpeaking = true
                            } else {
                                onNotice("Offline Android Text-to-Speech engine not ready on this device.")
                            }
                        }) { Text(if (isSpeaking) "Stop TTS" else "Read Aloud") }
                    }
                }
            }
        }

        item(key = "pk_controls") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaperKiteTheme.entries.forEach { t ->
                            FilterChip(
                                selected = readingTheme == t,
                                onClick = { readingTheme = t },
                                label = { Text(t.label) }
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Font ${fontSizeSp.toInt()}sp", style = TelemetryMonoSmall, modifier = Modifier.padding(end = 8.dp))
                        Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 12f..26f, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Spacing ${"%.2f".format(lineHeightMultiplier)}x", style = TelemetryMonoSmall, modifier = Modifier.padding(end = 8.dp))
                        Slider(value = lineHeightMultiplier, onValueChange = { lineHeightMultiplier = it }, valueRange = 1.2f..2.1f, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (currentDoc != null && currentChapter != null) {
            item(key = "pk_search") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search inside ${currentDoc.title}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (searchQuery.isNotBlank()) {
                        if (searchHits.isEmpty()) {
                            Text("No matches found", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text("${searchHits.size} match(es) — tap to jump:", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                searchHits.take(8).forEach { (hitChIdx, _) ->
                                    FilterChip(
                                        selected = chapterIndex == hitChIdx,
                                        onClick = {
                                            if (isSpeaking) {
                                                ttsRef?.stop()
                                                isSpeaking = false
                                            }
                                            chapterIndex = hitChIdx
                                        },
                                        label = { Text("Ch ${hitChIdx + 1}") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "pk_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(enabled = chapterIndex > 0, onClick = {
                        if (isSpeaking) {
                            ttsRef?.stop()
                            isSpeaking = false
                        }
                        chapterIndex--
                    }) { Text("← Prev") }
                    Text(
                        "${currentDoc.formatLabel} • Ch ${chapterIndex + 1}/${currentDoc.chapters.size}",
                        style = TelemetryMonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        enabled = chapterIndex < currentDoc.chapters.lastIndex,
                        onClick = {
                            if (isSpeaking) {
                                ttsRef?.stop()
                                isSpeaking = false
                            }
                            chapterIndex++
                        }
                    ) { Text("Next →") }
                }
            }

            item(key = "pk_canvas") {
                val bg = Color(readingTheme.bgArgb)
                val ink = Color(readingTheme.inkArgb)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(bg)
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(
                                text = currentChapter.title,
                                color = ink,
                                fontSize = (fontSizeSp + 4).sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                bookmarks.add(
                                    0,
                                    PaperKiteBookmark(
                                        id = "${System.currentTimeMillis()}",
                                        documentTitle = currentDoc.title,
                                        chapterIndex = chapterIndex,
                                        excerpt = currentChapter.body.take(90)
                                    )
                                )
                                onNotice("Bookmark saved for ${currentChapter.title}")
                            }) { Text("Bookmark") }
                        }
                        Text(
                            text = currentChapter.body,
                            color = ink.copy(alpha = 0.92f),
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * lineHeightMultiplier).sp
                        )
                    }
                }
            }
        } else {
            item(key = "pk_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Your offline reading sanctuary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Open any EPUB ebook, Markdown note, HTML article, RTF file, or TXT log for distraction-free reading, themes, bookmarks, search, and offline Android Text-to-Speech.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (bookmarks.isNotEmpty()) {
            item(key = "pk_bookmarks") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SESSION BOOKMARKS (${bookmarks.size})", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                        bookmarks.take(8).forEach { bm ->
                            Text("• ${bm.documentTitle} (Ch ${bm.chapterIndex + 1}): ${bm.excerpt}…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
