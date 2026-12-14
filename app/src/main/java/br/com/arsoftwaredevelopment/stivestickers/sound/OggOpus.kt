package br.com.arsoftwaredevelopment.stivestickers.sound

import java.io.ByteArrayOutputStream

/**
 * Grava pacotes Opus (mono, 48 kHz) num contêiner Ogg (RFC 3533 e RFC 7845).
 *
 * Escrito à mão porque o WhatsApp recusa o pacote inteiro se um som tiver "buracos" nos
 * tempos (granule positions); aqui eles saem sempre contínuos.
 */
object OggOpus {

    const val SAMPLE_RATE = 48_000

    /** Atraso padrão do codificador Opus, usado quando o aparelho não informa o dele. */
    const val DEFAULT_PRE_SKIP = 312

    private const val FLAG_FIRST = 2
    private const val FLAG_LAST = 4
    private const val MAX_SEGMENTS = 255
    /** Cerca de 1 s por página (pacotes de 20 ms), como fazem os codificadores comuns. */
    private const val PACKETS_PER_PAGE = 50

    private val CRC = IntArray(256) { i ->
        var r = i shl 24
        repeat(8) { r = if (r < 0) (r shl 1) xor 0x04c11db7 else r shl 1 }
        r
    }

    /** [samples] = amostras de áudio úteis (48 kHz); o que passar disso é descartado pelo player. */
    fun mux(packets: List<ByteArray>, preSkip: Int, samples: Long, serial: Int): ByteArray {
        require(packets.isNotEmpty()) { "Som vazio" }
        val out = ByteArrayOutputStream()
        var sequence = 0
        fun page(content: List<ByteArray>, granule: Long, flags: Int) {
            val lacing = ByteArrayOutputStream()
            content.forEach { p ->
                repeat(p.size / 255) { lacing.write(255) }
                lacing.write(p.size % 255)
            }
            val segments = lacing.toByteArray()
            val b = ByteArray(27 + segments.size + content.sumOf { it.size })
            ascii(b, 0, "OggS")
            b[5] = flags.toByte()
            for (i in 0 until 8) b[6 + i] = (granule shr (8 * i)).toByte()
            le32(b, 14, serial)
            le32(b, 18, sequence++)
            b[26] = segments.size.toByte()
            segments.copyInto(b, 27)
            var at = 27 + segments.size
            content.forEach { it.copyInto(b, at); at += it.size }
            var crc = 0
            for (x in b) crc = (crc shl 8) xor CRC[((crc ushr 24) xor x.toInt()) and 0xFF]
            le32(b, 22, crc)
            out.write(b)
        }

        page(listOf(head(preSkip)), 0, FLAG_FIRST)
        page(listOf(tags()), 0, 0)

        val end = preSkip + samples
        var granule = 0L
        var i = 0
        while (i < packets.size) {
            val chunk = ArrayList<ByteArray>()
            var segments = 0
            while (i < packets.size && chunk.size < PACKETS_PER_PAGE) {
                val need = packets[i].size / 255 + 1
                if (chunk.isNotEmpty() && segments + need > MAX_SEGMENTS) break
                segments += need
                granule += packetSamples(packets[i])
                chunk += packets[i++]
            }
            val last = i >= packets.size
            page(chunk, if (last) minOf(granule, end) else granule, if (last) FLAG_LAST else 0)
        }
        return out.toByteArray()
    }

    /** Duração de um pacote Opus em amostras de 48 kHz, lida do primeiro byte (RFC 6716, 3.1). */
    fun packetSamples(packet: ByteArray): Int {
        if (packet.isEmpty()) return 0
        val toc = packet[0].toInt() and 0xFF
        val config = toc shr 3
        val frame = when {
            config < 12 -> intArrayOf(480, 960, 1920, 2880)[config and 3]
            config < 16 -> intArrayOf(480, 960)[config and 1]
            else -> intArrayOf(120, 240, 480, 960)[config and 3]
        }
        val count = when (toc and 3) {
            0 -> 1
            1, 2 -> 2
            else -> if (packet.size > 1) packet[1].toInt() and 0x3F else 0
        }
        return frame * count
    }

    /** Procura o "OpusHead" nos dados de configuração do codificador e lê o atraso inicial dele. */
    fun preSkipFrom(config: ByteArray): Int? {
        val magic = "OpusHead".toByteArray(Charsets.US_ASCII)
        for (i in 0..config.size - 12) {
            if (magic.indices.all { config[i + it] == magic[it] }) {
                return (config[i + 10].toInt() and 0xFF) or ((config[i + 11].toInt() and 0xFF) shl 8)
            }
        }
        return null
    }

    private fun head(preSkip: Int): ByteArray = ByteArray(19).also { b ->
        ascii(b, 0, "OpusHead")
        b[8] = 1 // versão
        b[9] = 1 // mono
        b[10] = preSkip.toByte()
        b[11] = (preSkip shr 8).toByte()
        le32(b, 12, SAMPLE_RATE)
    }

    private fun tags(): ByteArray {
        val vendor = "Stive Stickers"
        return ByteArray(8 + 4 + vendor.length + 4).also { b ->
            ascii(b, 0, "OpusTags")
            le32(b, 8, vendor.length)
            ascii(b, 12, vendor)
        }
    }

    private fun ascii(b: ByteArray, at: Int, s: String) = s.forEachIndexed { i, c -> b[at + i] = c.code.toByte() }

    private fun le32(b: ByteArray, at: Int, v: Int) { for (i in 0 until 4) b[at + i] = (v shr (8 * i)).toByte() }
}
