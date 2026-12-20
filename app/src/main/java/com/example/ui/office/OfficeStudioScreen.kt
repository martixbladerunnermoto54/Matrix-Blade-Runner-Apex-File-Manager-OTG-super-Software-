package com.example.ui.office

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.office.OfficeDocDraft
import com.example.data.office.OfficeStudioExporter
import com.example.data.office.StudioPresentationSlide
import com.example.data.office.SpreadsheetFormulaEvaluator
import com.example.data.office.StudioSpreadsheetDraft
import com.example.data.pdf.PdfStudioEngine
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TelemetryMonoSmall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class OfficeSuiteTab(val label: String) {
    DOCUMENT("Document"),
    SPREADSHEET("Spreadsheet"),
    PRESENTATION("Slides")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfficeStudioScreen(
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pdfEngine = remember(context) { PdfStudioEngine(context) }
    val exportDir = remember(context) {
        File(context.getExternalFilesDir(null) ?: context.filesDir, "BladeRunnerOffice").apply { mkdirs() }
    }

    var activeTab by remember { mutableStateOf(OfficeSuiteTab.DOCUMENT) }

    // Document Studio state
    var docDraft by remember {
        mutableStateOf(
            OfficeDocDraft(
                title = "Project Brief",
                body = "Key objectives:\n• Offline-first productivity\n• Zero tracking or ads\n• Universal USB OTG compatibility"
            )
        )
    }

    // Spreadsheet Studio state (real formula evaluation!)
    var cells by remember {
        mutableStateOf(
            mapOf(
                "A1" to "Item", "B1" to "Qty", "C1" to "Price",
                "A2" to "USB Drive", "B2" to "2", "C2" to "15",
                "A3" to "SD Card", "B3" to "3", "C3" to "10",
                "A4" to "TOTAL", "B4" to "=SUM(B2:B3)", "C4" to "=SUM(C2:C3)",
                "A5" to "AVG", "B5" to "=AVERAGE(B2:B3)", "C5" to "=MAX(C2:C3)"
            )
        )
    }
    var selectedCell by remember { mutableStateOf("B4") }
    var formulaInput by remember(selectedCell) { mutableStateOf(cells[selectedCell].orEmpty()) }

    // Presentation Studio state
    val slides = remember {
        mutableStateListOf(
            StudioPresentationSlide("BladeRunner OTG", "• 100% Offline Productivity\n• 13 Modular Studios\n• Zero Tracking"),
            StudioPresentationSlide("Storage Engine", "• FAT32 / exFAT / NTFS / ext4 Inspection\n• Dual-Pane Safe Sync\n• Verified Transfers")
        )
    }
    var activeSlideIdx by remember { mutableIntStateOf(0) }
    var presentingMode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("office_studio_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "off_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("BladeRunner Office", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("DOCX • RTF • MD • XLSX (FORMULAS) • CSV • SLIDES → PDF", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OfficeSuiteTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("office_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        when (activeTab) {
            OfficeSuiteTab.DOCUMENT -> {
                item(key = "off_doc") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = docDraft.title,
                                onValueChange = { docDraft = docDraft.copy(title = it) },
                                label = { Text("Document Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = docDraft.bold, onClick = { docDraft = docDraft.copy(bold = !docDraft.bold) }, label = { Text("Bold") })
                                FilterChip(selected = docDraft.italic, onClick = { docDraft = docDraft.copy(italic = !docDraft.italic) }, label = { Text("Italic") })
                                OutlinedButton(onClick = { docDraft = docDraft.copy(fontSizeSp = (docDraft.fontSizeSp - 2).coerceAtLeast(10)) }) { Text("A-") }
                                OutlinedButton(onClick = { docDraft = docDraft.copy(fontSizeSp = (docDraft.fontSizeSp + 2).coerceAtMost(24)) }) { Text("A+") }
                            }
                            OutlinedTextField(
                                value = docDraft.body,
                                onValueChange = { docDraft = docDraft.copy(body = it) },
                                label = { Text("Document Body (${docDraft.fontSizeSp}sp)") },
                                minLines = 7,
                                maxLines = 16,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = {
                                    scope.launch {
                                        val safe = docDraft.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "doc" }
                                        val file = File(exportDir, "$safe.docx")
                                        val res = withContext(Dispatchers.IO) {
                                            OfficeStudioExporter.writeBytesAtomically(file, OfficeStudioExporter.exportDocxBytes(docDraft))
                                        }
                                        onNotice(res.fold({ "Exported DOCX: ${it.name}" }, { "Error: ${it.message}" }))
                                    }
                                }, modifier = Modifier.testTag("office_export_docx_button")) { Text("Export DOCX") }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        val safe = docDraft.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "doc" }
                                        val file = File(exportDir, "$safe.rtf")
                                        val res = withContext(Dispatchers.IO) {
                                            OfficeStudioExporter.writeBytesAtomically(file, OfficeStudioExporter.toRtf(docDraft).toByteArray())
                                        }
                                        onNotice(res.fold({ "Exported RTF: ${it.name}" }, { "Error: ${it.message}" }))
                                    }
                                }) { Text("Export RTF") }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        val safe = docDraft.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "doc" }
                                        val file = File(exportDir, "$safe.md")
                                        val res = withContext(Dispatchers.IO) {
                                            OfficeStudioExporter.writeBytesAtomically(file, OfficeStudioExporter.toMarkdown(docDraft).toByteArray())
                                        }
                                        onNotice(res.fold({ "Exported Markdown: ${it.name}" }, { "Error: ${it.message}" }))
                                    }
                                }) { Text("Export MD") }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        val safe = docDraft.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "doc" }
                                        val file = File(exportDir, "$safe.pdf")
                                        val res = withContext(Dispatchers.IO) {
                                            pdfEngine.createPdfFromText(docDraft.title, docDraft.body, file)
                                        }
                                        onNotice(res.fold({ "Exported PDF: ${it.name}" }, { "Error: ${it.message}" }))
                                    }
                                }) { Text("Export PDF") }
                            }
                            Text(
                                "Compatibility note: Generates clean standards-based OOXML (.docx), RTF, Markdown & PDF. Complex macros and SmartArt are unsupported.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OfficeSuiteTab.SPREADSHEET -> {
                item(key = "off_sheet") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("FORMULA BAR ($selectedCell)", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = formulaInput,
                                    onValueChange = { formulaInput = it },
                                    placeholder = { Text("Value or =SUM(B2:B3)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    cells = cells + (selectedCell to formulaInput)
                                }) { Text("Apply") }
                            }
                            Text("Supported formulas: SUM, AVERAGE, MIN, MAX, COUNT, IF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            for (r in 0 until 6) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (c in 0 until 3) {
                                        val key = SpreadsheetFormulaEvaluator.cellKey(c, r)
                                        val raw = cells[key].orEmpty()
                                        val display = SpreadsheetFormulaEvaluator.evaluateCellDisplay(raw, cells)
                                        val isSelected = key == selectedCell
                                        Surface(
                                            onClick = { selectedCell = key },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(6.dp)) {
                                                Text(key, style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(display.ifBlank { "—" }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    scope.launch {
                                        val sheet = StudioSpreadsheetDraft("Sheet1", rows = 6, cols = 3, cells = cells)
                                        val file = File(exportDir, "sheet_${System.currentTimeMillis() % 10000}.xlsx")
                                        val res = withContext(Dispatchers.IO) {
                                            OfficeStudioExporter.writeBytesAtomically(file, OfficeStudioExporter.exportXlsxBytes(sheet))
                                        }
                                        onNotice(res.fold({ "Exported XLSX: ${it.name}" }, { "Error: ${it.message}" }))
                                    }
                                }, modifier = Modifier.testTag("office_export_xlsx_button")) { Text("Export XLSX") }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        val sheet = StudioSpreadsheetDraft("Sheet1", rows = 6, cols = 3, cells = cells)
                                        val file = File(exportDir, "sheet_${System.currentTimeMillis() % 10000}.csv")
                                        val res = withContext(Dispatchers.IO) {
                                            OfficeStudioExporter.writeBytesAtomically(file, OfficeStudioExporter.exportSpreadsheetCsv(sheet).toByteArray())
                                        }
                                        onNotice(res.fold({ "Exported CSV: ${it.name}" }, { "Error: ${it.message}" }))
                                    }
                                }) { Text("Export CSV") }
                            }
                        }
                    }
                }
            }

            OfficeSuiteTab.PRESENTATION -> {
                item(key = "off_slides_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            slides.add(StudioPresentationSlide("Slide ${slides.size + 1}", "• Add bullet point"))
                            activeSlideIdx = slides.lastIndex
                        }) { Text("+ Add Slide") }
                        OutlinedButton(onClick = { presentingMode = !presentingMode }) {
                            Text(if (presentingMode) "Edit Mode" else "Present")
                        }
                    }
                }

                if (presentingMode) {
                    val slide = slides.getOrNull(activeSlideIdx)
                    if (slide != null) {
                        item(key = "off_present") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF0A1018),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text(slide.title, style = MaterialTheme.typography.headlineMedium, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                    Text(slide.bulletText, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        TextButton(enabled = activeSlideIdx > 0, onClick = { activeSlideIdx-- }) { Text("← Prev") }
                                        Text("${activeSlideIdx + 1} / ${slides.size}", style = TelemetryMonoSmall, color = Color.Gray)
                                        TextButton(enabled = activeSlideIdx < slides.lastIndex, onClick = { activeSlideIdx++ }) { Text("Next →") }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(slides) { idx, slide ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), highlighted = idx == activeSlideIdx) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text("SLIDE ${idx + 1}", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                                    Row {
                                        TextButton(onClick = { slides.add(idx + 1, slide.copy(title = "${slide.title} (Copy)")) }) { Text("Dup") }
                                        TextButton(enabled = slides.size > 1, onClick = {
                                            slides.removeAt(idx)
                                            activeSlideIdx = activeSlideIdx.coerceAtMost(slides.lastIndex)
                                        }) { Text("Del") }
                                    }
                                }
                                OutlinedTextField(
                                    value = slide.title,
                                    onValueChange = { slides[idx] = slide.copy(title = it) },
                                    label = { Text("Slide Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = slide.bulletText,
                                    onValueChange = { slides[idx] = slide.copy(bulletText = it) },
                                    label = { Text("Bullets / Content") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item(key = "off_slides_export") {
                    Button(
                        onClick = {
                            scope.launch {
                                val combined = slides.joinToString("\n\n---\n\n") { "${it.title}\n${it.bulletText}" }
                                val file = File(exportDir, "Slides_${System.currentTimeMillis() % 10000}.pdf")
                                val res = withContext(Dispatchers.IO) {
                                    pdfEngine.createPdfFromText("Presentation", combined, file)
                                }
                                onNotice(res.fold({ "Exported Slides PDF: ${it.name}" }, { "Error: ${it.message}" }))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export Presentation to PDF") }
                }
            }
        }
    }
}
