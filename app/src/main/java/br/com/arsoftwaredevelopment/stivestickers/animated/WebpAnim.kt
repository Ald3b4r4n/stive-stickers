package br.com.arsoftwaredevelopment.stivestickers.animated

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Build
import java.io.ByteArrayOutputStream

/**
 * Leitura e escrita de WebP animado em Kotlin puro (sem NDK).
 *
 * Cada quadro é comprimido pelo codificador WebP do próprio Android
 * (Bitmap.compress) e os blocos VP8/VP8L/ALPH resultantes são reempacotados
 * em quadros ANMF dentro de um contêiner RIFF estendido (VP8X + ANIM),
 * conforme a especificação "WebP Container Specification" do Google.
 */
internal class RiffChunk(val fourCC: String, val payload: ByteArray)

internal object Riff {
    fun parse(bytes: ByteArray): List<RiffChunk>? {
        if (bytes.size < 12) return null
        if (String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF" || String(bytes, 8, 4, Charsets.US_ASCII) != "WEBP") return null
        return parseChunks(bytes, 12, bytes.size)
    }

    fun parseChunks(bytes: ByteArray, from: Int, to: Int): List<RiffChunk> {
        val out = ArrayList<RiffChunk>()
        var p = from
        while (p + 8 <= to) {
            val cc = String(bytes, p, 4, Charsets.US_ASCII)
            val size = le32(bytes, p + 4)
            val start = p + 8
            val end = (start + size).coerceAtMost(to)
            if (size < 0 || start > to) break
            out += RiffChunk(cc, bytes.copyOfRange(start, end))
            p = start + size + (size and 1)
        }
        return out
    }

    fun le32(b: ByteArray, o: Int) =
        (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8) or
            ((b[o + 2].toInt() and 0xFF) shl 16) or ((b[o + 3].toInt() and 0xFF) shl 24)

    fun le24(b: ByteArray, o: Int) =
        (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8) or ((b[o + 2].toInt() and 0xFF) shl 16)

    fun ByteArrayOutputStream.put24(v: Int) { write(v and 0xFF); write((v shr 8) and 0xFF); write((v shr 16) and 0xFF) }
    fun ByteArrayOutputStream.put32(v: Int) { put24(v); write((v shr 24) and 0xFF) }
    fun ByteArrayOutputStream.putChunk(cc: String, payload: ByteArray) {
        write(cc.toByteArray(Charsets.US_ASCII)); put32(payload.size); write(payload)
        if (payload.size and 1 == 1) write(0)
    }

    fun wrap(body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(body.size + 12)
        out.write("RIFF".toByteArray(Charsets.US_ASCII)); out.put32(body.size + 4)
        out.write("WEBP".toByteArray(Charsets.US_ASCII)); out.write(body)
        return out.toByteArray()
    }
}

object WebpAnimEncoder {

    /** Blocos de imagem (ALPH + VP8, ou VP8L) de um quadro já comprimido. */
    class EncodedFrame internal constructor(internal val chunks: List<RiffChunk>) {
        val size: Int get() = chunks.sumOf { 8 + it.payload.size + (it.payload.size and 1) }
    }

    fun encodeFrame(bitmap: Bitmap, quality: Int): EncodedFrame {
        @Suppress("DEPRECATION")
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
        else Bitmap.CompressFormat.WEBP
        val bos = ByteArrayOutputStream()
        bitmap.compress(format, quality.coerceIn(1, 99), bos)
        val chunks = Riff.parse(bos.toByteArray()) ?: error("WebP inválido gerado pelo sistema")
        val image = chunks.filter { it.fourCC == "ALPH" || it.fourCC == "VP8 " || it.fourCC == "VP8L" }
        require(image.isNotEmpty()) { "Quadro WebP sem dados de imagem" }
        return EncodedFrame(image)
    }

