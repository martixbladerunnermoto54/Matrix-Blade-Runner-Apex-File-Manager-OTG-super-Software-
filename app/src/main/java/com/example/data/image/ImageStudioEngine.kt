package com.example.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.core.graphics.createBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.pow

/**
 * BladeRunner Image Studio — Non-destructive image editing recipe & Android Canvas/ColorMatrix engine.
 * Preserves original files unless explicitly overwritten.
 */
enum class ImageFilterPreset(val label: String) {
    NONE("Original"),
    GRAYSCALE("Grayscale"),
    HIGH_CONTRAST_BW("Document B&W"),
    SEPIA("Warm Sepia"),
    CYBER_NOIR("Cyber-Noir"),
    COOL_CINEMA("Cool Cinema"),
    INVERT("Invert")
}

enum class ImageExportFormat(val label: String, val extension: String) {
    JPEG("JPEG", "jpg"),
    PNG("PNG", "png"),
    WEBP("WebP", "webp")
}

data class NormalizedStroke(
    val points: List<Pair<Float, Float>>,
    val colorArgb: Int = Color.CYAN,
    val widthDp: Float = 4f
)

data class ImageEditRecipe(
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val brightness: Float = 0f,     // -100..100
    val contrast: Float = 1f,       // 0.5..2.0
    val saturation: Float = 1f,     // 0.0..2.0
    val exposure: Float = 0f,       // -1.0..1.0 EV stops
    val gamma: Float = 1f,          // 0.6..1.8
    val filterPreset: ImageFilterPreset = ImageFilterPreset.NONE,
    val watermarkText: String = "",
    val overlayText: String = "",
    val cropInsetPercent: Float = 0f, // 0..0.35 uniform crop zoom
    val scalePercent: Int = 100,      // 25..100
    val exportFormat: ImageExportFormat = ImageExportFormat.JPEG,
    val quality: Int = 92,            // 20..100
    val strokes: List<NormalizedStroke> = emptyList()
)

object ImageRecipeMath {
    fun buildTargetDimensions(srcWidth: Int, srcHeight: Int, cropInsetPercent: Float, scalePercent: Int): Pair<Int, Int> {
        val inset = cropInsetPercent.coerceIn(0f, 0.35f)
        val croppedW = (srcWidth * (1f - inset * 2f)).toInt().coerceAtLeast(1)
        val croppedH = (srcHeight * (1f - inset * 2f)).toInt().coerceAtLeast(1)
        val scale = (scalePercent.coerceIn(10, 200) / 100f)
        return (croppedW * scale).toInt().coerceAtLeast(1) to (croppedH * scale).toInt().coerceAtLeast(1)
    }

    fun buildCombinedColorMatrixArray(recipe: ImageEditRecipe): FloatArray {
        val expGain = 2f.pow(recipe.exposure.coerceIn(-1f, 1f))
        val gammaBias = (1f - recipe.gamma.coerceIn(0.6f, 1.8f)) * 45f
        val contrast = recipe.contrast.coerceIn(0.5f, 2.0f) * expGain
        val translate = (1f - recipe.contrast.coerceIn(0.5f, 2.0f)) * 128f + recipe.brightness.coerceIn(-100f, 100f) * 1.4f + gammaBias

        val base = floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
        return base
    }
}

class ImageStudioEngine(private val context: Context) {

    fun loadBoundedBitmap(uri: Uri, maxDimensionPx: Int = 1400): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (opts.outWidth / sample > maxDimensionPx * 2 || opts.outHeight / sample > maxDimensionPx * 2) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    fun renderRecipe(source: Bitmap, recipe: ImageEditRecipe): Bitmap {
        val inset = recipe.cropInsetPercent.coerceIn(0f, 0.35f)
        val cx = (source.width * inset).toInt()
        val cy = (source.height * inset).toInt()
        val cw = (source.width - cx * 2).coerceAtLeast(1)
        val ch = (source.height - cy * 2).coerceAtLeast(1)
        val cropped = Bitmap.createBitmap(source, cx, cy, cw, ch)

        val transform = Matrix().apply {
            val sx = if (recipe.flipHorizontal) -1f else 1f
            val sy = if (recipe.flipVertical) -1f else 1f
            postScale(sx, sy)
            if (recipe.rotationDegrees % 360 != 0) postRotate(recipe.rotationDegrees.toFloat())
        }
        val oriented = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, transform, true)
        if (oriented !== cropped && cropped !== source) cropped.recycle()

