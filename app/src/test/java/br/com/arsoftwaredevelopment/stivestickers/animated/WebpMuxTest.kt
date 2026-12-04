package br.com.arsoftwaredevelopment.stivestickers.animated

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WebpMuxTest {

    private fun frame(vararg payloads: Pair<String, ByteArray>) =
        WebpAnimEncoder.EncodedFrame(payloads.map { RiffChunk(it.first, it.second) })

    @Test
    fun muxProducesValidAnimatedContainer() {
        val f1 = frame("ALPH" to byteArrayOf(1, 2, 3), "VP8 " to ByteArray(10) { it.toByte() })
        val f2 = frame("VP8L" to ByteArray(7) { 9 })
        val bytes = WebpAnimEncoder.mux(listOf(f1, f2), 512, 512, 100)

        // Cabeçalho RIFF: tamanho declarado = arquivo - 8
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WEBP", String(bytes, 8, 4, Charsets.US_ASCII))
        assertEquals(bytes.size - 8, Riff.le32(bytes, 4))

        val chunks = Riff.parse(bytes)
        assertNotNull(chunks)
        assertEquals(listOf("VP8X", "ANIM", "ANMF", "ANMF"), chunks!!.map { it.fourCC })

        val vp8x = chunks[0].payload
        assertEquals(0x12, vp8x[0].toInt() and 0xFF) // alpha + animação
        assertEquals(511, Riff.le24(vp8x, 4))
        assertEquals(511, Riff.le24(vp8x, 7))

        val anmf = chunks[2].payload
        assertEquals(0, Riff.le24(anmf, 0))
        assertEquals(511, Riff.le24(anmf, 6))
        assertEquals(100, Riff.le24(anmf, 12))
        assertEquals(0x02, anmf[15].toInt()) // sem mesclagem
        val sub = Riff.parseChunks(anmf, 16, anmf.size)
        assertEquals(listOf("ALPH", "VP8 "), sub.map { it.fourCC })
        assertArrayEquals(byteArrayOf(1, 2, 3), sub[0].payload) // bloco ímpar recebe preenchimento e volta íntegro
        assertEquals(10, sub[1].payload.size)

        val sub2 = Riff.parseChunks(chunks[3].payload, 16, chunks[3].payload.size)
        assertEquals("VP8L", sub2.single().fourCC)
        assertEquals(7, sub2.single().payload.size)
    }

    @Test
    fun frameSizeCountsHeadersAndPadding() {
        val f = frame("ALPH" to ByteArray(3), "VP8 " to ByteArray(10))
        assertEquals((8 + 3 + 1) + (8 + 10), f.size)
    }

    @Test
    fun durationIsClampedToWhatsAppMinimum() {
        val f = frame("VP8L" to ByteArray(4))
        val bytes = WebpAnimEncoder.mux(listOf(f, f), 96, 96, 1)
        val anmf = Riff.parse(bytes)!!.first { it.fourCC == "ANMF" }.payload
        assertEquals(8, Riff.le24(anmf, 12))
    }

    @Test
    fun parseRejectsNonWebp() {
        assertNull(Riff.parse("GIF89a-not-a-webp".toByteArray()))
    }
}
