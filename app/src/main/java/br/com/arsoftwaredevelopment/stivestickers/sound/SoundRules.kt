package br.com.arsoftwaredevelopment.stivestickers.sound

/** Som pronto para ir numa figurinha: [extension] é "opus" ou "m4a", conforme o conteúdo. */
class StickerSound(val bytes: ByteArray, val extension: String)

/**
 * Regras do WhatsApp para sons de figurinhas (README oficial de WhatsApp/stickers, dez/2026).
 * Um som fora das regras faz o WhatsApp recusar o pacote inteiro, por isso tudo é conferido
 * antes de salvar.
 */
object SoundRules {
    const val MAX_BYTES = 1_000_000
    const val MAX_DURATION_MS = 10_000L

    /** Folga sob os 10 s: o AAC acrescenta alguns milissegundos no começo e no fim. */
    const val ENCODE_MAX_MS = 9_900L

    /** Devolve o problema encontrado ou null se o som pode ir para o WhatsApp. */
    fun problem(sound: StickerSound): String? {
        val b = sound.bytes
        if (b.isEmpty()) return "vazio"
        if (b.size > MAX_BYTES) return "maior que 1 MB"
        return when (sound.extension) {
            "opus" -> {
                val ms = oggOpusDurationMs(b)
                when {
                    ms == null -> "não é Ogg Opus"
                    ms <= 0 -> "sem duração"
                    ms > MAX_DURATION_MS -> "mais de 10 s"
                    else -> null
                }
            }
            "m4a" -> when {
                b.size < 12 || !ascii(b, 4, "ftyp") -> "não é MP4"
                editLists(b).isNotEmpty() -> "tem edit list"
                else -> null
            }
            else -> "formato não aceito"
        }
    }

    /** Posição final da última página Ogg menos o atraso inicial, em ms; null se não for Ogg Opus. */
    fun oggOpusDurationMs(b: ByteArray): Long? {
        if (b.size < 47 || !ascii(b, 0, "OggS") || !ascii(b, 28, "OpusHead")) return null
        val preSkip = (b[38].toInt() and 0xFF) or ((b[39].toInt() and 0xFF) shl 8)
        for (i in b.size - 27 downTo 0) {
            if (!ascii(b, i, "OggS")) continue
            var g = 0L
            for (k in 7 downTo 0) g = (g shl 8) or (b[i + 6 + k].toLong() and 0xFF)
            return (g - preSkip) * 1000 / OggOpus.SAMPLE_RATE
        }
        return null
    }

    /**
     * O WhatsApp para Android não aceita M4A com "edit list" e o MediaMuxer de alguns aparelhos
     * grava uma. Trocar o nome da caixa para "free" (espaço livre) a desativa sem mover nada.
     */
    fun disableEditLists(mp4: ByteArray): ByteArray {
        val out = mp4.copyOf()
        editLists(out).forEach { at -> "free".forEachIndexed { i, c -> out[at + 4 + i] = c.code.toByte() } }
        return out
    }

    /** Posições das caixas moov/trak/edts. */
    private fun editLists(b: ByteArray): List<Int> = boxes(b, 0, b.size, "moov").flatMap { moov ->
        boxes(b, moov.first + 8, moov.last + 1, "trak").flatMap { trak ->
            boxes(b, trak.first + 8, trak.last + 1, "edts").map { it.first }
        }
    }

    private fun boxes(b: ByteArray, start: Int, end: Int, type: String): List<IntRange> {
        val found = ArrayList<IntRange>()
        var at = start
        while (at + 8 <= end) {
            var size = be32(b, at)
            if (size == 1L) size = if (at + 16 <= end) (be32(b, at + 8) shl 32) or be32(b, at + 12) else return found
            if (size == 0L) size = (end - at).toLong()
            if (size < 8 || at + size > end) return found
            if (ascii(b, at + 4, type)) found += at until (at + size).toInt()
            at += size.toInt()
        }
        return found
    }

    private fun be32(b: ByteArray, at: Int): Long =
        (0 until 4).fold(0L) { acc, i -> (acc shl 8) or (b[at + i].toLong() and 0xFF) }

    private fun ascii(b: ByteArray, at: Int, s: String) =
        at >= 0 && at + s.length <= b.size && s.indices.all { b[at + it] == s[it].code.toByte() }
}