        val scale = (recipe.scalePercent.coerceIn(25, 100) / 100f)
        val outW = (oriented.width * scale).toInt().coerceAtLeast(1)
        val outH = (oriented.height * scale).toInt().coerceAtLeast(1)
        val result = createBitmap(outW, outH)
        val canvas = Canvas(result)

        val colorMatrix = ColorMatrix()
        colorMatrix.setSaturation(
            if (recipe.filterPreset == ImageFilterPreset.GRAYSCALE || recipe.filterPreset == ImageFilterPreset.HIGH_CONTRAST_BW) 0f
            else recipe.saturation.coerceIn(0f, 2f)
        )
        colorMatrix.postConcat(ColorMatrix(ImageRecipeMath.buildCombinedColorMatrixArray(recipe)))
        when (recipe.filterPreset) {
            ImageFilterPreset.HIGH_CONTRAST_BW -> colorMatrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.7f, 0f, 0f, 0f, -85f,
                        0f, 1.7f, 0f, 0f, -85f,
                        0f, 0f, 1.7f, 0f, -85f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ImageFilterPreset.SEPIA -> colorMatrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ImageFilterPreset.CYBER_NOIR -> colorMatrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.85f, 0f, 0.12f, 0f, -12f,
                        0f, 1.12f, 0.12f, 0f, 6f,
                        0.08f, 0.15f, 1.25f, 0f, 14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ImageFilterPreset.COOL_CINEMA -> colorMatrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.92f, 0f, 0f, 0f, -4f,
                        0f, 1.0f, 0f, 0f, 2f,
                        0f, 0f, 1.18f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ImageFilterPreset.INVERT -> colorMatrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ImageFilterPreset.NONE, ImageFilterPreset.GRAYSCALE -> Unit
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(oriented, null, android.graphics.RectF(0f, 0f, outW.toFloat(), outH.toFloat()), paint)
        if (oriented !== source) oriented.recycle()

        // Freehand annotations
        recipe.strokes.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = stroke.colorArgb
                    strokeWidth = (stroke.widthDp * (outW / 320f)).coerceIn(3f, 28f)
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                for (i in 0 until stroke.points.lastIndex) {
                    val (x1, y1) = stroke.points[i]
                    val (x2, y2) = stroke.points[i + 1]
                    canvas.drawLine(x1 * outW, y1 * outH, x2 * outW, y2 * outH, p)
                }
            }
        }

        // Overlay text
        if (recipe.overlayText.isNotBlank()) {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (outW * 0.065f).coerceIn(22f, 96f)
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
                setShadowLayer(6f, 0f, 2f, Color.BLACK)
            }
            canvas.drawText(recipe.overlayText, outW / 2f, outH - tp.textSize * 0.85f, tp)
        }

        // Watermark
        if (recipe.watermarkText.isNotBlank()) {
            val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(115, 255, 255, 255)
                textSize = (outW * 0.045f).coerceIn(18f, 64f)
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(4f, 0f, 1f, Color.BLACK)
            }
            canvas.drawText(recipe.watermarkText, outW - 18f, outH - 18f, wp)
        }

        return result
    }

    fun exportBitmapAtomic(bitmap: Bitmap, outputFile: File, format: ImageExportFormat, quality: Int): Result<File> =
        runCatching {
            val compressFormat = when (format) {
                ImageExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
                ImageExportFormat.PNG -> Bitmap.CompressFormat.PNG
                ImageExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
            val tmp = File(outputFile.parentFile ?: context.cacheDir, "${outputFile.name}.br_tmp")
            FileOutputStream(tmp).use { fos ->
                check(bitmap.compress(compressFormat, quality.coerceIn(20, 100), fos)) {
                    "Image encoder rejected output format ${format.label}"
                }
            }
            if (outputFile.exists()) outputFile.delete()
            check(tmp.renameTo(outputFile)) { "Failed to commit exported image" }
            outputFile
        }
}