    /** Monta o WebP animado (loop infinito, quadros de tela cheia sem mesclagem). */
    fun mux(frames: List<EncodedFrame>, width: Int, height: Int, frameDurationMs: Int): ByteArray {
        require(frames.size >= 2) { "Uma animação precisa de pelo menos 2 quadros" }
        val duration = frameDurationMs.coerceIn(8, 0xFFFFFF)
        val body = ByteArrayOutputStream()
        with(Riff) {
            val vp8x = ByteArrayOutputStream().apply {
                write(0x10 or 0x02) // alpha + animação
                write(0); write(0); write(0)
                put24(width - 1); put24(height - 1)
            }.toByteArray()
            body.putChunk("VP8X", vp8x)
            val anim = ByteArrayOutputStream().apply {
                put32(0x00000000) // cor de fundo (BGRA) transparente
                write(0); write(0) // loop infinito
            }.toByteArray()
            body.putChunk("ANIM", anim)
            for (f in frames) {
                val anmf = ByteArrayOutputStream().apply {
                    put24(0); put24(0)
                    put24(width - 1); put24(height - 1)
                    put24(duration)
                    write(0x02) // não mesclar com o quadro anterior; sem descarte
                    f.chunks.forEach { putChunk(it.fourCC, it.payload) }
                }.toByteArray()
                body.putChunk("ANMF", anmf)
            }
        }
        return Riff.wrap(body.toByteArray())
    }
}

/** Decodifica WebP (estático ou animado) em quadros compostos de tela cheia. */
class WebpAnimDecoder private constructor(
    val width: Int,
    val height: Int,
    private val frames: List<FrameInfo>,
) {
    private class FrameInfo(
        val x: Int, val y: Int, val w: Int, val h: Int,
        val durationMs: Int, val blend: Boolean, val dispose: Boolean,
        val data: ByteArray,
    )

    val frameCount: Int get() = frames.size
    val isAnimated: Boolean get() = frames.size > 1
    fun durationOf(i: Int): Int = frames[i].durationMs.let { if (it <= 10) 100 else it }

    /** Percorre os quadros em ordem, entregando a tela composta (reutilizada; copie se precisar guardar). */
    fun forEachFrame(block: (index: Int, canvasBitmap: Bitmap) -> Boolean) {
        val canvasBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBmp)
        val clear = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        val src = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) }
        val over = Paint(Paint.FILTER_BITMAP_FLAG)
        var prev: FrameInfo? = null
        for ((i, f) in frames.withIndex()) {
            prev?.let { if (it.dispose) canvas.drawRect(it.x.toFloat(), it.y.toFloat(), (it.x + it.w).toFloat(), (it.y + it.h).toFloat(), clear) }
            val bmp = BitmapFactory.decodeByteArray(f.data, 0, f.data.size)
            if (bmp != null) canvas.drawBitmap(bmp, f.x.toFloat(), f.y.toFloat(), if (f.blend) over else src)
            prev = f
            if (!block(i, canvasBmp)) return
        }
    }

    fun firstFrame(): Bitmap? {
        var out: Bitmap? = null
        forEachFrame { _, b -> out = b.copy(Bitmap.Config.ARGB_8888, true); false }
        return out
    }

    companion object {
        fun parse(bytes: ByteArray): WebpAnimDecoder? {
            val chunks = Riff.parse(bytes) ?: return null
            val vp8x = chunks.firstOrNull { it.fourCC == "VP8X" }
            val animated = vp8x != null && (vp8x.payload[0].toInt() and 0x02) != 0
            if (!animated) {
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
                return WebpAnimDecoder(bmp.width, bmp.height, listOf(FrameInfo(0, 0, bmp.width, bmp.height, 100, false, false, bytes)))
            }
            val w = Riff.le24(vp8x.payload, 4) + 1
            val h = Riff.le24(vp8x.payload, 7) + 1
            val list = chunks.filter { it.fourCC == "ANMF" }.mapNotNull { a ->
                val p = a.payload
                if (p.size < 16) return@mapNotNull null
                val fx = Riff.le24(p, 0) * 2
                val fy = Riff.le24(p, 3) * 2
                val fw = Riff.le24(p, 6) + 1
                val fh = Riff.le24(p, 9) + 1
                val dur = Riff.le24(p, 12)
                val flags = p[15].toInt()
                val sub = Riff.parseChunks(p, 16, p.size)
                FrameInfo(fx, fy, fw, fh, dur, blend = flags and 0x02 == 0, dispose = flags and 0x01 != 0, data = standalone(sub, fw, fh))
            }
            if (list.isEmpty()) return null
            return WebpAnimDecoder(w, h, list)
        }

        /** Transforma os blocos de um quadro ANMF em um arquivo WebP independente. */
        private fun standalone(chunks: List<RiffChunk>, w: Int, h: Int): ByteArray = with(Riff) {
            val body = ByteArrayOutputStream()
            val hasAlph = chunks.any { it.fourCC == "ALPH" }
            if (hasAlph) {
                val vp8x = ByteArrayOutputStream().apply {
                    write(0x10); write(0); write(0); write(0); put24(w - 1); put24(h - 1)
                }.toByteArray()
                body.putChunk("VP8X", vp8x)
            }
            chunks.filter { it.fourCC == "ALPH" || it.fourCC == "VP8 " || it.fourCC == "VP8L" }
                .forEach { body.putChunk(it.fourCC, it.payload) }
            wrap(body.toByteArray())
        }
    }
}
