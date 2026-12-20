package com.example.data.paperkite

import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * PaperKite — Read, Write, Organize.
 * Pure-Kotlin reader engine supporting EPUB (ZIP/OPF/XHTML), Markdown, HTML, RTF, and TXT
 * with chapter extraction, bookmarks, highlights, reading themes & text search.
 */
enum class PaperKiteTheme(val label: String, val bgArgb: Long, val inkArgb: Long) {
    PAPER_LIGHT("Paper Day", 0xFFFAF6EEL, 0xFF1F1B16L),
    SEPIA("Warm Sepia", 0xFFF2E6CFL, 0xFF3E2F1CL),
    CYBER_NIGHT("Cyber Night", 0xFF0A0F14L, 0xFFE3EEF7L),
    AMOLED("AMOLED Black", 0xFF000000L, 0xFFD9E1E8L)
}

data class PaperKiteChapter(
    val title: String,
    val body: String
)

data class PaperKiteDocument(
    val title: String,
    val author: String = "",
    val formatLabel: String,
    val chapters: List<PaperKiteChapter>
)

data class PaperKiteBookmark(
    val id: String,
    val documentTitle: String,
    val chapterIndex: Int,
    val excerpt: String,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

object PaperKiteParser {

    fun parseFromExtension(fileName: String, input: InputStream): PaperKiteDocument {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "epub" -> parseEpub(fileName, input)
            "md", "markdown" -> {
                val text = input.bufferedReader(Charsets.UTF_8).readText()
                parseMarkdown(fileName.substringBeforeLast('.'), text)
            }
            "html", "htm", "xhtml" -> {
                val html = input.bufferedReader(Charsets.UTF_8).readText()
                PaperKiteDocument(
                    title = extractHtmlTitle(html) ?: fileName.substringBeforeLast('.'),
                    formatLabel = "HTML",
                    chapters = listOf(PaperKiteChapter("Document", stripHtmlToText(html)))
                )
            }
            "rtf" -> {
                val rtf = input.bufferedReader(Charsets.UTF_8).readText()
                PaperKiteDocument(
                    title = fileName.substringBeforeLast('.'),
                    formatLabel = "RTF",
                    chapters = listOf(PaperKiteChapter("Document", stripRtfToText(rtf)))
                )
            }
            else -> {
                val txt = input.bufferedReader(Charsets.UTF_8).readText()
                PaperKiteDocument(
                    title = fileName.substringBeforeLast('.'),
                    formatLabel = ext.uppercase(Locale.ROOT).ifEmpty { "TXT" },
                    chapters = chunkPlainText(txt)
                )
            }
        }
    }

    fun parseMarkdown(title: String, markdown: String): PaperKiteDocument {
        val chapters = mutableListOf<PaperKiteChapter>()
        var currentTitle = title.ifBlank { "Chapter 1" }
        val currentBody = StringBuilder()

        for (line in markdown.lines()) {
            if (line.startsWith("# ")) {
                if (currentBody.isNotBlank()) {
                    chapters.add(PaperKiteChapter(currentTitle, currentBody.toString().trim()))
                    currentBody.setLength(0)
                }
                currentTitle = line.removePrefix("# ").trim()
            } else {
                val formatted = line
                    .replace(Regex("^##+\\s*"), "▸ ")
                    .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
                    .replace(Regex("`([^`]+)`"), "$1")
                currentBody.appendLine(formatted)
            }
        }
        if (currentBody.isNotBlank() || chapters.isEmpty()) {
            chapters.add(PaperKiteChapter(currentTitle, currentBody.toString().trim()))
        }
        return PaperKiteDocument(title = title, formatLabel = "Markdown", chapters = chapters)
    }

    fun parseEpub(fileName: String, input: InputStream): PaperKiteDocument {
        val entries = linkedMapOf<String, String>()
        var totalChars = 0
        val maxTotalChars = 8_000_000 // Bounded for low-RAM devices
        ZipInputStream(input).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val name = entry.name
                val lower = name.lowercase(Locale.ROOT)
                if (!entry.isDirectory && (lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm") || lower.endsWith(".opf"))) {
                    val remaining = (maxTotalChars - totalChars).coerceAtLeast(0)
                    if (remaining > 0) {
                        val content = readBoundedUtf8(zis, remaining.coerceAtMost(500_000))
                        entries[name] = content
                        totalChars += content.length
                    }
                }
                zis.closeEntry()
            }
        }

        val opfEntry = entries.entries.firstOrNull { it.key.lowercase(Locale.ROOT).endsWith(".opf") }?.value.orEmpty()
        val bookTitle = Regex("(?is)<dc:title[^>]*>(.*?)</dc:title>").find(opfEntry)?.groupValues?.getOrNull(1)
            ?.let(::stripHtmlToText)?.ifBlank { null } ?: fileName.substringBeforeLast('.')
        val author = Regex("(?is)<dc:creator[^>]*>(.*?)</dc:creator>").find(opfEntry)?.groupValues?.getOrNull(1)
            ?.let(::stripHtmlToText).orEmpty()

        val chapters = entries.entries
            .filter { !it.key.lowercase(Locale.ROOT).endsWith(".opf") }
            .sortedBy { it.key }
            .mapNotNull { (path, html) ->
                val text = stripHtmlToText(html)
                if (text.length < 20) null
                else PaperKiteChapter(
                    title = extractHtmlTitle(html) ?: path.substringAfterLast('/').substringBeforeLast('.'),
                    body = text
                )
            }
            .ifEmpty { listOf(PaperKiteChapter("Content", "No readable XHTML chapters found inside this EPUB container.")) }

        return PaperKiteDocument(
            title = bookTitle,
            author = author,
            formatLabel = "EPUB",
            chapters = chapters
        )
    }

    fun stripHtmlToText(html: String): String =
        html.replace(Regex("(?is)<script.*?</script>"), "")
            .replace(Regex("(?is)<style.*?</style>"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|div|h[1-6]|li|section|article|blockquote)>"), "\n\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

    fun stripRtfToText(rtf: String): String =
        rtf.replace(Regex("\\{\\\\\\*[^{}]*\\}"), "")
            .replace(Regex("\\{\\\\(?:fonttbl|colortbl|stylesheet|info|generator)[^{}]*\\}"), "")
            .replace(Regex("\\\\par\\b"), "\n")
            .replace(Regex("\\\\line\\b"), "\n")
            .replace(Regex("\\\\tab\\b"), "    ")
            .replace(Regex("\\\\'[0-9a-fA-F]{2}"), "")
            .replace(Regex("\\\\[a-zA-Z]+-?\\d*\\s?"), "")
            .replace("{", "")
            .replace("}", "")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

    fun searchInDocument(doc: PaperKiteDocument, query: String): List<Pair<Int, String>> {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return emptyList()
        val hits = mutableListOf<Pair<Int, String>>()
        doc.chapters.forEachIndexed { idx, ch ->
            val lower = ch.body.lowercase(Locale.ROOT)
            var pos = lower.indexOf(needle)
            var chapterHits = 0
            while (pos >= 0 && chapterHits < 5 && hits.size < 40) {
                val start = (pos - 36).coerceAtLeast(0)
                val end = (pos + needle.length + 52).coerceAtMost(ch.body.length)
                hits.add(idx to ch.body.substring(start, end).replace('\n', ' '))
                pos = lower.indexOf(needle, pos + needle.length)
                chapterHits++
            }
        }
        return hits
    }

    private fun extractHtmlTitle(html: String): String? =
        Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.groupValues?.getOrNull(1)?.let(::stripHtmlToText)?.ifBlank { null }

    private fun chunkPlainText(text: String, chunkSize: Int = 18_000): List<PaperKiteChapter> {
        if (text.length <= chunkSize) return listOf(PaperKiteChapter("Document", text))
        val chapters = mutableListOf<PaperKiteChapter>()
        var offset = 0
        var part = 1
        while (offset < text.length) {
            val end = (offset + chunkSize).coerceAtMost(text.length)
            chapters.add(PaperKiteChapter("Section $part", text.substring(offset, end)))
            offset = end
            part++
        }
        return chapters
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
        val buffer = ByteArray(4096)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (total < maxBytes) {
            val toRead = (maxBytes - total).coerceAtMost(buffer.size)
            val r = input.read(buffer, 0, toRead)
            if (r < 0) break
            out.write(buffer, 0, r)
            total += r
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
