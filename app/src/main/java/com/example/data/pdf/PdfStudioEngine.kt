package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * BladeRunner PDF Studio — Real offline PDF Reader, Creator, Page Organizer,
 * Watermarker, Annotation/Signature Flattener & Raster-Redaction Engine.
 *
 * Uses Android SDK PdfRenderer + PdfDocument (zero native C++/JNI bloat).
 * Honest disclosure: Embedded PDF text rewriting is distinct from visual overlays/annotations.
 */
data class PdfPagePlanItem(
    val sourceUriString: String,
    val sourceFileName: String,
    val sourcePageIndex: Int,
    val rotationDegrees: Int = 0,
    val watermarkText: String = "",
    val headerText: String = "",
    val footerText: String = "",
    val redactBoxesNormalized: List<NormalizedRect> = emptyList()
)

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class PdfAnnotationOverlay(
    val pageIndex: Int,
    val text: String,
    val normalizedX: Float,
    val normalizedY: Float,
    val colorArgb: Int = 0xFF1565C0.toInt(),
    val isHighlight: Boolean = false
)

object PdfStudioPlanner {
    fun reorderPage(list: List<PdfPagePlanItem>, fromIndex: Int, delta: Int): List<PdfPagePlanItem> {
        if (fromIndex !in list.indices) return list
        val toIndex = (fromIndex + delta).coerceIn(0, list.lastIndex)
        if (fromIndex == toIndex) return list
        val mutable = list.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun rotatePage(list: List<PdfPagePlanItem>, index: Int, degreesDelta: Int = 90): List<PdfPagePlanItem> {
        if (index !in list.indices) return list
        return list.mapIndexed { idx, item ->
            if (idx == index) item.copy(rotationDegrees = (item.rotationDegrees + degreesDelta + 360) % 360)
            else item
        }
    }

    fun removePage(list: List<PdfPagePlanItem>, index: Int): List<PdfPagePlanItem> {
        if (index !in list.indices) return list
        return list.filterIndexed { idx, _ -> idx != index }
    }

    fun htmlToPlainText(html: String): String =
        html.replace(Regex("(?is)<script.*?</script>"), "")
            .replace(Regex("(?is)<style.*?</style>"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|div|h[1-6]|li|tr)>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&nbsp;", " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
}

class PdfStudioEngine(private val context: Context) {

    fun inspectPageCount(uri: Uri): Result<Int> = runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        } ?: error("Unable to open PDF descriptor")
    }

