package com.example.ui.pdf

import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.pdf.PdfPagePlanItem
import com.example.data.pdf.PdfStudioEngine
import com.example.data.pdf.PdfStudioPlanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TelemetryMonoSmall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class PdfStudioTab(val label: String) {
    ORGANIZE("Read & Edit"),
    CREATE_TEXT("Text/HTML → PDF"),
    CREATE_IMAGES("Images → PDF")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfStudioScreen(
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(context) { PdfStudioEngine(context) }

    var activeTab by remember { mutableStateOf(PdfStudioTab.ORGANIZE) }
    var isBusy by remember { mutableStateOf(false) }
    var pages by remember { mutableStateOf<List<PdfPagePlanItem>>(emptyList()) }
    var previewIndex by remember { mutableIntStateOf(0) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var nightInvert by remember { mutableStateOf(false) }
    var watermark by remember { mutableStateOf("") }
    var headerText by remember { mutableStateOf("") }
    var footerText by remember { mutableStateOf("") }
    var pageNumbers by remember { mutableStateOf(true) }
    var outFileName by remember { mutableStateOf("BladeRunner_Export") }

    // Create text/HTML state
    var docTitle by remember { mutableStateOf("Field Report") }
    var docBody by remember { mutableStateOf("Write notes, HTML snippets, or document content here.\n\nEverything renders locally into a crisp multi-page PDF.") }
    var docIsHtml by remember { mutableStateOf(false) }

    // Images -> PDF state
    var pickedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var imgGrayscale by remember { mutableStateOf(false) }

    val exportDir = remember(context) {
        File(context.getExternalFilesDir(null) ?: context.filesDir, "BladeRunnerPDF").apply { mkdirs() }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            val newItems = mutableListOf<PdfPagePlanItem>()
            withContext(Dispatchers.IO) {
                uris.forEach { uri ->
                    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "document.pdf"
                    runCatching {
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) name = c.getString(0) ?: name
                        }
                    }
                    val count = engine.inspectPageCount(uri).getOrDefault(0)
                    for (i in 0 until count) {
                        newItems.add(
                            PdfPagePlanItem(
                                sourceUriString = uri.toString(),
                                sourceFileName = name,
                                sourcePageIndex = i
                            )
                        )
                    }
                }
            }
            pages = pages + newItems
            isBusy = false
            onNotice("Added ${newItems.size} page(s) to PDF Studio queue")
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pickedImageUris = pickedImageUris + uris
            onNotice("Selected ${uris.size} image(s) for PDF creation")
        }
    }

    LaunchedEffect(pages, previewIndex, nightInvert) {
        val current = pages.getOrNull(previewIndex)
        if (current == null) {
            previewBitmap = null
            return@LaunchedEffect
        }
        val bmp = withContext(Dispatchers.IO) {
            engine.renderPageThumbnail(current.sourceUriString.toUri(), current.sourcePageIndex, 960, nightInvert).getOrNull()
        }
        previewBitmap = bmp
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pdf_studio_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pdf_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("BladeRunner PDF Studio", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("READ • MERGE • SPLIT • ROTATE • WATERMARK • CREATE OFFLINE", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PdfStudioTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("pdf_tab_${tab.name.lowercase()}")
                        )
                    }
                }
                if (isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        when (activeTab) {
            PdfStudioTab.ORGANIZE -> {
                item(key = "pdf_controls") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    modifier = Modifier.testTag("pdf_pick_button")
                                ) { Text(if (pages.isEmpty()) "Open / Add PDFs" else "Merge More PDFs") }
                                if (pages.isNotEmpty()) {
                                    OutlinedButton(onClick = {
                                        pages = emptyList()
                                        previewBitmap = null
                                        previewIndex = 0
                                    }) { Text("Clear") }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Night Mode Preview (Inverted)", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = nightInvert, onCheckedChange = { nightInvert = it })
                            }
                            Text(
                                "Note: Overlays, watermarks, headers/footers & page edits flatten into a brand-new PDF while keeping originals safe. Embedded PDF text rewriting is not modified in place.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                previewBitmap?.let { bmp ->
                    item(key = "pdf_preview") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Preview: Page ${previewIndex + 1} / ${pages.size} (${pages.getOrNull(previewIndex)?.rotationDegrees ?: 0}°)",
                                    style = TelemetryMonoSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "PDF page preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 180.dp, max = 380.dp)
                                )
                            }
                        }
                    }
                }

                itemsIndexed(pages) { idx, page ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), highlighted = idx == previewIndex) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "${idx + 1}. ${page.sourceFileName} (p.${page.sourcePageIndex + 1})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Rotation: ${page.rotationDegrees}°",
                                style = TelemetryMonoSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextButton(onClick = { previewIndex = idx }) { Text("View") }
                                TextButton(onClick = { pages = PdfStudioPlanner.rotatePage(pages, idx, 90) }) { Text("↻ 90°") }
                                TextButton(enabled = idx > 0, onClick = {
                                    pages = PdfStudioPlanner.reorderPage(pages, idx, -1)
                                    previewIndex = when (previewIndex) {
                                        idx -> idx - 1
                                        idx - 1 -> idx
                                        else -> previewIndex
                                    }
                                }) { Text("↑") }
                                TextButton(enabled = idx < pages.lastIndex, onClick = {
                                    pages = PdfStudioPlanner.reorderPage(pages, idx, 1)
                                    previewIndex = when (previewIndex) {
                                        idx -> idx + 1
                                        idx + 1 -> idx
                                        else -> previewIndex
                                    }
                                }) { Text("↓") }
                                TextButton(onClick = {
                                    pages = PdfStudioPlanner.removePage(pages, idx)
                                    previewIndex = previewIndex.coerceAtMost((pages.size - 1).coerceAtLeast(0))
                                }) { Text("Remove") }
                            }
                        }
                    }
                }

                if (pages.isNotEmpty()) {
                    item(key = "pdf_export_options") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("EXPORT OPTIONS", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                                OutlinedTextField(value = outFileName, onValueChange = { outFileName = it }, label = { Text("Output file name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = watermark, onValueChange = { watermark = it }, label = { Text("Watermark (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = headerText, onValueChange = { headerText = it }, label = { Text("Header text (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = footerText, onValueChange = { footerText = it }, label = { Text("Footer text (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text("Include Page Numbers", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = pageNumbers, onCheckedChange = { pageNumbers = it })
                                }
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            val safeStem = outFileName.trim()
                                                .removeSuffix(".pdf")
                                                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                                .trimStart('.')
                                                .ifBlank { "BladeRunner_Export" }
                                            val dest = File(exportDir, "$safeStem.pdf")
                                            val res = withContext(Dispatchers.IO) {
                                                engine.exportPlanToPdf(
                                                    pages = pages,
                                                    outputFile = dest,
                                                    globalWatermark = watermark,
                                                    globalHeader = headerText,
                                                    globalFooter = footerText,
                                                    includePageNumbers = pageNumbers
                                                )
                                            }
                                            isBusy = false
                                            onNotice(res.fold({ "Saved PDF: ${it.name}" }, { "Export failed: ${it.message}" }))
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("pdf_export_button")
                                ) { Text("Export New PDF (${pages.size} pages)") }
                            }
                        }
                    }
                }
            }

            PdfStudioTab.CREATE_TEXT -> {
                item(key = "pdf_create_text") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = docTitle, onValueChange = { docTitle = it }, label = { Text("Document Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = docBody, onValueChange = { docBody = it }, label = { Text(if (docIsHtml) "HTML Content" else "Text / Notes Content") }, minLines = 6, maxLines = 14, modifier = Modifier.fillMaxWidth())
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Strip HTML tags before rendering")
                                Switch(checked = docIsHtml, onCheckedChange = { docIsHtml = it })
                            }
                            Button(
                                enabled = !isBusy && docBody.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        val safe = docTitle.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Note" }
                                        val dest = File(exportDir, "${safe}_${System.currentTimeMillis() % 10000}.pdf")
                                        val res = withContext(Dispatchers.IO) {
                                            engine.createPdfFromText(docTitle, docBody, dest, isHtml = docIsHtml)
                                        }
                                        isBusy = false
                                        onNotice(res.fold({ "Created PDF: ${it.name}" }, { "Failed: ${it.message}" }))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("pdf_create_from_text_button")
                            ) { Text("Create PDF from Text") }
                        }
                    }
                }
            }

            PdfStudioTab.CREATE_IMAGES -> {
                item(key = "pdf_create_images") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) { Text("Select Photos (Photo Picker)") }
                                if (pickedImageUris.isNotEmpty()) {
                                    OutlinedButton(onClick = { pickedImageUris = emptyList() }) { Text("Clear") }
                                }
                            }
                            Text("Selected images: ${pickedImageUris.size}", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Document Grayscale Enhance")
                                Switch(checked = imgGrayscale, onCheckedChange = { imgGrayscale = it })
                            }
                            Button(
                                enabled = !isBusy && pickedImageUris.isNotEmpty(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        val dest = File(exportDir, "Images_${System.currentTimeMillis() % 100000}.pdf")
                                        val res = withContext(Dispatchers.IO) {
                                            engine.createPdfFromImageUris(pickedImageUris, dest, grayscaleEnhance = imgGrayscale)
                                        }
                                        isBusy = false
                                        onNotice(res.fold({ "Created PDF: ${it.name}" }, { "Failed: ${it.message}" }))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("pdf_create_from_images_button")
                            ) { Text("Export Images as PDF") }
                        }
                    }
                }
            }
        }
    }
}
