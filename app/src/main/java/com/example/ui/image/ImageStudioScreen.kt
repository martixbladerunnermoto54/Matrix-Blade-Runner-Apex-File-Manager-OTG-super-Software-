package com.example.ui.image

import android.graphics.Bitmap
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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.image.ImageEditRecipe
import com.example.data.image.ImageExportFormat
import com.example.data.image.ImageFilterPreset
import com.example.data.image.ImageRecipeMath
import com.example.data.image.ImageStudioEngine
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TelemetryMonoSmall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStudioScreen(
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(context) { ImageStudioEngine(context) }

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var recipe by remember { mutableStateOf(ImageEditRecipe()) }
    var compareOriginal by remember { mutableStateOf(false) }

    val exportDir = remember(context) {
        File(context.getExternalFilesDir(null) ?: context.filesDir, "BladeRunnerImages").apply { mkdirs() }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { engine.loadBoundedBitmap(uri, maxDimensionPx = 1280) }
            if (loaded != null) {
                sourceBitmap = loaded
                recipe = ImageEditRecipe()
                compareOriginal = false
            } else {
                onNotice("Unable to decode selected image.")
            }
        }
    }

    LaunchedEffect(sourceBitmap, recipe) {
        val src = sourceBitmap ?: return@LaunchedEffect
        val rendered = withContext(Dispatchers.Default) { engine.renderRecipe(src, recipe) }
        previewBitmap = rendered
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("image_studio_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "img_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("BladeRunner Image Studio", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("NON-DESTRUCTIVE EDITOR • FILTERS • WATERMARK • RESIZE • CONVERT", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("image_studio_pick_button")
                    ) { Text(if (sourceBitmap == null) "Pick Photo" else "Change Photo") }
                    if (sourceBitmap != null) {
                        OutlinedButton(onClick = { recipe = ImageEditRecipe() }) { Text("Reset Edits") }
                    }
                }
            }
        }

        val activePreview = if (compareOriginal) sourceBitmap else previewBitmap
        if (activePreview != null && sourceBitmap != null) {
            item(key = "img_preview") {
                val (tw, th) = ImageRecipeMath.buildTargetDimensions(
                    sourceBitmap?.width ?: 1,
                    sourceBitmap?.height ?: 1,
                    recipe.cropInsetPercent,
                    recipe.scalePercent
                )
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(
                                if (compareOriginal) "BEFORE (ORIGINAL)" else "AFTER • ${tw}×${th}px • ${recipe.exportFormat.label}",
                                style = TelemetryMonoSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Before/After", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = compareOriginal, onCheckedChange = { compareOriginal = it })
                            }
                        }
                        Image(
                            bitmap = activePreview.asImageBitmap(),
                            contentDescription = "Image Studio preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 360.dp)
                        )
                    }
                }
            }

            item(key = "img_transform") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TRANSFORM & FILTERS", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { recipe = recipe.copy(rotationDegrees = (recipe.rotationDegrees + 90) % 360) }) { Text("Rotate 90°") }
                            OutlinedButton(onClick = { recipe = recipe.copy(flipHorizontal = !recipe.flipHorizontal) }) { Text("Flip H") }
                            OutlinedButton(onClick = { recipe = recipe.copy(flipVertical = !recipe.flipVertical) }) { Text("Flip V") }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ImageFilterPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = recipe.filterPreset == preset,
                                    onClick = { recipe = recipe.copy(filterPreset = preset) },
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "img_adjust") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("COLOR & CROP", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Brightness (${recipe.brightness.toInt()})", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.brightness, onValueChange = { recipe = recipe.copy(brightness = it) }, valueRange = -80f..80f)
                        Text("Contrast (${"%.2f".format(recipe.contrast)}x)", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.contrast, onValueChange = { recipe = recipe.copy(contrast = it) }, valueRange = 0.5f..1.8f)
                        Text("Saturation (${"%.2f".format(recipe.saturation)}x)", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.saturation, onValueChange = { recipe = recipe.copy(saturation = it) }, valueRange = 0f..2f)
                        Text("Exposure (${"%.2f".format(recipe.exposure)} EV)", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.exposure, onValueChange = { recipe = recipe.copy(exposure = it) }, valueRange = -1f..1f)
                        Text("Gamma (${"%.2f".format(recipe.gamma)})", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.gamma, onValueChange = { recipe = recipe.copy(gamma = it) }, valueRange = 0.6f..1.8f)
                        Text("Crop Inset (${(recipe.cropInsetPercent * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.cropInsetPercent, onValueChange = { recipe = recipe.copy(cropInsetPercent = it) }, valueRange = 0f..0.3f)
                        Text("Resize Scale (${recipe.scalePercent}%)", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.scalePercent.toFloat(), onValueChange = { recipe = recipe.copy(scalePercent = it.toInt()) }, valueRange = 25f..100f)
                    }
                }
            }

            item(key = "img_export") {
                GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TEXT, WATERMARK & EXPORT", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(value = recipe.overlayText, onValueChange = { recipe = recipe.copy(overlayText = it) }, label = { Text("Text overlay (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = recipe.watermarkText, onValueChange = { recipe = recipe.copy(watermarkText = it) }, label = { Text("Watermark (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImageExportFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = recipe.exportFormat == fmt,
                                    onClick = { recipe = recipe.copy(exportFormat = fmt) },
                                    label = { Text(fmt.label) }
                                )
                            }
                        }
                        Text("Compression Quality (${recipe.quality}%)", style = MaterialTheme.typography.bodySmall)
                        Slider(value = recipe.quality.toFloat(), onValueChange = { recipe = recipe.copy(quality = it.toInt()) }, valueRange = 25f..100f)
                        Button(
                            onClick = {
                                val bmp = previewBitmap ?: return@Button
                                scope.launch {
                                    val file = File(exportDir, "edited_${System.currentTimeMillis() % 100000}.${recipe.exportFormat.extension}")
                                    val res = withContext(Dispatchers.IO) {
                                        engine.exportBitmapAtomic(bmp, file, recipe.exportFormat, recipe.quality)
                                    }
                                    onNotice(res.fold({ "Saved copy: ${it.name} (original untouched)" }, { "Export failed: ${it.message}" }))
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("image_studio_export_button")
                        ) { Text("Save Edited Copy (${recipe.exportFormat.label})") }
                    }
                }
            }
        }
    }
}
