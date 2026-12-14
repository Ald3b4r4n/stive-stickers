package br.com.arsoftwaredevelopment.stivestickers.sound

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.random.Random

/**
 * Transforma um trecho de áudio ou vídeo no som de uma figurinha do WhatsApp: mono, volume
 * nivelado, até 10 s. Usa Opus (recomendado pelo WhatsApp) no Android 10 ou mais novo e AAC
 * nos anteriores, que não têm codificador Opus.
 */
object SoundEncoder {

    private const val TAG = "SoundEncoder"
    private const val RATE = OggOpus.SAMPLE_RATE
    private const val OPUS_FRAME = 960 // 20 ms
    private const val AAC_FRAME = 1024
    private const val OPUS_BITRATE = 48_000
    private const val AAC_BITRATE = 64_000

    suspend fun encode(context: Context, uri: Uri, startMs: Long, endMs: Long): StickerSound {
        val end = minOf(endMs, startMs + SoundRules.ENCODE_MAX_MS)
        val (raw, rate) = SoundDecoder.clip(context, uri, startMs, end)
        return withContext(Dispatchers.Default) {
            val pcm = Pcm.finish(Pcm.resample(raw, rate, RATE), RATE)
            val opus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    opus(pcm).takeIf { s ->
                        val p = SoundRules.problem(s)
                        if (p != null) Log.w(TAG, "Opus fora das regras: $p")
                        p == null
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (t: Throwable) {
                    Log.w(TAG, "Opus falhou, usando AAC", t)
                    null
                }
            } else null
            opus ?: aac(context, pcm).also { s -> SoundRules.problem(s)?.let { error("Som inválido: $it") } }
        }
    }

    private suspend fun opus(pcm: FloatArray): StickerSound {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_OPUS, RATE, 1).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, OPUS_BITRATE)
        }
        val packets = ArrayList<ByteArray>()
        var preSkip = OggOpus.DEFAULT_PRE_SKIP
        fun readConfig(b: ByteArray) { OggOpus.preSkipFrom(b)?.let { preSkip = it } }
        runCodec(
            format, pcm,
            // Silêncio extra no fim: compensa o atraso do codificador sem cortar o final do som.
            total = pcm.size + OPUS_FRAME * 2, frame = OPUS_FRAME,
            onFormat = { f -> f.getByteBuffer("csd-0")?.let { readConfig(bytes(it)) } },
            onConfig = ::readConfig,
            onPacket = { b, _ -> packets += b },
        )
        // Só os pacotes que o som ocupa: o último termina exatamente na duração certa.
        val end = preSkip + pcm.size.toLong()
        var covered = 0L
        val used = packets.takeWhile { p -> (covered < end).also { if (it) covered += OggOpus.packetSamples(p) } }
        return StickerSound(OggOpus.mux(used, preSkip, pcm.size.toLong(), Random.nextInt()), "opus")
    }

    private suspend fun aac(context: Context, pcm: FloatArray): StickerSound {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RATE, 1).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, AAC_BITRATE)
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        }
        val file = File.createTempFile("sound", ".m4a", context.cacheDir)
        try {
            val muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            try {
                var track = -1
                runCodec(
                    format, pcm, total = pcm.size, frame = AAC_FRAME,
                    onFormat = { f -> track = muxer.addTrack(f); muxer.start() },
                    onConfig = {},
                    onPacket = { b, pts ->
                        val info = MediaCodec.BufferInfo().apply { set(0, b.size, pts, MediaCodec.BUFFER_FLAG_KEY_FRAME) }
                        muxer.writeSampleData(track, ByteBuffer.wrap(b), info)
                    },
                )
                muxer.stop()
            } finally {
                muxer.release()
            }
            return StickerSound(SoundRules.disableEditLists(file.readBytes()), "m4a")
        } finally {
            file.delete()
        }
    }

    /** Passa o som pelo codificador, um quadro por vez (assim cada saída é um pacote só). */
    private suspend fun runCodec(
        format: MediaFormat, pcm: FloatArray, total: Int, frame: Int,
        onFormat: (MediaFormat) -> Unit, onConfig: (ByteArray) -> Unit, onPacket: (ByteArray, Long) -> Unit,
    ) {
        val codec = MediaCodec.createEncoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val info = MediaCodec.BufferInfo()
            val chunk = ByteArray(frame * 2)
            var at = 0
            var inputDone = false
            var idle = 0
            while (true) {
                coroutineContext.ensureActive()
                if (!inputDone) {
                    val i = codec.dequeueInputBuffer(5_000)
                    if (i >= 0) {
                        val pts = at * 1_000_000L / RATE
                        if (at >= total) {
                            codec.queueInputBuffer(i, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            Pcm.toPcm16(pcm, at, frame, chunk)
                            requireNotNull(codec.getInputBuffer(i)).apply { clear(); put(chunk) }
                            codec.queueInputBuffer(i, 0, chunk.size, pts, 0)
                            at += frame
                        }
                    }
                }
                val o = codec.dequeueOutputBuffer(info, 5_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    onFormat(codec.outputFormat)
                } else if (o >= 0) {
                    idle = 0
                    if (info.size > 0) {
                        val buf = requireNotNull(codec.getOutputBuffer(o))
                        buf.limit(info.offset + info.size)
                        buf.position(info.offset)
                        val b = ByteArray(info.size).also { buf.get(it) }
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) onConfig(b)
                        else onPacket(b, info.presentationTimeUs)
                    }
                    codec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (inputDone && ++idle > 400) {
                    error("O codificador de áudio parou de responder")
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
        }
    }

    private fun bytes(b: ByteBuffer): ByteArray =
        b.duplicate().let { d -> d.rewind(); ByteArray(d.remaining()).also { d.get(it) } }
}
