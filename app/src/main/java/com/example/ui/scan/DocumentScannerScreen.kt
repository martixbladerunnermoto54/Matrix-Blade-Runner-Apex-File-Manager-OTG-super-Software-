package com.example.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.pdf.PdfStudioEngine
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalCyberGlass
import com.example.ui.theme.TelemetryMonoSmall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class ScanEnhanceMode(val label: String) {
    ORIGINAL("Original Color"),
    GRAYSCALE("Crisp Grayscale")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentScannerScreen(
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalCyberGlass.current
    val pdfEngine = remember(context) { PdfStudioEngine(context) }

    val scannedPages = remember { mutableStateListOf<Uri>() }
    var enhanceMode by remember { mutableStateOf(ScanEnhanceMode.GRAYSCALE) }
    var includeOcrNote by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val exportDir = remember(context) {
        File(context.getExternalFilesDir(null) ?: context.filesDir, "BladeRunnerScans").apply { mkdirs() }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved) {
            pendingCameraUri?.let { uri ->
                scannedPages.add(uri)
                onNotice("Captured page #${scannedPages.size}")
            }
        }
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        val tempFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        pendingCameraUri = uri
        runCatching { takePictureLauncher.launch(uri) }
            .onFailure { onNotice("Camera app unavailable — use Photo Picker instead.") }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
        else onNotice("Camera permission denied — you can still scan images using Photo Picker.")
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scannedPages.addAll(uris)
            onNotice("Added ${uris.size} image(s) to Scan queue")
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("document_scanner_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "scan_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("BladeRunner Scan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("MULTI-PAGE CAPTURE • ENHANCE • PDF EXPORT • OFFLINE OCR STATUS", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        item(key = "scan_actions") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraCapture() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier.testTag("scan_camera_button")
                        ) { Text("Capture with Camera") }
                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.testTag("scan_photo_picker_button")
                        ) { Text("Import Photos") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScanEnhanceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = enhanceMode == mode,
                                onClick = { enhanceMode = mode },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Check offline OCR engine status", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = includeOcrNote, onCheckedChange = { includeOcrNote = it })
                    }
                    if (includeOcrNote) {
                        Text(
                            "Offline OCR notice: English & Hindi offline OCR models are not bundled inside this lightweight APK (~20–45 MB each) and require zero-internet manual provisioning. Scanned pages export as crisp image PDFs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.statusWarn
                        )
                    }
                }
            }
        }

        itemsIndexed(scannedPages) { idx, uri ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Page ${idx + 1}: ${uri.lastPathSegment?.substringAfterLast('/') ?: "scan.jpg"}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { scannedPages.removeAt(idx) }) { Text("Remove") }
                }
            }
        }

        if (scannedPages.isNotEmpty()) {
            item(key = "scan_export") {
                Button(
                    onClick = {
                        scope.launch {
                            val dest = File(exportDir, "Scan_${System.currentTimeMillis() % 100000}.pdf")
                            val res = withContext(Dispatchers.IO) {
                                pdfEngine.createPdfFromImageUris(
                                    imageUris = scannedPages.toList(),
                                    outputFile = dest,
                                    grayscaleEnhance = enhanceMode == ScanEnhanceMode.GRAYSCALE
                                )
                            }
                            onNotice(res.fold({ "Saved scanned PDF: ${it.name}" }, { "Scan export failed: ${it.message}" }))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("scan_export_pdf_button")
                ) { Text("Export ${scannedPages.size}-Page PDF") }
            }
        }
    }
}
