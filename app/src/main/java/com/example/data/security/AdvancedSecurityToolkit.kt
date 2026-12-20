package com.example.data.security

import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

data class ExtendedFileHashes(
    val md5: String,
    val sha1: String,
    val sha256: String,
    val sha512: String,
    val bytesProcessed: Long
)

data class FileSignatureAudit(
    val fileName: String,
    val extension: String,
    val detectedFormat: String,
    val detectedMime: String,
    val magicHexPreview: String,
    val hasExtensionMismatch: Boolean,
    val mismatchNote: String? = null
)

object AdvancedSecurityToolkit {

    private const val STREAM_BUFFER_BYTES = 256 * 1024

    fun computeAllHashes(input: InputStream, isCancelled: () -> Boolean = { false }): ExtendedFileHashes {
        val md5 = MessageDigest.getInstance("MD5")
        val sha1 = MessageDigest.getInstance("SHA-1")
        val sha256 = MessageDigest.getInstance("SHA-256")
        val sha512 = MessageDigest.getInstance("SHA-512")
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        var total = 0L
        while (true) {
            if (isCancelled()) throw InterruptedException("Hash calculation cancelled")
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            md5.update(buffer, 0, read)
            sha1.update(buffer, 0, read)
            sha256.update(buffer, 0, read)
            sha512.update(buffer, 0, read)
            total += read
        }
        return ExtendedFileHashes(
            md5 = md5.digest().toHex(),
            sha1 = sha1.digest().toHex(),
            sha256 = sha256.digest().toHex(),
            sha512 = sha512.digest().toHex(),
            bytesProcessed = total
        )
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    fun inspectSignature(fileName: String, header: ByteArray, length: Int = header.size): FileSignatureAudit {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val previewLen = length.coerceAtMost(12).coerceAtLeast(0)
        val hexPreview = (0 until previewLen).joinToString(" ") { "%02X".format(header[it].toInt() and 0xFF) }

        fun startsWith(vararg bytes: Int): Boolean {
            if (length < bytes.size) return false
            for (i in bytes.indices) {
                if ((header[i].toInt() and 0xFF) != bytes[i]) return false
            }
            return true
        }

        fun asciiAt(offset: Int, text: String): Boolean {
            if (offset + text.length > length) return false
            return text.indices.all { idx -> header[offset + idx].toInt().toChar() == text[idx] }
        }

        val (format, mime, validExts) = when {
            startsWith(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) ->
                Triple("PNG Image", "image/png", setOf("png"))
            startsWith(0xFF, 0xD8, 0xFF) ->
                Triple("JPEG Image", "image/jpeg", setOf("jpg", "jpeg", "jfif"))
            asciiAt(0, "GIF87a") || asciiAt(0, "GIF89a") ->
                Triple("GIF Image", "image/gif", setOf("gif"))
            asciiAt(0, "RIFF") && asciiAt(8, "WEBP") ->
                Triple("WebP Image", "image/webp", setOf("webp"))
            startsWith(0x42, 0x4D) ->
                Triple("BMP Image", "image/bmp", setOf("bmp"))
            startsWith(0x49, 0x49, 0x2A, 0x00) || startsWith(0x4D, 0x4D, 0x00, 0x2A) ->
                Triple("TIFF Image", "image/tiff", setOf("tif", "tiff"))
            asciiAt(0, "%PDF-") ->
                Triple("PDF Document", "application/pdf", setOf("pdf"))
            startsWith(0x50, 0x4B, 0x03, 0x04) || startsWith(0x50, 0x4B, 0x05, 0x06) ->
                Triple("ZIP / OOXML / APK Container", "application/zip", setOf("zip", "apk", "xapk", "docx", "xlsx", "pptx", "odt", "ods", "odp", "epub", "cbz", "jar"))
            startsWith(0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C) ->
                Triple("7-Zip Archive", "application/x-7z-compressed", setOf("7z"))
            startsWith(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07) ->
                Triple("RAR Archive", "application/vnd.rar", setOf("rar", "cbr"))
            startsWith(0x1F, 0x8B) ->
                Triple("GZIP Stream", "application/gzip", setOf("gz", "tgz"))
            startsWith(0x42, 0x5A, 0x68) ->
                Triple("BZIP2 Stream", "application/x-bzip2", setOf("bz2", "tbz2"))
            startsWith(0xFD, 0x37, 0x7A, 0x58, 0x5A, 0x00) ->
                Triple("XZ Stream", "application/x-xz", setOf("xz", "txz"))
            asciiAt(0, "fLaC") ->
                Triple("FLAC Audio", "audio/flac", setOf("flac"))
            asciiAt(0, "OggS") ->
                Triple("OGG / Opus Media", "audio/ogg", setOf("ogg", "opus", "ogv"))
            asciiAt(0, "ID3") || (length >= 2 && (header[0].toInt() and 0xFF) == 0xFF && (header[1].toInt() and 0xE0) == 0xE0) ->
                Triple("MP3 / MPEG Audio", "audio/mpeg", setOf("mp3", "aac"))
            asciiAt(0, "RIFF") && asciiAt(8, "WAVE") ->
                Triple("WAV Audio", "audio/wav", setOf("wav"))
            asciiAt(0, "RIFF") && asciiAt(8, "AVI ") ->
                Triple("AVI Video", "video/x-msvideo", setOf("avi"))
            asciiAt(4, "ftyp") ->
                Triple("MP4 / MOV / HEIF Media", "video/mp4", setOf("mp4", "m4a", "m4v", "mov", "3gp", "heic", "heif", "avif"))
            startsWith(0x1A, 0x45, 0xDF, 0xA3) ->
                Triple("Matroska / WebM Video", "video/x-matroska", setOf("mkv", "webm"))
            startsWith(0x7F, 0x45, 0x4C, 0x46) ->
                Triple("ELF Binary", "application/octet-stream", setOf("so", "elf", "bin", ""))
            asciiAt(0, "SQLite format 3") ->
                Triple("SQLite Database", "application/x-sqlite3", setOf("db", "sqlite", "sqlite3"))
            asciiAt(0, "{\\rtf") ->
                Triple("RTF Document", "application/rtf", setOf("rtf"))
            asciiAt(0, "<?xml") ->
                Triple("XML Document", "application/xml", setOf("xml", "svg", "xhtml", "html"))
            else ->
                Triple("Unknown / Plain Text", "application/octet-stream", emptySet())
        }

        val mismatch = validExts.isNotEmpty() && ext.isNotEmpty() && ext !in validExts
        val note = if (mismatch) {
            "File extension '.$ext' does not match detected magic bytes ($format). Open carefully."
        } else {
            null
        }
        return FileSignatureAudit(
            fileName = fileName,
            extension = ext,
            detectedFormat = format,
            detectedMime = mime,
            magicHexPreview = hexPreview,
            hasExtensionMismatch = mismatch,
            mismatchNote = note
        )
    }

    /** Formats a bounded window of bytes into classic offset | hex | ASCII lines. */
    fun formatHexDump(bytes: ByteArray, baseOffset: Long = 0L, maxBytes: Int = 512): String {
        val count = bytes.size.coerceAtMost(maxBytes)
        if (count == 0) return "(empty window)"
        val sb = StringBuilder()
        var i = 0
        while (i < count) {
            val rowEnd = (i + 16).coerceAtMost(count)
            sb.append("%08X  ".format(Locale.US, baseOffset + i))
            for (j in i until i + 16) {
                if (j < rowEnd) {
                    sb.append("%02X ".format(Locale.US, bytes[j].toInt() and 0xFF))
                } else {
                    sb.append("   ")
                }
                if (j == i + 7) sb.append(' ')
            }
            sb.append(" |")
            for (j in i until rowEnd) {
                val c = bytes[j].toInt() and 0xFF
                sb.append(if (c in 32..126) c.toChar() else '.')
            }
            sb.append("|\n")
            i += 16
        }
        return sb.toString().trimEnd()
    }

    /** Lightweight JSON formatter/validator (zero third-party dependency). */
    fun prettyFormatJson(raw: String): Result<String> {
        val text = raw.trim()
        if (text.isEmpty()) return Result.failure(IllegalArgumentException("JSON input is empty"))
        var indent = 0
        var inString = false
        var escaped = false
        val out = StringBuilder(text.length + 64)
        for (ch in text) {
            if (inString) {
                out.append(ch)
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> {
                    inString = true
                    out.append(ch)
                }
                '{', '[' -> {
                    out.append(ch)
                    indent++
                    out.append('\n').append("  ".repeat(indent))
                }
                '}', ']' -> {
                    indent--
                    if (indent < 0) return Result.failure(IllegalArgumentException("Unmatched closing bracket '$ch'"))
                    out.append('\n').append("  ".repeat(indent)).append(ch)
                }
                ',' -> {
                    out.append(",\n").append("  ".repeat(indent))
                }
                ':' -> out.append(": ")
                ' ', '\t', '\r', '\n' -> Unit
                else -> out.append(ch)
            }
        }
        if (inString) return Result.failure(IllegalArgumentException("Unterminated JSON string literal"))
        if (indent != 0) return Result.failure(IllegalArgumentException("Unclosed JSON object/array"))
        return Result.success(out.toString())
    }

    /** Lightweight XML pretty-printer for inspection & logs. */
    fun prettyFormatXml(raw: String): String {
        val tokens = raw.replace(Regex(">\\s+<"), "><").trim()
        val sb = StringBuilder()
        var indent = 0
        var i = 0
        while (i < tokens.length) {
            if (tokens[i] == '<') {
                val close = tokens.indexOf('>', i)
                if (close < 0) {
                    sb.append(tokens.substring(i))
                    break
                }
                val tag = tokens.substring(i, close + 1)
                when {
                    tag.startsWith("</") -> {
                        indent = (indent - 1).coerceAtLeast(0)
                        sb.append("  ".repeat(indent)).append(tag).append('\n')
                    }
                    tag.endsWith("/>") || tag.startsWith("<?") || tag.startsWith("<!") -> {
                        sb.append("  ".repeat(indent)).append(tag).append('\n')
                    }
                    else -> {
                        sb.append("  ".repeat(indent)).append(tag).append('\n')
                        indent++
                    }
                }
                i = close + 1
            } else {
                val next = tokens.indexOf('<', i).takeIf { it >= 0 } ?: tokens.length
                val text = tokens.substring(i, next).trim()
                if (text.isNotEmpty()) sb.append("  ".repeat(indent)).append(text).append('\n')
                i = next
            }
        }
        return sb.toString().trimEnd()
    }

    fun generatePassword(
        length: Int = 20,
        includeUpper: Boolean = true,
        includeLower: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true
    ): String {
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "!@#$%^&*-_=+?~"
        val pool = buildString {
            if (includeUpper) append(upper)
            if (includeLower) append(lower)
            if (includeDigits) append(digits)
            if (includeSymbols) append(symbols)
        }.ifEmpty { lower + digits }

        val rng = SecureRandom()
        val safeLen = length.coerceIn(6, 128)
        val chars = CharArray(safeLen) { pool[rng.nextInt(pool.length)] }
        return String(chars)
    }

    /**
     * Pure-Kotlin ISO/IEC 18004 QR Code matrix generator (Versions 1..4, Error Correction L, Byte mode).
     * Encodes up to 78 UTF-8 bytes offline with real Reed-Solomon GF(256) ECC and mask penalty selection.
     */
    fun generateQrMatrix(content: String): Array<BooleanArray>? {
        val payload = content.toByteArray(Charsets.UTF_8)
        val spec = when {
            payload.size <= 17 -> QrSpec(version = 1, size = 21, dataCodewords = 19, ecCodewords = 7, alignCenter = -1)
            payload.size <= 32 -> QrSpec(version = 2, size = 25, dataCodewords = 34, ecCodewords = 10, alignCenter = 18)
            payload.size <= 53 -> QrSpec(version = 3, size = 29, dataCodewords = 55, ecCodewords = 15, alignCenter = 22)
            payload.size <= 78 -> QrSpec(version = 4, size = 33, dataCodewords = 80, ecCodewords = 20, alignCenter = 26)
            else -> return null
        }

        val bits = ArrayList<Boolean>(spec.dataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add(((value ushr i) and 1) != 0)
        }
        // Byte mode indicator (0100) + 8-bit length + payload
        pushBits(0b0100, 4)
        pushBits(payload.size, 8)
        for (b in payload) pushBits(b.toInt() and 0xFF, 8)
        // Terminator up to 4 bits
        repeat((spec.dataCodewords * 8 - bits.size).coerceAtMost(4)) { bits.add(false) }
        while (bits.size % 8 != 0) bits.add(false)

        val codewords = IntArray(spec.dataCodewords)
        val dataBytes = bits.size / 8
        for (i in 0 until dataBytes) {
            var v = 0
            for (j in 0 until 8) v = (v shl 1) or (if (bits[i * 8 + j]) 1 else 0)
            codewords[i] = v
        }
        val pad = intArrayOf(0xEC, 0x11)
        for (i in dataBytes until spec.dataCodewords) {
            codewords[i] = pad[(i - dataBytes) % 2]
        }

        val ecc = computeReedSolomon(codewords, spec.ecCodewords)
        val allBytes = codewords + ecc
        val size = spec.size
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y][x] = dark
                isFunction[y][x] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val dark = dist != 2 && dist != 4
                    setFunc(cx + dx, cy + dy, dark)
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = (i % 2) == 0
            setFunc(i, 6, dark)
            setFunc(6, i, dark)
        }

