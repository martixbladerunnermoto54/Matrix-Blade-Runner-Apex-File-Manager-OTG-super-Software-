package com.example.ui.security

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.security.AdvancedSecurityToolkit
import com.example.data.security.ExtendedFileHashes
import com.example.data.security.FileSignatureAudit
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalCyberGlass
import com.example.ui.theme.TelemetryMonoSmall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SecurityLabTab(val label: String) {
    QR("QR Generator"),
    PASSWORD("Password"),
    FORMAT("JSON / XML"),
    HEX("Hex Preview")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityUtilitiesStudioDialog(
    initialText: String = "",
    initialHexBytes: ByteArray = byteArrayOf(),
    onNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val glass = LocalCyberGlass.current
    var activeTab by remember { mutableStateOf(SecurityLabTab.QR) }

    // QR state
    var qrInput by remember { mutableStateOf(initialText.ifBlank { "BladeRunner OTG Offline Suite" }) }
    val qrMatrix = remember(qrInput) {
        if (qrInput.isNotBlank()) AdvancedSecurityToolkit.generateQrMatrix(qrInput) else null
    }

    // Password state
    var pwLength by remember { mutableIntStateOf(20) }
    var pwUpper by remember { mutableStateOf(true) }
    var pwLower by remember { mutableStateOf(true) }
    var pwDigits by remember { mutableStateOf(true) }
    var pwSymbols by remember { mutableStateOf(true) }
    var generatedPassword by remember {
        mutableStateOf(AdvancedSecurityToolkit.generatePassword(20, true, true, true, true))
    }

    // JSON / XML state
    var structuredInput by remember { mutableStateOf("""{"app":"BladeRunner OTG","offline":true,"modules":13}""") }
    var structuredOutput by remember { mutableStateOf("") }
    var structuredError by remember { mutableStateOf<String?>(null) }

    // Real file Hex + Signature + 4-Hash audit state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inspectedFileName by remember { mutableStateOf<String?>(null) }
    var inspectedHeaderBytes by remember { mutableStateOf(initialHexBytes) }
    var inspectedHashes by remember { mutableStateOf<ExtendedFileHashes?>(null) }
    var inspectingFile by remember { mutableStateOf(false) }

    val inspectFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            inspectingFile = true
            var name = uri.lastPathSegment?.substringAfterLast('/') ?: "file.bin"
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) name = c.getString(0) ?: name
                }
            }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val header = ByteArray(512)
                    var readCount = 0
                    context.contentResolver.openInputStream(uri)?.use { s ->
                        while (readCount < header.size) {
                            val n = s.read(header, readCount, header.size - readCount)
                            if (n <= 0) break
                            readCount += n
                        }
                    } ?: error("Cannot read selected file")
                    val hashes = context.contentResolver.openInputStream(uri)?.use { s ->
                        AdvancedSecurityToolkit.computeAllHashes(s)
                    } ?: error("Cannot hash selected file")
                    header.copyOf(readCount) to hashes
                }
            }
            inspectingFile = false
            result.onSuccess { (hdr, hashes) ->
                inspectedFileName = name
                inspectedHeaderBytes = hdr
                inspectedHashes = hashes
                onNotice("Audited $name (hex, signature & 4 hashes)")
            }.onFailure { err ->
                onNotice("Inspect failed: ${err.message}")
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("security_utilities_dialog"),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Security & Utility Lab", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("100% OFFLINE • QR • PASSWORDS • JSON/XML • HEX", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SecurityLabTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("security_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                when (activeTab) {
                    SecurityLabTab.QR -> {
                        OutlinedTextField(
                            value = qrInput,
                            onValueChange = { qrInput = it },
                            label = { Text("Text or offline payload (up to 78 UTF-8 bytes)") },
                            modifier = Modifier.fillMaxWidth().testTag("qr_payload_input")
                        )
                        if (qrMatrix != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .padding(16.dp)
                            ) {
                                Canvas(modifier = Modifier.size(196.dp)) {
                                    val count = qrMatrix.size
                                    val cellW = size.width / count
                                    val cellH = size.height / count
                                    for (y in 0 until count) {
                                        for (x in 0 until count) {
                                            if (qrMatrix[y][x]) {
                                                drawRect(
                                                    color = Color.Black,
                                                    topLeft = Offset(x * cellW, y * cellH),
                                                    size = Size(cellW + 0.6f, cellH + 0.6f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                "Generated locally using pure-Kotlin ISO/IEC 18004 Version ${((qrMatrix.size - 17) / 4)} ECC-L.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                if (qrInput.isBlank()) "Enter text to generate a QR code."
                                else "Payload exceeds 78 UTF-8 bytes (Version 4 limit). Shorten text to generate QR matrix.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (qrInput.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else glass.statusWarn
                            )
                        }
                    }

                    SecurityLabTab.PASSWORD -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(generatedPassword, style = TelemetryMonoSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        generatedPassword = AdvancedSecurityToolkit.generatePassword(pwLength, pwUpper, pwLower, pwDigits, pwSymbols)
                                    }) { Text("Regenerate") }
                                    OutlinedButton(onClick = {
                                        clipboard.setText(AnnotatedString(generatedPassword))
                                        onNotice("Password copied to clipboard")
                                    }) { Text("Copy") }
                                }
                            }
                        }
                        Text("Length: $pwLength chars", style = MaterialTheme.typography.bodySmall)
                        Slider(value = pwLength.toFloat(), onValueChange = { pwLength = it.toInt() }, valueRange = 8f..64f)
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Uppercase (A–Z)"); Switch(pwUpper, { pwUpper = it })
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Lowercase (a–z)"); Switch(pwLower, { pwLower = it })
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Digits (2–9)"); Switch(pwDigits, { pwDigits = it })
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Symbols (!@#...)"); Switch(pwSymbols, { pwSymbols = it })
                        }
                    }

                    SecurityLabTab.FORMAT -> {
                        OutlinedTextField(
                            value = structuredInput,
                            onValueChange = { structuredInput = it },
                            label = { Text("JSON or XML source") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val res = AdvancedSecurityToolkit.prettyFormatJson(structuredInput)
                                structuredOutput = res.getOrDefault("")
                                structuredError = res.exceptionOrNull()?.message
                            }) { Text("Format JSON") }
                            OutlinedButton(onClick = {
                                structuredOutput = AdvancedSecurityToolkit.prettyFormatXml(structuredInput)
                                structuredError = null
                            }) { Text("Format XML") }
                        }
                        structuredError?.let {
                            Text("Error: $it", style = MaterialTheme.typography.bodySmall, color = glass.statusError)
                        }
                        if (structuredOutput.isNotBlank()) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    structuredOutput,
                                    style = TelemetryMonoSmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    SecurityLabTab.HEX -> {
                        Button(
                            onClick = { inspectFileLauncher.launch(arrayOf("*/*")) },
                            enabled = !inspectingFile,
                            modifier = Modifier.fillMaxWidth().testTag("security_inspect_file_button")
                        ) {
                            Text(if (inspectingFile) "Auditing File…" else "Inspect Local File (Hex + Magic + 4 Hashes)")
                        }
                        val activeBytes = if (inspectedHeaderBytes.isNotEmpty()) inspectedHeaderBytes else structuredInput.toByteArray(Charsets.UTF_8)
                        val activeName = inspectedFileName ?: "sample.bin"
                        val dump = remember(activeBytes) {
                            AdvancedSecurityToolkit.formatHexDump(activeBytes, baseOffset = 0L, maxBytes = 512)
                        }
                        val sig: FileSignatureAudit = remember(activeName, activeBytes) {
                            AdvancedSecurityToolkit.inspectSignature(activeName, activeBytes)
                        }
                        Text("File: $activeName", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Detected Signature: ${sig.detectedFormat} (${sig.detectedMime})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        if (sig.hasExtensionMismatch) {
                            Text(
                                "⚠ Extension mismatch: ${sig.mismatchNote ?: "File header does not match extension"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.statusWarn
                            )
                        }
                        inspectedHashes?.let { h ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("CRYPTOGRAPHIC HASHES", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("MD5: ${h.md5}", style = TelemetryMonoSmall)
                                    Text("SHA-1: ${h.sha1}", style = TelemetryMonoSmall)
                                    Text("SHA-256: ${h.sha256}", style = TelemetryMonoSmall)
                                    Text("SHA-512: ${h.sha512.take(48)}…", style = TelemetryMonoSmall)
                                }
                            }
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(dump, style = TelemetryMonoSmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    "Note on flash storage: Wear-leveling on SSDs, UFS, eMMC, and SD/USB flash prevents reliable physical overwriting of deleted blocks. Use the Safe Vault for sensitive files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
