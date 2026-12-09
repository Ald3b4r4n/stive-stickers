package br.com.arsoftwaredevelopment.stivestickers.animated

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import com.bumptech.glide.gifdecoder.GifDecoder
import com.bumptech.glide.gifdecoder.StandardGifDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable
import kotlin.math.max
import kotlin.math.roundToInt

/** Origem de quadros para figurinhas animadas: vídeo, GIF ou WebP animado. */
interface FrameSource : Closeable {
    val kind: Kind
    val durationMs: Long
    val hasAudio: Boolean

    /** Arquivo de vídeo que um player consegue tocar (null para GIF/WebP). */
    val playableUri: Uri? get() = null

    /** Um quadro para pré-visualização (ARGB_8888, lado maior ≤ [MAX_PX]). */
    fun frameAt(ms: Long): Bitmap?

    /** Quadros nos instantes pedidos (ordenados), na mesma escala de [frameAt]. */
    fun framesAt(times: List<Long>, onProgress: (Int) -> Unit = {}): List<Bitmap>

    enum class Kind { VIDEO, GIF, WEBP }

    companion object {
        const val MAX_PX = 640
        private const val MAX_BYTES = 40 * 1024 * 1024

        /** Detecta o formato pelos primeiros bytes e abre a origem adequada. */
        fun open(context: Context, uri: Uri): FrameSource {
            val head = ByteArray(12)
            val read = context.contentResolver.openInputStream(uri)?.use { it.read(head) } ?: -1
            val isGif = read >= 4 && String(head, 0, 4, Charsets.US_ASCII).startsWith("GIF8")
            val isWebp = read >= 12 && String(head, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(head, 8, 4, Charsets.US_ASCII) == "WEBP"
            if (isGif || isWebp) {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val b = input.readBytes()
                    require(b.size <= MAX_BYTES) { "Arquivo muito grande" }
                    b
                } ?: error("Não foi possível ler o arquivo")
                return if (isGif) GifFrameSource(bytes) else WebpFrameSource(bytes)
            }
            return VideoFrameSource(context, uri)
        }

        /**
         * Como [open], mas se um vídeo não puder ser lido pelo Android (sem duração ou sem
         * quadros, como os MP4 fragmentados do X/Twitter), regrava como MP4 comum e tenta de novo.
         */
        suspend fun openRobust(context: Context, uri: Uri): FrameSource {
            val first = withContext(Dispatchers.IO) {
                try {
                    open(context, uri).also { src ->
                        if (src.kind == Kind.VIDEO && (src.durationMs < 150 || src.frameAt(0) == null)) {
                            src.close(); error("Vídeo sem quadros legíveis")
                        }
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (t: Throwable) {
                    Log.w("FrameSource", "Leitura direta falhou: ${t.message}")
                    if (isAnimatedImage(context, uri)) throw t // GIF/WebP inválido: regravar não ajuda
                    null
                }
            }
            if (first != null) return first
            val file = VideoNormalizer.normalize(context, uri)
            return withContext(Dispatchers.IO) { VideoFrameSource(context, Uri.fromFile(file)) }
        }

        private fun isAnimatedImage(context: Context, uri: Uri): Boolean {
            val head = ByteArray(12)
            val read = runCatching { context.contentResolver.openInputStream(uri)?.use { it.read(head) } }.getOrNull() ?: -1
            return read >= 4 && (String(head, 0, 4, Charsets.US_ASCII).startsWith("GIF8") ||
                (read >= 12 && String(head, 0, 4, Charsets.US_ASCII) == "RIFF" && String(head, 8, 4, Charsets.US_ASCII) == "WEBP"))
        }

        internal fun scaleDown(src: Bitmap): Bitmap {
            val m = max(src.width, src.height)
            val out = if (m <= MAX_PX) src else Bitmap.createScaledBitmap(
                src, (src.width * MAX_PX / m.toFloat()).roundToInt().coerceAtLeast(1),
                (src.height * MAX_PX / m.toFloat()).roundToInt().coerceAtLeast(1), true,
            )
            return if (out.config == Bitmap.Config.ARGB_8888 && out.isMutable && out !== src) out
            else out.copy(Bitmap.Config.ARGB_8888, true)
        }
    }
}

private class VideoFrameSource(context: Context, uri: Uri) : FrameSource {
    override val playableUri: Uri = uri
    private val retriever = MediaMetadataRetriever().apply { setDataSource(context, uri) }
    override val kind = FrameSource.Kind.VIDEO
    override val durationMs: Long =
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0 }
            ?: trackDurationMs(context, uri)
    override val hasAudio: Boolean =
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"

    init {
        require(durationMs > 0) { "Vídeo inválido" }
    }

    override fun frameAt(ms: Long): Bitmap? {
        val us = ms.coerceIn(0, durationMs) * 1000
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            retriever.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, FrameSource.MAX_PX, FrameSource.MAX_PX)
        } else {
            retriever.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
        } ?: retriever.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        return raw?.let { FrameSource.scaleDown(it) }
    }

    override fun framesAt(times: List<Long>, onProgress: (Int) -> Unit): List<Bitmap> {
        val out = ArrayList<Bitmap>(times.size)
        var last: Bitmap? = null
        times.forEachIndexed { i, t ->
            val f = frameAt(t) ?: last ?: return@forEachIndexed
            out += f
            last = f
            onProgress(i + 1)
        }
        return out
    }

    override fun close() = runCatching { retriever.release() }.let { }
}