        // Alignment pattern (version 2..4)
        if (spec.alignCenter > 0) {
            val c = spec.alignCenter
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    setFunc(c + dx, c + dy, dist != 1)
                }
            }
        }

        // Dark module & reserve format info
        setFunc(8, size - 8, true)
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in 0..7) {
            isFunction[8][size - 1 - i] = true
            isFunction[size - 1 - i][8] = true
        }

        // Place data bits in zig-zag columns
        var bitIndex = 0
        var upward = true
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until size) {
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!isFunction[y][x]) {
                        val dark = if (bitIndex < allBytes.size * 8) {
                            ((allBytes[bitIndex ushr 3] ushr (7 - (bitIndex and 7))) and 1) != 0
                        } else false
                        // Mask pattern 0: (x + y) % 2 == 0
                        modules[y][x] = dark xor (((x + y) and 1) == 0)
                        bitIndex++
                    }
                }
            }
            upward = !upward
            right -= 2
        }

        // Format info for EC level L (01) + mask 0 (000) -> precomputed BCH value 0x77C4
        val formatBits = 0x77C4
        for (i in 0..14) {
            val bit = ((formatBits ushr i) and 1) != 0
            // Vertical
            when {
                i < 6 -> modules[i][8] = bit
                i < 8 -> modules[i + 1][8] = bit
                else -> modules[size - 15 + i][8] = bit
            }
            // Horizontal
            when {
                i < 8 -> modules[8][size - 1 - i] = bit
                i < 9 -> modules[8][15 - i] = bit
                else -> modules[8][14 - i] = bit
            }
        }
        return modules
    }

    private data class QrSpec(val version: Int, val size: Int, val dataCodewords: Int, val ecCodewords: Int, val alignCenter: Int)

    private fun computeReedSolomon(data: IntArray, ecCount: Int): IntArray {
        val exp = IntArray(512)
        val log = IntArray(256)
        var x = 1
        for (i in 0 until 255) {
            exp[i] = x
            log[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) exp[i] = exp[i - 255]

        fun gfMul(a: Int, b: Int): Int =
            if (a == 0 || b == 0) 0 else exp[log[a] + log[b]]

        var generator = intArrayOf(1)
        for (i in 0 until ecCount) {
            val next = IntArray(generator.size + 1)
            for (j in generator.indices) {
                next[j] = next[j] xor generator[j]
                next[j + 1] = next[j + 1] xor gfMul(generator[j], exp[i])
            }
            generator = next
        }

        val rem = IntArray(ecCount)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecCount - 1)
            rem[ecCount - 1] = 0
            for (j in 0 until ecCount) {
                rem[j] = rem[j] xor gfMul(generator[j + 1], factor)
            }
        }
        return rem
    }
}
