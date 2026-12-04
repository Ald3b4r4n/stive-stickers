package br.com.arsoftwaredevelopment.stivestickers.animated

import android.content.Context
import android.graphics.Bitmap
import br.com.arsoftwaredevelopment.stivestickers.data.StickerLimits
import br.com.arsoftwaredevelopment.stivestickers.image.BackgroundRemover
import br.com.arsoftwaredevelopment.stivestickers.image.ImageUtils
import br.com.arsoftwaredevelopment.stivestickers.image.StickerRenderer
import br.com.arsoftwaredevelopment.stivestickers.image.StickerSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt

data class AnimOptions(
    val startMs: Long,
    val endMs: Long,
    val fps: Int,
    val removeBackground: Boolean,
    val outline: Boolean,
    val outlineColor: Int,
    val outlineWidth: Float,
    val spec: StickerSpec,
)

/**
 * Gera figurinhas animadas para o WhatsApp a partir de vídeo/GIF/WebP:
 * 512x512, até 10 s, quadros ≥ 8 ms e arquivo ≤ 500 KB.
 */
object AnimatedStickerMaker {

    const val MAX_DURATION_MS = 10_000L
    const val MAX_FRAMES = 60
    const val MAX_BYTES = 500 * 1024

    sealed interface Progress {
        data class Frames(val done: Int, val total: Int) : Progress
        data object Compressing : Progress
    }

    class Result(val bytes: ByteArray, val firstFrame: Bitmap, val frameCount: Int, val frameDurationMs: Int)

    /** Instantes de amostragem respeitando o limite de quadros (reduz o FPS se necessário). */
    fun sampleTimes(startMs: Long, endMs: Long, fps: Int): Pair<List<Long>, Int> {
        val dur = (endMs - startMs).coerceIn(200, MAX_DURATION_MS)
        val effectiveFps = minOf(fps, (MAX_FRAMES * 1000 / dur).toInt()).coerceAtLeast(2)
        val step = (1000f / effectiveFps).roundToInt()
        val times = generateSequence(startMs) { it + step }.takeWhile { it < startMs + dur }.toList()
        return times to step
    }

    /** Processa um quadro: recorte por IA (opcional) e borda. Usado na prévia e na geração. */
    suspend fun processFrame(context: Context, frame: Bitmap, opts: AnimOptions): Bitmap {
        var layer = frame
        if (opts.removeBackground) {
            when (val r = BackgroundRemover.removeBackground(context, frame)) {
                is BackgroundRemover.Result.Success -> layer = r.bitmap
                BackgroundRemover.Result.NothingFound -> layer = Bitmap.createBitmap(frame.width, frame.height, Bitmap.Config.ARGB_8888)
                is BackgroundRemover.Result.Failure -> throw r.error
            }
            if (opts.outline) {
                layer = ImageUtils.addOutline(layer, (max(layer.width, layer.height) * opts.outlineWidth).toInt(), opts.outlineColor)
            }
        }
        return layer
    }

    suspend fun make(
        context: Context,
        source: FrameSource,
        opts: AnimOptions,
        onProgress: (Progress) -> Unit,
    ): Result = withContext(Dispatchers.Default) {
        val (times, step) = sampleTimes(opts.startMs, opts.endMs, opts.fps)
        val raw = withContext(Dispatchers.IO) { source.framesAt(times) }
        require(raw.size >= 2) { "Trecho curto demais" }

        val rendered = ArrayList<Bitmap>(raw.size)
        raw.forEachIndexed { i, f ->
            coroutineContext.ensureActive()
            val layer = processFrame(context, f, opts)
            rendered += StickerRenderer.renderFinal(layer, opts.spec)
            onProgress(Progress.Frames(i + 1, raw.size))
        }

        onProgress(Progress.Compressing)
        var frames: List<Bitmap> = rendered
        var duration = step
        while (true) {
            for (q in intArrayOf(80, 65, 52, 40, 30, 22)) {
                coroutineContext.ensureActive()
                val encoded = frames.map { WebpAnimEncoder.encodeFrame(it, q) }
                val estimated = encoded.sumOf { it.size } + 64 + encoded.size * 24
                if (estimated > MAX_BYTES * 1.15 && q > 22) continue
                val bytes = WebpAnimEncoder.mux(encoded, StickerLimits.STICKER_SIZE_PX, StickerLimits.STICKER_SIZE_PX, duration)
                if (bytes.size <= MAX_BYTES) return@withContext Result(bytes, rendered.first(), frames.size, duration)
            }
            // Ainda grande: descarta quadros alternados (mantém a duração total).
            if (frames.size <= 4) error("A animação não coube em 500 KB. Encurte o trecho ou reduza os quadros por segundo.")
            frames = frames.filterIndexed { i, _ -> i % 2 == 0 }
            duration *= 2
        }
        @Suppress("UNREACHABLE_CODE")
        error("unreachable")
    }
}
