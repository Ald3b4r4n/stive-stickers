package br.com.arsoftwaredevelopment.stivestickers.sound

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

/** Lê o som de um áudio ou vídeo do celular, misturado em mono. */
object SoundDecoder {

    private const val PCM_24BIT = 21
    private const val PCM_32BIT = 22

    class NoAudioException : Exception("O arquivo não tem áudio")

    /** Duração da faixa de áudio em ms (0 se o arquivo não informar). */
    suspend fun durationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        withTrack(context, uri) { _, f ->
            if (f.containsKey(MediaFormat.KEY_DURATION)) f.getLong(MediaFormat.KEY_DURATION) / 1000 else 0L
        }
    }

    /** Trecho [startMs]..[endMs] em mono, na taxa original. Devolve (amostras, taxa). */
    suspend fun clip(context: Context, uri: Uri, startMs: Long, endMs: Long): Pair<FloatArray, Int> {
        val parts = ArrayList<FloatArray>()
        var rate = 0
        var total = 0
        val startUs = startMs * 1000
        decode(context, uri, startUs, endMs * 1000) { samples, r, ptsUs ->
            val wanted = ((endMs - startMs) * r / 1000).toInt()
            var skip = 0
            if (rate == 0) {
                rate = r
                // Faixa de som que começa depois do início do trecho: silêncio até lá.
                val gap = ((ptsUs - startUs).coerceAtLeast(0) * r / 1_000_000).toInt()
                if (gap > 0) { parts += FloatArray(gap); total += gap }
                skip = ((startUs - ptsUs).coerceAtLeast(0) * r / 1_000_000).toInt().coerceAtMost(samples.size)
            }
            val part = samples.copyOfRange(skip, skip + minOf(samples.size - skip, (wanted - total).coerceAtLeast(0)))
            parts += part
            total += part.size
            total < wanted
        }
        if (total == 0) throw NoAudioException()
        val out = FloatArray(total)
        var at = 0
        parts.forEach { it.copyInto(out, at); at += it.size }
        return out to rate
    }

    /** Altura (0 a 1) de cada uma das [buckets] barras do desenho do som, entregue aos poucos. */
    suspend fun waveform(context: Context, uri: Uri, durationMs: Long, buckets: Int, onUpdate: (FloatArray) -> Unit) {
        val peaks = FloatArray(buckets)
        var lastSent = 0L
        decode(context, uri, 0, Long.MAX_VALUE) { samples, r, ptsUs ->
            samples.forEachIndexed { i, v ->
                val ms = ptsUs / 1000 + i * 1000L / r
                val b = (ms * buckets / durationMs.coerceAtLeast(1)).toInt()
                if (b in 0 until buckets) peaks[b] = max(peaks[b], abs(v))
            }
            val now = System.currentTimeMillis()
            if (now - lastSent > 150) { lastSent = now; onUpdate(peaks.copyOf()) }
            true
        }
        onUpdate(peaks)
    }

    private inline fun <T> withTrack(context: Context, uri: Uri, block: (MediaExtractor, MediaFormat) -> T): T {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(context, uri, null)
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                    ex.selectTrack(i)
                    return block(ex, f)
                }
            }
            throw NoAudioException()
        } finally {
            ex.release()
        }
    }

    /** Decodifica em blocos mono até [onChunk] devolver false ou passar de [endUs]. */
    private suspend fun decode(
        context: Context, uri: Uri, startUs: Long, endUs: Long,
        onChunk: (samples: FloatArray, rate: Int, ptsUs: Long) -> Boolean,
    ) = withContext(Dispatchers.IO) {
        withTrack(context, uri) { ex, format ->
            val codec = MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                // Um pouco antes do início: alguns decodificadores precisam "aquecer".
                if (startUs > 0) ex.seekTo((startUs - 100_000).coerceAtLeast(0), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val info = MediaCodec.BufferInfo()
                var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                var encoding = AudioFormat.ENCODING_PCM_16BIT
                var inputDone = false
                var idle = 0
                while (true) {
                    ensureActive()
                    if (!inputDone) {
                        val i = codec.dequeueInputBuffer(5_000)
                        if (i >= 0) {
                            val n = ex.readSampleData(requireNotNull(codec.getInputBuffer(i)), 0)
                            if (n < 0) {
                                codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(i, 0, n, ex.sampleTime.coerceAtLeast(0), 0)
                                ex.advance()
                            }
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, 5_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val f = codec.outputFormat
                        rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) encoding = f.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    } else if (o >= 0) {
                        idle = 0
                        val eos = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        val mono = if (info.size > 0) toMono(requireNotNull(codec.getOutputBuffer(o)), info, channels, encoding) else null
                        codec.releaseOutputBuffer(o, false)
                        if (mono != null && mono.isNotEmpty()) {
                            val pts = info.presentationTimeUs
                            if (pts >= endUs) break
                            if (pts + mono.size * 1_000_000L / rate > startUs && !onChunk(mono, rate, pts)) break
                        }
                        if (eos) break
                    } else if (inputDone && ++idle > 400) {
                        error("O decodificador de áudio parou de responder")
                    }
                }
            } finally {
                runCatching { codec.stop() }
                codec.release()
            }
        }
    }

    private fun toMono(buffer: ByteBuffer, info: MediaCodec.BufferInfo, channels: Int, encoding: Int): FloatArray {
        buffer.limit(info.offset + info.size)
        buffer.position(info.offset)
        val b = buffer.slice().order(ByteOrder.nativeOrder())
        val ch = channels.coerceAtLeast(1)
        val bytes: Int
        val next: () -> Float
        when (encoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> { bytes = 4; next = { b.getFloat() } }
            AudioFormat.ENCODING_PCM_8BIT -> { bytes = 1; next = { ((b.get().toInt() and 0xFF) - 128) / 128f } }
            // Constantes do Android 12, lidas pelo valor para funcionar nos anteriores (WAV de alta resolução).
            PCM_24BIT -> {
                bytes = 3
                next = { ((b.get().toInt() and 0xFF) or ((b.get().toInt() and 0xFF) shl 8) or (b.get().toInt() shl 16)) / 8_388_608f }
            }
            PCM_32BIT -> { bytes = 4; next = { b.getInt() / 2_147_483_648f } }
            else -> { bytes = 2; next = { b.getShort() / 32768f } }
        }
        return FloatArray(b.remaining() / (bytes * ch)) { var s = 0f; repeat(ch) { s += next() }; s / ch }
    }
}
