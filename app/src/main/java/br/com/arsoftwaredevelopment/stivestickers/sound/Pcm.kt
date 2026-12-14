package br.com.arsoftwaredevelopment.stivestickers.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Contas com áudio mono em ponto flutuante (-1 a 1), sem depender do Android. */
object Pcm {

    private const val ZEROS = 16
    private const val STEPS = 256

    /** Seno cardinal com janela de Hann, de 0 a [ZEROS] cruzamentos. */
    private val KERNEL = FloatArray(ZEROS * STEPS + 2) { i ->
        val x = i.toDouble() / STEPS
        if (x >= ZEROS) 0f
        else ((if (x == 0.0) 1.0 else sin(PI * x) / (PI * x)) * (0.5 + 0.5 * cos(PI * x / ZEROS))).toFloat()
    }

    /** Muda a taxa de amostragem (ex.: 44,1 → 48 kHz) com filtro, para não gerar chiado. */
    fun resample(src: FloatArray, from: Int, to: Int): FloatArray {
        if (from == to || src.isEmpty()) return src
        val cutoff = min(1.0, to.toDouble() / from)
        val half = ZEROS / cutoff
        return FloatArray((src.size.toLong() * to / from).toInt()) { i ->
            val center = i.toDouble() * from / to
            var acc = 0.0
            for (k in max(0, ceil(center - half).toInt())..min(src.size - 1, floor(center + half).toInt())) {
                val p = abs(center - k) * cutoff * STEPS
                val j = p.toInt()
                acc += src[k] * (KERNEL[j] + (KERNEL[j + 1] - KERNEL[j]) * (p - j))
            }
            (acc * cutoff).toFloat()
        }
    }

    /**
     * Deixa o volume parecido entre figurinhas (o WhatsApp recomenda), sem estourar, e suaviza
     * 8 ms no começo e no fim para o corte não estalar.
     */
    fun finish(src: FloatArray, rate: Int): FloatArray {
        val peak = src.maxOfOrNull { abs(it) } ?: 0f
        val gain = if (peak < 0.003f) 1f else {
            // Volume médio só das partes com som, para pausas não fazerem o resto subir demais.
            val quiet = peak * 0.05f
            var sum = 0.0
            var n = 0
            for (v in src) if (abs(v) > quiet) { sum += v.toDouble() * v; n++ }
            val rms = sqrt(sum / max(1, n)).toFloat()
            min(min(0.16f / rms, 0.95f / peak), 6f)
        }
        val fade = min(rate * 8 / 1000, src.size / 2).coerceAtLeast(1)
        return FloatArray(src.size) { i ->
            src[i] * gain * min(1f, min(i + 1, src.size - i) / fade.toFloat())
        }
    }

    /** Copia [count] amostras a partir de [from] em PCM de 16 bits; depois do fim vai silêncio. */
    fun toPcm16(src: FloatArray, from: Int, count: Int, out: ByteArray) {
        for (i in 0 until count) {
            val v = if (from + i < src.size) (src[from + i] * 32767f).roundToInt().coerceIn(-32768, 32767) else 0
            out[2 * i] = v.toByte()
            out[2 * i + 1] = (v shr 8).toByte()
        }
    }
}
