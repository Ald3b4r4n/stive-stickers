package br.com.arsoftwaredevelopment.stivestickers.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.ui.about.AboutScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.editor.EditorScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.home.HomeScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.pack.PackScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.StiveTheme
import br.com.arsoftwaredevelopment.stivestickers.update.UpdateChecker
import com.github.takahirom.roborazzi.captureRoboImage
import br.com.arsoftwaredevelopment.stivestickers.image.TextItem as I
import br.com.arsoftwaredevelopment.stivestickers.image.TextKind as K
import br.com.arsoftwaredevelopment.stivestickers.image.TextFont as F
import androidx.compose.ui.test.hasText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Capturas das telas principais renderizadas no PC (sem emulador), para revisar o visual.
 * Rode: gradlew testDebugUnitTest --tests "*ScreenshotTest*" -Proborazzi.test.record=true
 * As imagens ficam em app/build/outputs/roborazzi/.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTest {

    @get:Rule val compose = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val out = "build/outputs/roborazzi"

    @Before fun setUp() {
        PackRepository.init(context)
        PackRepository.snapshot().forEach { PackRepository.deletePack(it.id) }
        UpdateChecker.latest.value = UpdateChecker.Status.UpToDate
    }

    private fun sticker(color: Int, emoji: String): ByteArray {
        val b = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.WHITE; c.drawCircle(256f, 256f, 236f, p)
        p.color = color; c.drawCircle(256f, 256f, 210f, p)
        p.color = Color.BLACK; p.textSize = 190f; p.textAlign = Paint.Align.CENTER
        c.drawText(emoji, 256f, 320f, p)
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private fun samplePacks(): String {
        val full = PackRepository.createPack("Memes da firma", "Stive")
        listOf(0xFFFFD23F, 0xFF2EC4A0, 0xFFFF5D5D, 0xFF5AA9FF, 0xFFB388FF).forEachIndexed { i, col ->
            PackRepository.addSticker(full.id, sticker(col.toInt(), listOf("A", "B", "C", "D", "E")[i]), listOf("😀"))
        }
        PackRepository.createPack("Stive wonder", "Mike Coder")
        PackRepository.createPack("Reações animadas", "Stive", animated = true)
        return full.id
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent { content() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1500)
        compose.onRoot().captureRoboImage("$out/$name.png")
    }

    @Test fun home() {
        samplePacks()
        shot("home") { StiveTheme(darkTheme = false) { HomeScreen(null, false, {}, {}, { _, _, _ -> }, {}, {}, {}) } }
    }

    @Test fun homeEmpty() {
        shot("home_empty") { StiveTheme(darkTheme = false) { HomeScreen(null, false, {}, {}, { _, _, _ -> }, {}, {}, {}) } }
    }

    @Test fun homeDark() {
        samplePacks()
        shot("home_dark") { StiveTheme(darkTheme = true) { HomeScreen(null, false, {}, {}, { _, _, _ -> }, {}, {}, {}) } }
    }

    @Test fun packFull() {
        val id = samplePacks()
        shot("pack") { StiveTheme(darkTheme = false) { PackScreen(id, {}, {}, {}, {}, {}, {}) } }
    }

    @Test fun packEmpty() {
        samplePacks()
        val id = PackRepository.snapshot().first { it.name == "Stive wonder" }.id
        shot("pack_empty") { StiveTheme(darkTheme = false) { PackScreen(id, {}, {}, {}, {}, {}, {}) } }
    }

    @Test fun editor() {
        val id = samplePacks()
        val img = File(context.cacheDir, "photo.png")
        val b = Bitmap.createBitmap(900, 900, Bitmap.Config.ARGB_8888)
        Canvas(b).apply {
            drawColor(0xFF8FA3B5.toInt())
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = 0xFF6B5A4A.toInt(); drawCircle(450f, 330f, 150f, p)
            p.color = 0xFF3D4A3A.toInt(); drawRoundRect(230f, 470f, 670f, 900f, 120f, 120f, p)
        }
        img.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        shot("editor") { StiveTheme(darkTheme = false) { EditorScreen(id, Uri.fromFile(img), {}, {}) } }
    }

    private fun photo(): Bitmap = Bitmap.createBitmap(900, 900, Bitmap.Config.ARGB_8888).apply {
        Canvas(this).apply {
            drawColor(0xFF8FA3B5.toInt())
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = 0xFF6B5A4A.toInt(); drawCircle(450f, 330f, 150f, p)
            p.color = 0xFF3D4A3A.toInt(); drawRoundRect(230f, 470f, 670f, 900f, 120f, 120f, p)
        }
    }

    @Test fun editorCrop() {
        val id = samplePacks()
        val img = File(context.cacheDir, "photo_crop.png")
        img.outputStream().use { photo().compress(Bitmap.CompressFormat.PNG, 100, it) }
        compose.setContent { StiveTheme(darkTheme = false) { EditorScreen(id, Uri.fromFile(img), {}, {}) } }
        repeat(3) { compose.mainClock.advanceTimeBy(500); Thread.sleep(200); compose.waitForIdle() }
        compose.onNode(androidx.compose.ui.test.hasText("Crop")).performClick()
        compose.waitForIdle()
        compose.onNode(androidx.compose.ui.test.hasText("4:3")).performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("$out/editor_crop.png")
    }

    @Test fun textStyles() {
        val spec = br.com.arsoftwaredevelopment.stivestickers.image.StickerSpec(
            texts = listOf(
                I(1, "galopeeeira", y = 0.86f, size = 0.12f, kind = K.OUTLINE, font = F.HEAVY),
                I(2, "Bom dia, grupo!", x = 0.3f, y = 0.14f, size = 0.07f, color = Color.BLACK, accent = Color.WHITE, kind = K.BUBBLE, tailX = 0.47f, tailY = 0.4f),
                I(3, "hmm...", x = 0.76f, y = 0.2f, size = 0.06f, color = Color.BLACK, accent = 0xFFFFD60A.toInt(), kind = K.THOUGHT, tailRight = false, font = F.HAND),
                I(4, "SEXTOU", x = 0.5f, y = 0.55f, size = 0.09f, color = Color.WHITE, accent = 0xFFFF3B30.toInt(), kind = K.BOX, rotation = -8f),
            )
        )
        val layer = photo()
        compose.setContent {
            StiveTheme(darkTheme = false) {
                androidx.compose.material3.Surface {
                    androidx.compose.foundation.layout.Column(
                        androidx.compose.ui.Modifier.padding(16.dp),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                    ) {
                        br.com.arsoftwaredevelopment.stivestickers.ui.editor.ComposeStage(
                            layer = layer, spec = spec, selectedId = 2L, onSelect = {}, onSpec = {},
                            modifier = androidx.compose.ui.Modifier.size(360.dp),
                        )
                        br.com.arsoftwaredevelopment.stivestickers.ui.editor.LayerTools(
                            spec = spec, onSpec = {}, selectedId = 2L, onSelect = {}, onEdit = {}, imageTools = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("$out/text_styles.png")
    }

    @Test fun balloonStyles() {
        val y = 0xFFFFD60A.toInt()
        val spec = br.com.arsoftwaredevelopment.stivestickers.image.StickerSpec(
            texts = listOf(
                I(1, "AAAAH!", x = 0.3f, y = 0.16f, size = 0.08f, color = Color.BLACK, accent = y, kind = K.SHOUT, font = F.HEAVY, tailX = 0.5f, tailY = 0.42f),
                I(2, "psiu...", x = 0.76f, y = 0.14f, size = 0.06f, color = Color.BLACK, accent = Color.WHITE, kind = K.WHISPER, tailX = 0.6f, tailY = 0.36f),
                I(3, "Eu?", x = 0.2f, y = 0.5f, size = 0.07f, color = Color.BLACK, accent = Color.WHITE, kind = K.OVAL, tailX = 0.36f, tailY = 0.66f),
                I(4, "Socorro", x = 0.76f, y = 0.5f, size = 0.06f, color = Color.BLACK, accent = 0xFFB4F0E0.toInt(), kind = K.WAVY, tailX = 0.6f, tailY = 0.66f),
                I(5, "Narrador: era segunda.", x = 0.5f, y = 0.86f, size = 0.055f, color = Color.BLACK, accent = Color.WHITE, kind = K.SQUARE, tailX = 0.5f, tailY = 0.72f),
            )
        )
        val layer = photo()
        compose.setContent {
            StiveTheme(darkTheme = false) {
                androidx.compose.material3.Surface {
                    androidx.compose.foundation.layout.Column(
                        androidx.compose.ui.Modifier.padding(16.dp),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                    ) {
                        br.com.arsoftwaredevelopment.stivestickers.ui.editor.ComposeStage(
                            layer = layer, spec = spec, selectedId = 1L, onSelect = {}, onSpec = {},
                            modifier = androidx.compose.ui.Modifier.size(360.dp),
                        )
                        br.com.arsoftwaredevelopment.stivestickers.ui.editor.LayerTools(
                            spec = spec, onSpec = {}, selectedId = 1L, onSelect = {}, onEdit = {}, imageTools = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("$out/balloon_styles.png")
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test fun videoFrame() {
        val fake = object : br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource {
            override val kind = br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource.Kind.VIDEO
            override val durationMs = 8_400L
            override val hasAudio = true
            override fun frameAt(ms: Long): Bitmap = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).apply {
                    drawColor(0xFF5AA9FF.toInt())
                    val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = 0xFFFFD23F.toInt(); drawCircle(320f, 180f, 120f, p)
                }
            }
            override fun framesAt(times: List<Long>, onProgress: (Int) -> Unit) = times.map { frameAt(it) }
            override fun close() {}
        }
        compose.setContent {
            StiveTheme(darkTheme = false) {
                br.com.arsoftwaredevelopment.stivestickers.ui.editor.VideoFramePicker(fake, {}, {})
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1500)
        com.github.takahirom.roborazzi.captureScreenRoboImage("$out/video_frame.png")
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test fun packSources() {
        val id = samplePacks()
        compose.setContent { StiveTheme(darkTheme = false) { PackScreen(id, {}, {}, {}, {}, {}, {}) } }
        compose.waitForIdle()
        compose.onNode(androidx.compose.ui.test.hasText("New sticker")).performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        com.github.takahirom.roborazzi.captureScreenRoboImage("$out/pack_sources.png")
    }

    @Test fun clipPlayer() {
        val fake = object : br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource {
            override val kind = br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource.Kind.GIF
            override val durationMs = 8_000L
            override val hasAudio = false
            override fun frameAt(ms: Long): Bitmap = Bitmap.createBitmap(480, 270, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).apply {
                    drawColor(Color.HSVToColor(floatArrayOf(ms / 8_000f * 300f, 0.55f, 0.95f)))
                    val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = Color.WHITE
                    drawCircle(60f + ms / 8_000f * 360f, 135f, 60f, p)
                }
            }
            override fun framesAt(times: List<Long>, onProgress: (Int) -> Unit) = times.map { frameAt(it) }
            override fun close() {}
        }
        compose.setContent {
            StiveTheme(darkTheme = false) {
                androidx.compose.material3.Surface {
                    br.com.arsoftwaredevelopment.stivestickers.ui.editor.ClipPlayer(
                        source = fake, poster = fake.frameAt(2_000), startMs = 2_000f, endMs = 5_000f, fps = 10,
                        playing = false, onPlayingChange = {}, frameLock = kotlinx.coroutines.sync.Mutex(),
                        soundByDefault = false, maxWindowMs = 10_000L, onRangeChange = { _, _ -> },
                        modifier = androidx.compose.ui.Modifier.padding(20.dp),
                    )
                }
            }
        }
        // As miniaturas carregam em segundo plano depois de um pequeno atraso.
        repeat(4) { compose.mainClock.advanceTimeBy(500); Thread.sleep(300); compose.waitForIdle() }
        compose.onRoot().captureRoboImage("$out/clip_player.png")
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test fun packSelect() {
        val id = samplePacks()
        compose.setContent { StiveTheme(darkTheme = false) { PackScreen(id, {}, {}, {}, {}, {}, {}) } }
        compose.waitForIdle()
        val tiles = compose.onAllNodes(androidx.compose.ui.test.hasText("😀"))
        tiles[0].performTouchInput { longClick() }
        compose.waitForIdle()
        tiles[2].performClick()
        tiles[3].performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        compose.onRoot().captureRoboImage("$out/pack_select.png")
        compose.onNode(androidx.compose.ui.test.hasContentDescription("Delete selected")).performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        com.github.takahirom.roborazzi.captureScreenRoboImage("$out/pack_select_confirm.png")
    }

    private fun withSound(packId: String, vararg indexes: Int) {
        val silence = byteArrayOf(0xF8.toByte(), 0xFF.toByte(), 0xFE.toByte())
        val ogg = br.com.arsoftwaredevelopment.stivestickers.sound.OggOpus.mux(List(51) { silence }, 312, 48_000, 1)
        val stickers = PackRepository.get(packId)!!.stickers
        indexes.forEach {
            PackRepository.setSound(packId, stickers[it].fileName, br.com.arsoftwaredevelopment.stivestickers.sound.StickerSound(ogg, "opus"))
        }
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test @Config(sdk = [35], qualifiers = "pt-rBR-w393dp-h852dp-xxhdpi")
    fun packSound() {
        val id = samplePacks()
        withSound(id, 0, 3)
        compose.setContent { StiveTheme(darkTheme = false) { PackScreen(id, {}, {}, {}, {}, {}, {}) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$out/pack_sound.png")
        compose.onAllNodes(androidx.compose.ui.test.hasText("😀"))[0].performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        com.github.takahirom.roborazzi.captureScreenRoboImage("$out/pack_sound_sheet.png")
    }

    @Test @Config(sdk = [35], qualifiers = "pt-rBR-w393dp-h852dp-xxhdpi")
    fun soundTrimmer() {
        val peaks = FloatArray(72) { i -> (0.15f + 0.8f * kotlin.math.abs(kotlin.math.sin(i * 0.37f) * kotlin.math.cos(i * 0.11f))) }
        shot("sound_trimmer") {
            StiveTheme(darkTheme = false) {
                androidx.compose.material3.Surface {
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding(24.dp)) {
                        br.com.arsoftwaredevelopment.stivestickers.ui.sound.SoundTrimmer(
                            durationMs = 31_000, startMs = 8_200f, endMs = 14_900f, peaks = peaks, positionMs = 10_500,
                            onRange = { _, _ -> }, onPlay = {},
                        )
                    }
                }
            }
        }
    }

    private val openedPacks = mutableListOf<String>()

    private fun sounds(dark: Boolean = false, newPack: String? = null) {
        compose.setContent {
            StiveTheme(darkTheme = dark) {
                br.com.arsoftwaredevelopment.stivestickers.ui.sound.SoundsScreen(newPack, {}, {}, { openedPacks += it }, { openedPacks += "v:$it" }, { openedPacks += "f:$it" }, {})
            }
        }
        compose.waitForIdle()
    }

    @Test @Config(sdk = [35], qualifiers = "pt-rBR-w393dp-h852dp-xxhdpi")
    fun soundsSection() {
        withSound(samplePacks(), 0, 2, 3)
        sounds()
        // Só as que têm som aparecem: uma legenda com o nome do pacote por figurinha.
        assertEquals(3, compose.onAllNodes(hasText("Memes da firma")).fetchSemanticsNodes().size)
        compose.onRoot().captureRoboImage("$out/sounds.png")
        // "De uma foto" só oferece pacotes estáticos.
        compose.onNode(hasText("De uma foto")).performClick()
        compose.waitForIdle()
        compose.onNode(hasText("Reações animadas")).assertDoesNotExist()
        compose.onAllNodes(hasText("Memes da firma") and hasText("5 figurinhas"))[0].performClick()
        assertTrue(openedPacks.single().startsWith("f:"))
    }

    @Test @Config(sdk = [35], qualifiers = "pt-rBR-w393dp-h852dp-xxhdpi")
    fun soundsEmpty() {
        sounds(dark = true)
        compose.onRoot().captureRoboImage("$out/sounds_empty_dark.png")
    }

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    @Test @Config(sdk = [35], qualifiers = "pt-rBR-w393dp-h852dp-xxhdpi")
    fun soundsNewFromPhoto() {
        // Ao voltar do editor, a figurinha nova já abre pedindo o som.
        sounds(newPack = samplePacks())
        compose.mainClock.advanceTimeBy(800)
        com.github.takahirom.roborazzi.captureScreenRoboImage("$out/sounds_new.png")
        compose.onNode(hasText("Gravar")).assertExists()
        compose.onNode(hasText("Abrir pacote Memes da firma")).performClick()
        assertEquals(1, openedPacks.size)
    }

    @Test @Config(sdk = [35], qualifiers = "pt-rBR-w393dp-h852dp-xxhdpi")
    fun homeSounds() {
        withSound(samplePacks(), 0, 3)
        shot("home_sounds") { StiveTheme(darkTheme = false) { HomeScreen(null, false, {}, {}, { _, _, _ -> }, {}, {}, {}) } }
    }

    @Test @Config(sdk = [35], qualifiers = "pt-rBR-w393dp-h3600dp-xhdpi")
    fun about() {
        shot("about") { StiveTheme(darkTheme = false) { AboutScreen({}) } }
        Thread.sleep(500)
        compose.waitForIdle()
        compose.onNode(hasText("instalada")).assertExists()
        compose.onRoot().captureRoboImage("$out/about.png")
    }

    @Test @Config(sdk = [35], qualifiers = "en-rUS-w393dp-h3600dp-xhdpi")
    fun aboutDark() {
        shot("about_dark") { StiveTheme(darkTheme = true) { AboutScreen({}) } }
    }
}
