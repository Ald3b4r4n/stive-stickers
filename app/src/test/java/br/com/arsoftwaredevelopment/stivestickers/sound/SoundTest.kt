package br.com.arsoftwaredevelopment.stivestickers.sound

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class SoundTest {

    private class Page(val granule: Long, val flags: Int, val packets: List<ByteArray>)

    private val silence = byteArrayOf(0xF8.toByte(), 0xFF.toByte(), 0xFE.toByte())

    private fun pages(b: ByteArray): List<Page> {
        val out = ArrayList<Page>()
        var at = 0
        while (at < b.size) {
            assertEquals("OggS", String(b, at, 4, Charsets.US_ASCII))
            var g = 0L
            for (k in 7 downTo 0) g = (g shl 8) or (b[at + 6 + k].toLong() and 0xFF)
            val segs = b[at + 26].toInt() and 0xFF
            var body = at + 27 + segs
            val packets = ArrayList<ByteArray>()
            var len = 0
            for (s in 0 until segs) {
                val v = b[at + 27 + s].toInt() and 0xFF
                len += v
                if (v < 255) { packets += b.copyOfRange(body, body + len); body += len; len = 0 }
            }
            out += Page(g, b[at + 5].toInt(), packets)
            at = body
        }
        return out
    }

    /** Pacotes de 20 ms com tamanhos variados, inclusive múltiplos de 255 (caso delicado do Ogg). */
    @Test fun oggKeepsPacketsAndTimesWithoutGaps() {
        val sizes = listOf(3, 254, 255, 256, 510, 900)
        val samples = 9_900 * 48L
        val packets = List(((312 + samples + 959) / 960).toInt()) { i ->
            Random(i).nextBytes(sizes[i % sizes.size]).also { it[0] = 0xF8.toByte() }
        }
        val ogg = OggOpus.mux(packets, 312, samples, 7)
        val pages = pages(ogg)
        assertEquals(2, pages.first().flags)
        assertEquals(4, pages.last().flags)
        val audio = pages.drop(2)
        val read = audio.flatMap { it.packets }
        assertEquals(packets.size, read.size)
        packets.zip(read).forEach { (a, b) -> assertArrayEquals(a, b) }
        var total = 0L
        audio.dropLast(1).forEach { p -> total += p.packets.size * 960L; assertEquals(total, p.granule) }
        assertEquals(312 + samples, audio.last().granule)
        assertEquals(9_900L, SoundRules.oggOpusDurationMs(ogg))
        assertNull(SoundRules.problem(StickerSound(ogg, "opus")))
    }

    /** Silêncio de verdade em Opus, gravado em disco para conferir com um decodificador externo. */
    @Test fun writesPlayableSilence() {
        val ogg = OggOpus.mux(List(51) { silence }, 312, 48_000, 42)
        File("build/outputs/sound").apply { mkdirs() }.resolve("silence.opus").writeBytes(ogg)
        assertEquals(1_000L, SoundRules.oggOpusDurationMs(ogg))
    }

    @Test fun rejectsWhatWhatsAppRejects() {
        val long = OggOpus.mux(List(520) { silence }, 312, 10_100 * 48L, 1)
        assertNotNull(SoundRules.problem(StickerSound(long, "opus")))
        assertNotNull(SoundRules.problem(StickerSound(ByteArray(0), "opus")))
        assertNotNull(SoundRules.problem(StickerSound(ByteArray(100), "m4a")))
        assertNotNull(SoundRules.problem(StickerSound(ByteArray(100), "mp3")))
    }

    @Test fun removesEditListWithoutMovingAnything() {
        fun box(type: String, vararg inside: ByteArray): ByteArray {
            val body = ByteArrayOutputStream().also { o -> inside.forEach { o.write(it) } }.toByteArray()
            val n = body.size + 8
            return byteArrayOf((n shr 24).toByte(), (n shr 16).toByte(), (n shr 8).toByte(), n.toByte()) + type.toByteArray() + body
        }
        val mp4 = box("ftyp", "M4A ".toByteArray()) + box("mdat", ByteArray(40)) +
            box("moov", box("mvhd", ByteArray(20)), box("trak", box("tkhd", ByteArray(10)), box("edts", box("elst", ByteArray(16))), box("mdia")))
        assertEquals("tem edit list", SoundRules.problem(StickerSound(mp4, "m4a")))
        val fixed = SoundRules.disableEditLists(mp4)
        assertEquals(mp4.size, fixed.size)
        assertNull(SoundRules.problem(StickerSound(fixed, "m4a")))
    }

    @Test fun readsPreSkipFromEncoderConfig() {
        val head = "AOPUSHDR".toByteArray() + ByteArray(8) + "OpusHead".toByteArray() + byteArrayOf(1, 1, 0x38, 0x01) + ByteArray(7)
        assertEquals(312, OggOpus.preSkipFrom(head))
        assertNull(OggOpus.preSkipFrom(ByteArray(5)))
    }

    @Test fun resampleKeepsToneAndLength() {
        val src = FloatArray(44_100) { sin(2 * PI * 440 * it / 44_100).toFloat() }
        val out = Pcm.resample(src, 44_100, 48_000)
        assertEquals(48_000, out.size)
        for (i in 2_000 until 46_000) assertEquals(sin(2 * PI * 440 * i / 48_000), out[i].toDouble(), 0.005)
        assertEquals(24_000, Pcm.resample(FloatArray(48_000), 96_000, 48_000).size)
    }

    @Test fun levelsVolumeWithoutClipping() {
        val quiet = Pcm.finish(FloatArray(48_000) { 0.05f * sin(it / 20f) }, 48_000)
        val loud = Pcm.finish(FloatArray(48_000) { sin(it / 20f) }, 48_000)
        val q = quiet.maxOf { abs(it) }
        val l = loud.maxOf { abs(it) }
        assertTrue("$q $l", q > 0.15f && l <= 0.95f && abs(q - l) < 0.06f)
        assertTrue(abs(quiet.first()) < 0.01f && abs(loud.last()) < 0.01f)
        assertTrue(Pcm.finish(FloatArray(100), 48_000).all { it == 0f })
    }
}
