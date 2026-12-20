package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer

data class MediaTagSummary(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: String,
    val durationMs: Long,
    val bitrateKbps: Int,
    val mimeType: String,
    val width: Int,
    val height: Int
)

object MediaTrimBounds {
    fun validate(durationMs: Long, startMs: Long, endMs: Long): Pair<Long, Long>? {
        if (durationMs <= 0L) return null
        val s = startMs.coerceIn(0L, durationMs)
        val e = endMs.coerceIn(0L, durationMs)
        return if (e - s >= 500L) s to e else null
    }
}

class MediaToolkitEngine(private val context: Context) {

    fun inspectTags(uri: Uri): Result<MediaTagSummary> = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            MediaTagSummary(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty(),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty(),
                genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE).orEmpty(),
                year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR).orEmpty(),
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                bitrateKbps = ((retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0) / 1000),
                mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty(),
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun extractVideoFrame(uri: Uri, timeMs: Long): Result<Bitmap> = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(timeMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: error("No decodable video frame at ${timeMs}ms")
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Lossless remux trim for MP4/M4A/supported containers via Android MediaExtractor + MediaMuxer.
     * Always writes to a new file so original media stays untouched.
     */
    fun trimMediaLossless(
        sourceUri: Uri,
        outputFile: File,
        startMs: Long,
        endMs: Long,
        includeVideo: Boolean = true,
        includeAudio: Boolean = true
    ): Result<File> = runCatching {
        require(endMs - startMs >= 500L) { "Trim window must be at least 0.5 seconds." }
        val tmpFile = File(outputFile.parentFile ?: context.cacheDir, "${outputFile.name}.br_tmp")
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            muxer = MediaMuxer(tmpFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackMap = mutableMapOf<Int, Int>()
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                val keep = (includeVideo && mime.startsWith("video/")) ||
                    (includeAudio && mime.startsWith("audio/"))
                if (keep) {
                    extractor.selectTrack(i)
                    trackMap[i] = muxer.addTrack(fmt)
                }
            }
            require(trackMap.isNotEmpty()) { "No supported MP4/AAC/AVC tracks found for lossless trim." }
            muxer.start()

            val bufferSize = 512 * 1024
            val buffer = ByteBuffer.allocate(bufferSize)
            val info = MediaCodec.BufferInfo()
            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = endMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            var originUs = -1L
            while (true) {
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > endUs) break
                val outTrack = trackMap[extractor.sampleTrackIndex]
                if (outTrack != null && sampleTime >= startUs) {
                    if (originUs < 0L) originUs = sampleTime
                    info.presentationTimeUs = (sampleTime - originUs).coerceAtLeast(0L)
                    val sampleFlags = extractor.sampleFlags
                    var codecFlags = 0
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                    }
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
                        codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                    }
                    info.flags = codecFlags
                    muxer.writeSampleData(outTrack, buffer, info)
                }
                extractor.advance()
            }
            muxer.stop()
            muxer.release()
            muxer = null
            if (outputFile.exists()) outputFile.delete()
            check(tmpFile.renameTo(outputFile)) { "Failed to commit trimmed media" }
            outputFile
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        } finally {
            runCatching { extractor.release() }
            runCatching { muxer?.release() }
        }
    }
}
