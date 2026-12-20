package com.example.ui.media

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.media.MediaTagSummary
import com.example.data.media.MediaToolkitEngine
import com.example.data.media.MediaTrimBounds
import com.example.ui.theme.TelemetryMonoSmall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline Media Toolkit dialog providing real Android SDK tag inspection,
 * sync-frame video thumbnail capture, and lossless MP4/M4A clip trimming via
 * MediaExtractor + MediaMuxer (zero network, zero native NDK binaries).
 */
@Composable
fun MediaToolkitDialog(
    onNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(context) { MediaToolkitEngine(context) }

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var tagSummary by remember { mutableStateOf<MediaTagSummary?>(null) }
    var frameBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var startSecondsText by remember { mutableStateOf("0") }
    var endSecondsText by remember { mutableStateOf("10") }
    var includeVideo by remember { mutableStateOf(true) }
    var includeAudio by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            frameBitmap = null
            tagSummary = null
            isBusy = true
            scope.launch {
                val summary = withContext(Dispatchers.IO) { engine.inspectTags(uri) }
                isBusy = false
                summary.onSuccess { info ->
                    tagSummary = info
                    val maxSec = (info.durationMs / 1000L).coerceAtLeast(1L)
                    startSecondsText = "0"
                    endSecondsText = maxSec.coerceAtMost(30L).toString()
                }.onFailure { err ->
                    onNotice("Could not inspect media: ${err.message}")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("media_toolkit_dialog"),
        title = {
            Column {
                Text("Media Toolkit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "TAGS • FRAME GRAB • LOSSLESS MP4/M4A TRIM",
                    style = TelemetryMonoSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { mediaPickerLauncher.launch(arrayOf("video/*", "audio/*")) },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("media_toolkit_pick_button")
                ) {
                    Text(if (pickedUri == null) "Pick Video or Audio File" else "Pick Different Media File")
                }

                if (isBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Processing locally…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                tagSummary?.let { info ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("METADATA SUMMARY", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                            if (info.title.isNotBlank()) Text("Title: ${info.title}", style = MaterialTheme.typography.bodySmall)
                            if (info.artist.isNotBlank()) Text("Artist: ${info.artist}", style = MaterialTheme.typography.bodySmall)
                            if (info.album.isNotBlank()) Text("Album: ${info.album}", style = MaterialTheme.typography.bodySmall)
                            Text("MIME: ${info.mimeType.ifBlank { "unknown" }}", style = MaterialTheme.typography.bodySmall)
                            Text("Duration: ${info.durationMs / 1000L}s  •  Bitrate: ${info.bitrateKbps} kbps", style = MaterialTheme.typography.bodySmall)
                            if (info.width > 0 && info.height > 0) {
                                Text("Resolution: ${info.width}×${info.height}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    val uri = pickedUri
                    if (uri != null && info.width > 0) {
                        OutlinedButton(
                            onClick = {
                                val targetMs = ((startSecondsText.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                                isBusy = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) { engine.extractVideoFrame(uri, targetMs) }
                                    isBusy = false
                                    result.onSuccess { bmp ->
                                        frameBitmap = bmp
                                        onNotice("Captured frame at ${targetMs / 1000L}s")
                                    }.onFailure { err ->
                                        onNotice("Frame capture failed: ${err.message}")
                                    }
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("media_toolkit_grab_frame_button")
                        ) {
                            Text("Grab Video Frame at Start Time")
                        }
                    }

                    frameBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Captured video frame preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    HorizontalDivider()
                    Text("LOSSLESS CLIP TRIM (NEW FILE)", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startSecondsText,
                            onValueChange = { startSecondsText = it },
                            label = { Text("Start (s)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endSecondsText,
                            onValueChange = { endSecondsText = it },
                            label = { Text("End (s)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = includeVideo, onCheckedChange = { includeVideo = it })
                            Text("Video", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = includeAudio, onCheckedChange = { includeAudio = it })
                            Text("Audio", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = {
                            val sourceUri = pickedUri ?: return@Button
                            val startMs = ((startSecondsText.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                            val endMs = ((endSecondsText.toDoubleOrNull() ?: 0.0) * 1000.0).toLong()
                            val bounds = MediaTrimBounds.validate(info.durationMs, startMs, endMs)
                            if (bounds == null) {
                                onNotice("Enter a valid trim window (at least 0.5 seconds within duration).")
                                return@Button
                            }
                            isBusy = true
                            scope.launch {
                                val outDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "BladeRunnerMedia").apply { mkdirs() }
                                val ext = if (includeVideo) "mp4" else "m4a"
                                val outFile = File(outDir, "trim_${System.currentTimeMillis()}.$ext")
                                val res = withContext(Dispatchers.IO) {
                                    engine.trimMediaLossless(
                                        sourceUri = sourceUri,
                                        outputFile = outFile,
                                        startMs = bounds.first,
                                        endMs = bounds.second,
                                        includeVideo = includeVideo,
                                        includeAudio = includeAudio
                                    )
                                }
                                isBusy = false
                                res.onSuccess { file ->
                                    onNotice("Saved trimmed clip: ${file.name}")
                                }.onFailure { err ->
                                    onNotice("Trim failed: ${err.message}")
                                }
                            }
                        },
                        enabled = !isBusy && (includeVideo || includeAudio),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_toolkit_trim_button")
                    ) {
                        Text("Export Lossless Clip")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
