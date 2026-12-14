package br.com.arsoftwaredevelopment.stivestickers.whatsapp

import android.content.pm.PackageInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.sound.OggOpus
import br.com.arsoftwaredevelopment.stivestickers.sound.StickerSound
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

/** O que o WhatsApp lê do app quando o pacote tem figurinhas com som. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class SoundProviderTest {

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val base = "content://${StickerContentProvider.AUTHORITY}"
    private lateinit var provider: StickerContentProvider
    private lateinit var packId: String
    private val sound = StickerSound(
        OggOpus.mux(List(51) { byteArrayOf(0xF8.toByte(), 0xFF.toByte(), 0xFE.toByte()) }, 312, 48_000, 1), "opus",
    )

    @Before fun setUp() {
        PackRepository.init(context)
        PackRepository.snapshot().forEach { PackRepository.deletePack(it.id) }
        provider = Robolectric.setupContentProvider(StickerContentProvider::class.java, StickerContentProvider.AUTHORITY)
        ShadowContentResolver.registerProviderInternal(StickerContentProvider.AUTHORITY, provider)
        packId = PackRepository.createPack("Sons", "Stive").id
        PackRepository.addSticker(packId, byteArrayOf(1), listOf("😀"), sound)
        PackRepository.addSticker(packId, byteArrayOf(2), listOf("😀"))
    }

    private fun sounds(): List<String?> = provider.query(Uri.parse("$base/stickers/$packId"), null, null, null, null).use { c ->
        val col = c.getColumnIndexOrThrow("sticker_sound_file_name")
        buildList { while (c.moveToNext()) add(c.getString(col)) }
    }

    private fun install(pkg: String, version: String) = shadowOf(context.packageManager).installPackage(
        PackageInfo().apply { packageName = pkg; versionName = version },
    )

    @Test fun exposesSoundNameAndBytes() {
        val (first, second) = sounds()
        assertTrue(first!!.endsWith(".opus"))
        assertNull(second)
        val uri = Uri.parse("$base/stickers_asset/$packId/$first")
        assertEquals("audio/ogg", provider.getType(uri))
        val bytes = provider.openAssetFile(uri, "r").use { it.createInputStream().readBytes() }
        assertArrayEquals(sound.bytes, bytes)
    }

    @Test fun replacingAndRemovingUpdatesVersionAndFiles() {
        val pack = PackRepository.get(packId)!!
        val old = pack.stickers[0].soundFileName!!
        PackRepository.setSound(packId, pack.stickers[0].fileName, sound)
        val replaced = PackRepository.get(packId)!!
        assertNotEquals(old, replaced.stickers[0].soundFileName)
        assertTrue(replaced.imageDataVersion > pack.imageDataVersion)
        assertFalse(PackRepository.stickerFile(packId, old).exists())

        val current = replaced.stickers[0].soundFileName!!
        PackRepository.setSound(packId, pack.stickers[0].fileName, null)
        assertEquals(listOf(null, null), sounds())
        assertFalse(PackRepository.get(packId)!!.hasSounds)
        assertFalse(PackRepository.stickerFile(packId, current).exists())
    }

    @Test fun deletingStickerDeletesSound() {
        val s = PackRepository.get(packId)!!.stickers[0]
        PackRepository.deleteSticker(packId, s.fileName)
        assertFalse(PackRepository.stickerFile(packId, s.soundFileName!!).exists())
    }

    @Test fun brokenSoundIsNotAnnounced() {
        PackRepository.stickerFile(packId, PackRepository.get(packId)!!.stickers[0].soundFileName!!).delete()
        assertEquals(listOf(null, null), sounds())
    }

    @Test fun silentModeEndsWhenWhatsAppIsUpdated() {
        install(WhatsAppHelper.BUSINESS, "2.26.48.77")
        assertFalse(WhatsAppHelper.soundsTurnedOff(context, WhatsAppHelper.BUSINESS))
        WhatsAppHelper.turnSoundsOff(context, WhatsAppHelper.BUSINESS)
        assertTrue(WhatsAppHelper.soundsTurnedOff(context, WhatsAppHelper.BUSINESS))
        assertFalse(WhatsAppHelper.soundsTurnedOff(context, WhatsAppHelper.CONSUMER))
        install(WhatsAppHelper.BUSINESS, "2.26.50.1")
        assertFalse(WhatsAppHelper.soundsTurnedOff(context, WhatsAppHelper.BUSINESS))
    }

    @Test fun comparesWhatsAppVersions() {
        listOf("2.26.48.10", "2.26.48.74", "2.26.50", "2.27.1.1", "3.0").forEach { assertTrue(it, WhatsAppHelper.isSoundVersion(it)) }
        listOf("2.26.48.9", "2.26.47.99", "2.25.99.99", "2.26.48", null).forEach { assertFalse("$it", WhatsAppHelper.isSoundVersion(it)) }
    }
}