/**
 * Duração pelas faixas do arquivo, quando o cabeçalho não a informa (comum em MP4 fragmentado):
 * usa a duração da faixa ou, sem ela, o instante da última amostra de vídeo.
 */
private fun trackDurationMs(context: Context, uri: Uri): Long = runCatching {
    val ex = MediaExtractor()
    try {
        ex.setDataSource(context, uri, null)
        var best = 0L
        var video = -1
        for (i in 0 until ex.trackCount) {
            val f = ex.getTrackFormat(i)
            if (f.containsKey(MediaFormat.KEY_DURATION)) best = max(best, f.getLong(MediaFormat.KEY_DURATION) / 1000)
            if (video < 0 && f.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) video = i
        }
        if (best <= 0 && video >= 0) {
            ex.selectTrack(video)
            var last = 0L
            while (ex.sampleTime >= 0) { last = max(last, ex.sampleTime); if (!ex.advance()) break }
            best = last / 1000
        }
        best
    } finally {
        ex.release()
    }
}.getOrDefault(0L)

/** Base para formatos decodificados sequencialmente (GIF e WebP animado). */
private abstract class SequentialFrameSource : FrameSource {
    override val hasAudio = false

    /** Percorre (índice, duração do quadro, bitmap reutilizável) até o callback retornar false. */
    protected abstract fun iterate(block: (durationMs: Int, frame: Bitmap) -> Boolean)

    override fun frameAt(ms: Long): Bitmap? = framesAt(listOf(ms)).firstOrNull()

    override fun framesAt(times: List<Long>, onProgress: (Int) -> Unit): List<Bitmap> {
        if (times.isEmpty()) return emptyList()
        val out = ArrayList<Bitmap>(times.size)
        var frameStart = 0L
        var idx = 0
        iterate { dur, frame ->
            val frameEnd = frameStart + dur
            while (idx < times.size && times[idx] < frameEnd) {
                out += FrameSource.scaleDown(frame.copy(Bitmap.Config.ARGB_8888, true))
                idx++
                onProgress(idx)
            }
            frameStart = frameEnd
            idx < times.size
        }
        // Instantes além do fim: repete o último quadro.
        while (idx < times.size && out.isNotEmpty()) { out += out.last(); idx++ }
        return out
    }
}

private class GifFrameSource(private val bytes: ByteArray) : SequentialFrameSource() {
    override val kind = FrameSource.Kind.GIF

    private fun newDecoder(): StandardGifDecoder = StandardGifDecoder(SimpleBitmapProvider).apply {
        read(bytes)
        require(frameCount > 0) { "GIF inválido" }
    }

    override val durationMs: Long = newDecoder().let { d ->
        var total = 0L
        for (i in 0 until d.frameCount) total += normalize(d.getDelay(i))
        total
    }

    private fun normalize(delay: Int) = if (delay <= 10) 100 else delay

    override fun iterate(block: (Int, Bitmap) -> Boolean) {
        val d = newDecoder()
        for (i in 0 until d.frameCount) {
            d.advance()
            val frame = d.nextFrame ?: continue
            if (!block(normalize(d.getDelay(d.currentFrameIndex)), frame)) return
        }
    }

    override fun close() {}
}

private class WebpFrameSource(bytes: ByteArray) : SequentialFrameSource() {
    private val decoder = WebpAnimDecoder.parse(bytes) ?: error("WebP inválido")
    override val kind = FrameSource.Kind.WEBP
    override val durationMs: Long = (0 until decoder.frameCount).sumOf { decoder.durationOf(it).toLong() }

    override fun iterate(block: (Int, Bitmap) -> Boolean) {
        decoder.forEachFrame { i, b -> block(decoder.durationOf(i), b) }
    }

    override fun close() {}
}

private object SimpleBitmapProvider : GifDecoder.BitmapProvider {
    override fun obtain(width: Int, height: Int, config: Bitmap.Config): Bitmap = Bitmap.createBitmap(width, height, config)
    override fun release(bitmap: Bitmap) {}
    override fun obtainByteArray(size: Int): ByteArray = ByteArray(size)
    override fun release(bytes: ByteArray) {}
    override fun obtainIntArray(size: Int): IntArray = IntArray(size)
    override fun release(array: IntArray) {}
}