    fun renderPageThumbnail(
        uri: Uri,
        pageIndex: Int,
        maxDimensionPx: Int = 960,
        nightInvert: Boolean = false
    ): Result<Bitmap> = runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                require(pageIndex in 0 until renderer.pageCount) { "Page index out of bounds" }
                renderer.openPage(pageIndex).use { page ->
                    val scale = min(
                        maxDimensionPx.toFloat() / page.width.coerceAtLeast(1),
                        maxDimensionPx.toFloat() / page.height.coerceAtLeast(1)
                    ).coerceIn(0.25f, 3.0f)
                    val w = (page.width * scale).toInt().coerceAtLeast(1)
                    val h = (page.height * scale).toInt().coerceAtLeast(1)
                    val bmp = createBitmap(w, h)
                    val canvas = Canvas(bmp)
                    canvas.drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    if (nightInvert) invertBitmapInPlace(bmp) else bmp
                }
            }
        } ?: error("Unable to open PDF file")
    }

    /**
     * Rebuilds a PDF from any page plan (supports merge, split, extract, reorder, rotate,
     * delete, watermark, header/footer, page numbers, flattened annotations, and permanent
     * raster redaction). Always writes atomically to a new file.
     */
    fun exportPlanToPdf(
        pages: List<PdfPagePlanItem>,
        outputFile: File,
        globalWatermark: String = "",
        globalHeader: String = "",
        globalFooter: String = "",
        includePageNumbers: Boolean = true,
        annotations: List<PdfAnnotationOverlay> = emptyList(),
        renderDpiScale: Float = 1.6f
    ): Result<File> = runCatching {
        require(pages.isNotEmpty()) { "Select at least one page to export." }
        val tmpFile = File(outputFile.parentFile ?: context.cacheDir, "${outputFile.name}.br_tmp")
        val doc = PdfDocument()
        try {
            val openDescriptors = mutableMapOf<String, ParcelFileDescriptor>()
            val openRenderers = mutableMapOf<String, PdfRenderer>()
            try {
                pages.forEachIndexed { outIdx, plan ->
                    val pfd = openDescriptors.getOrPut(plan.sourceUriString) {
                        val uri = plan.sourceUriString.toUri()
                        context.contentResolver.openFileDescriptor(uri, "r")
                            ?: error("Cannot read source PDF: ${plan.sourceFileName}")
                    }
                    val renderer = openRenderers.getOrPut(plan.sourceUriString) {
                        PdfRenderer(pfd)
                    }
                    if (plan.sourcePageIndex !in 0 until renderer.pageCount) return@forEachIndexed
                    renderer.openPage(plan.sourcePageIndex).use { srcPage ->
                        val rotated = plan.rotationDegrees % 180 != 0
                        val pageW = if (rotated) srcPage.height else srcPage.width
                        val pageH = if (rotated) srcPage.width else srcPage.height
                        val bitmapW = (srcPage.width * renderDpiScale).toInt().coerceIn(300, 2000)
                        val bitmapH = (srcPage.height * renderDpiScale).toInt().coerceIn(300, 2600)
                        val rawBmp = createBitmap(bitmapW, bitmapH)
                        val rawCanvas = Canvas(rawBmp)
                        rawCanvas.drawColor(Color.WHITE)
                        srcPage.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                        val finalBmp = if (plan.rotationDegrees % 360 != 0) {
                            val mat = Matrix().apply { postRotate(plan.rotationDegrees.toFloat()) }
                            val rot = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, mat, true)
                            if (rot !== rawBmp) rawBmp.recycle()
                            rot
                        } else rawBmp

                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, outIdx + 1).create()
                        val outPage = doc.startPage(pageInfo)
                        val canvas = outPage.canvas
                        canvas.drawBitmap(finalBmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), null)
                        finalBmp.recycle()

                        // Permanent visual redaction rectangles (baked over rasterized page)
                        if (plan.redactBoxesNormalized.isNotEmpty()) {
                            val redactPaint = Paint().apply {
                                color = Color.BLACK
                                style = Paint.Style.FILL
                            }
                            plan.redactBoxesNormalized.forEach { box ->
                                canvas.drawRect(
                                    box.left * pageW,
                                    box.top * pageH,
                                    box.right * pageW,
                                    box.bottom * pageH,
                                    redactPaint
                                )
                            }
                        }

                        // Flattened annotations
                        annotations.filter { it.pageIndex == outIdx }.forEach { note ->
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = note.colorArgb
                                textSize = 12f
                                typeface = Typeface.DEFAULT_BOLD
                            }
                            val x = note.normalizedX * pageW
                            val y = note.normalizedY * pageH
                            if (note.isHighlight) {
                                val bgPaint = Paint().apply {
                                    color = Color.argb(90, 255, 235, 59)
                                }
                                val w = paint.measureText(note.text) + 10f
                                canvas.drawRect(x - 4f, y - 13f, x + w, y + 4f, bgPaint)
                            }
                            canvas.drawText(note.text, x, y, paint)
                        }

                        // Watermark
                        val watermark = plan.watermarkText.ifBlank { globalWatermark }
                        if (watermark.isNotBlank()) {
                            canvas.save()
                            canvas.rotate(-35f, pageW / 2f, pageH / 2f)
                            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(46, 80, 90, 110)
                                textSize = (pageW / 10f).coerceIn(28f, 64f)
                                textAlign = Paint.Align.CENTER
                                typeface = Typeface.DEFAULT_BOLD
                            }
                            canvas.drawText(watermark, pageW / 2f, pageH / 2f, wmPaint)
                            canvas.restore()
                        }

                        // Header, Footer & Page Number
                        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.DKGRAY
                            textSize = 9.5f
                        }
                        val header = plan.headerText.ifBlank { globalHeader }
                        if (header.isNotBlank()) {
                            metaPaint.textAlign = Paint.Align.LEFT
                            canvas.drawText(header, 24f, 18f, metaPaint)
                        }
                        val footer = plan.footerText.ifBlank { globalFooter }
                        if (footer.isNotBlank()) {
                            metaPaint.textAlign = Paint.Align.LEFT
                            canvas.drawText(footer, 24f, pageH - 12f, metaPaint)
                        }
                        if (includePageNumbers) {
                            metaPaint.textAlign = Paint.Align.RIGHT
                            canvas.drawText("Page ${outIdx + 1} / ${pages.size}", pageW - 24f, pageH - 12f, metaPaint)
                        }

                        doc.finishPage(outPage)
                    }
                }
            } finally {
                openRenderers.values.forEach { runCatching { it.close() } }
                openDescriptors.values.forEach { runCatching { it.close() } }
            }
            FileOutputStream(tmpFile).use { fos -> doc.writeTo(fos) }
            if (outputFile.exists()) outputFile.delete()
            check(tmpFile.renameTo(outputFile)) { "Failed to finalize exported PDF" }
            outputFile
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        } finally {
            doc.close()
        }
    }

    /** Creates a multi-page PDF from plain text, notes, or HTML-converted content. */
    fun createPdfFromText(
        title: String,
        bodyText: String,
        outputFile: File,
        isHtml: Boolean = false,
        pageWidthPt: Int = 595, // A4 width
        pageHeightPt: Int = 842 // A4 height
    ): Result<File> = runCatching {
        val cleanText = if (isHtml) PdfStudioPlanner.htmlToPlainText(bodyText) else bodyText
        val margin = 44f
        val usableWidth = pageWidthPt - margin * 2
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 35, 42)
            textSize = 11.5f
            typeface = Typeface.DEFAULT
        }
        val lines = wrapText(cleanText, bodyPaint, usableWidth)
        val lineHeight = 16.5f
        val linesPerPage = ((pageHeightPt - margin * 2 - 34f) / lineHeight).toInt().coerceAtLeast(10)
        val doc = PdfDocument()
        val tmpFile = File(outputFile.parentFile ?: context.cacheDir, "${outputFile.name}.br_tmp")
        try {
            val totalPages = ((lines.size + linesPerPage - 1) / linesPerPage).coerceAtLeast(1)
            for (pageIdx in 0 until totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, pageIdx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                var y = margin + 16f
                if (pageIdx == 0 && title.isNotBlank()) {
                    canvas.drawText(title.take(64), margin, y, titlePaint)
                    y += 28f
                }
                val start = pageIdx * linesPerPage
                val end = (start + linesPerPage).coerceAtMost(lines.size)
                for (li in start until end) {
                    canvas.drawText(lines[li], margin, y, bodyPaint)
                    y += lineHeight
                }
                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.GRAY
                    textSize = 9f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("Page ${pageIdx + 1} of $totalPages", pageWidthPt / 2f, pageHeightPt - 20f, footerPaint)
                doc.finishPage(page)
            }
            FileOutputStream(tmpFile).use { fos -> doc.writeTo(fos) }
            if (outputFile.exists()) outputFile.delete()
            check(tmpFile.renameTo(outputFile)) { "Failed to finalize PDF" }
            outputFile
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        } finally {
            doc.close()
        }
    }

    /** Creates a clean multi-page PDF from selected photos or scanned document bitmaps. */
    fun createPdfFromImageUris(
        imageUris: List<Uri>,
        outputFile: File,
        pageWidthPt: Int = 595,
        pageHeightPt: Int = 842,
        grayscaleEnhance: Boolean = false
    ): Result<File> = runCatching {
        require(imageUris.isNotEmpty()) { "Select at least one image." }
        val doc = PdfDocument()
        val tmpFile = File(outputFile.parentFile ?: context.cacheDir, "${outputFile.name}.br_tmp")
        try {
            imageUris.forEachIndexed { idx, uri ->
                val bmp = decodeBoundedBitmap(uri, maxDim = 1650) ?: error("Unable to decode image #${idx + 1}")
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, idx + 1).create()
                    val page = doc.startPage(pageInfo)
                    val canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    val margin = 20f
                    val availW = pageWidthPt - margin * 2
                    val availH = pageHeightPt - margin * 2
                    val scale = min(availW / bmp.width, availH / bmp.height)
                    val drawW = bmp.width * scale
                    val drawH = bmp.height * scale
                    val left = (pageWidthPt - drawW) / 2f
                    val top = (pageHeightPt - drawH) / 2f
                    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
                    if (grayscaleEnhance) {
                        val cm = ColorMatrix().apply { setSaturation(0f) }
                        paint.colorFilter = ColorMatrixColorFilter(cm)
                    }
                    canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), paint)
                    doc.finishPage(page)
                } finally {
                    bmp.recycle()
                }
            }
            FileOutputStream(tmpFile).use { fos -> doc.writeTo(fos) }
            if (outputFile.exists()) outputFile.delete()
            check(tmpFile.renameTo(outputFile)) { "Failed to finalize image PDF" }
            outputFile
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        } finally {
            doc.close()
        }
    }

    private fun decodeBoundedBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        for (rawLine in text.split('\n')) {
            if (rawLine.isBlank()) {
                out.add("")
                continue
            }
            val words = rawLine.split(' ')
            val line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line.setLength(0)
                    line.append(candidate)
                } else {
                    if (line.isNotEmpty()) out.add(line.toString())
                    line.setLength(0)
                    line.append(word)
                }
            }
            if (line.isNotEmpty()) out.add(line.toString())
        }
        return out
    }

    private fun invertBitmapInPlace(bmp: Bitmap): Bitmap {
        val out = createBitmap(bmp.width, bmp.height)
        val canvas = Canvas(out)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        canvas.drawBitmap(bmp, 0f, 0f, paint)
        bmp.recycle()
        return out
    }
}
