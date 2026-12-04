package br.com.arsoftwaredevelopment.stivestickers.animated

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import com.bumptech.glide.gifdecoder.GifDecoder
import com.bumptech.glide.gifdecoder.StandardGifDecoder
import java.io.Closeable
import kotlin.math.max
import kotlin.math.roundToInt

/** Origem de quadros para figurinhas animadas: vídeo, GIF ou WebP animado. */
interface FrameSource : Closeable {
    val kind: Kind
    val durationMs: Long
    val hasAudio: Boolean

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
    private val retriever = MediaMetadataRetriever().apply { setDataSource(context, uri) }
    override val kind = FrameSource.Kind.VIDEO
    override val durationMs: Long =
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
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
