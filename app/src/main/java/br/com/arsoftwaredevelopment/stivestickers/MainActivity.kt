package br.com.arsoftwaredevelopment.stivestickers

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.arsoftwaredevelopment.stivestickers.ui.about.AboutScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.browser.GifBrowserScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.editor.AnimatedEditorScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.editor.EditorScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.home.HomeScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.pack.PackScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.sound.SoundsScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.StiveTheme

sealed interface Screen {
    data object Home : Screen
    data class Pack(val packId: String) : Screen
    /** Com [sound], ao salvar volta para a seção de sons já pedindo o som da figurinha nova. */
    data class Editor(val packId: String, val initialImage: Uri? = null, val sound: Boolean = false) : Screen
    /** Com [sound] e um pacote, a figurinha sai com o som do vídeo; sem pacote, só prepara o vídeo na galeria. */
    data class AnimatedEditor(val packId: String?, val media: Uri? = null, val sound: Boolean = false) : Screen
    data class GifBrowser(val packId: String?) : Screen
    /** Seção das figurinhas com som. */
    data object Sounds : Screen
    data object About : Screen
}

class MainActivity : ComponentActivity() {

    private var stack by mutableStateOf(listOf<Screen>(Screen.Home))
    private var sharedImage by mutableStateOf<Uri?>(null)
    private var sharedIsAnimated by mutableStateOf(false)
    /** Mídia escolhida no navegador sem pacote definido: aguarda a escolha do pacote animado. */
    private var pendingGif by mutableStateOf<Uri?>(null)
    /** Pacote cuja última figurinha acabou de ser criada para receber um som. */
    private var newSoundSticker by mutableStateOf<String?>(null)
    private var navForward = true

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleShareIntent(intent)

        setContent {
            StiveTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BackHandler(enabled = stack.size > 1) { pop() }
                    val current = stack.last()
                    AnimatedContent(
                        targetState = current,
                        transitionSpec = {
                            val dir = if (navForward) 1 else -1
                            (slideInHorizontally(tween(280)) { it / 6 * dir } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(280)) { -it / 6 * dir } + fadeOut(tween(180)))
                        },
                        label = "nav",
                    ) { screen ->
                        when (screen) {
                            Screen.Home -> HomeScreen(
                                sharedImage = sharedImage ?: pendingGif,
                                sharedIsAnimated = sharedIsAnimated || pendingGif != null,
                                onSharedImageConsumed = { sharedImage = null; pendingGif = null; sharedIsAnimated = false },
                                onOpenPack = { push(Screen.Pack(it)) },
                                onCreateSticker = { packId, uri, animated ->
                                    push(if (animated) Screen.AnimatedEditor(packId, uri) else Screen.Editor(packId, uri))
                                },
                                onSearchGifs = { push(Screen.GifBrowser(null)) },
                                onOpenSounds = { push(Screen.Sounds) },
                                onAbout = { push(Screen.About) },
                            )
                            is Screen.Pack -> PackScreen(
                                packId = screen.packId,
                                onBack = ::pop,
                                onNewSticker = { push(Screen.Editor(screen.packId)) },
                                onNewStickerFrom = { uri -> push(Screen.Editor(screen.packId, uri)) },
                                onNewAnimated = { push(Screen.AnimatedEditor(screen.packId)) },
                                onNewAnimatedFrom = { uri -> push(Screen.AnimatedEditor(screen.packId, uri)) },
                                onSearchGifs = { push(Screen.GifBrowser(screen.packId)) },
                            )
                            is Screen.AnimatedEditor -> AnimatedEditorScreen(
                                packId = screen.packId,
                                initialMedia = screen.media,
                                soundMode = screen.sound && screen.packId == null,
                                startWithSound = screen.sound && screen.packId != null,
                                onClose = ::pop,
                                onSaved = {
                                    navForward = false
                                    val id = screen.packId
                                    stack = stack.dropLast(1).let { s ->
                                        if (id == null || s.lastOrNull() == Screen.Pack(id)) s else s + Screen.Pack(id)
                                    }
                                },
                            )
                            is Screen.GifBrowser -> GifBrowserScreen(
                                onClose = ::pop,
                                onMediaReady = { uri ->
                                    val id = screen.packId
                                    navForward = true
                                    if (id != null) {
                                        stack = stack.dropLast(1) + Screen.AnimatedEditor(id, uri)
                                    } else {
                                        // Volta ao início para escolher (ou criar) o pacote animado.
                                        pendingGif = uri
                                        stack = listOf(Screen.Home)
                                    }
                                },
                            )
                            is Screen.Editor -> EditorScreen(
                                packId = screen.packId,
                                initialImage = screen.initialImage,
                                onClose = ::pop,
                                onSaved = {
                                    navForward = false
                                    if (screen.sound) {
                                        newSoundSticker = screen.packId
                                        stack = stack.dropLast(1)
                                    } else
                                    // Após salvar, volta para o pacote (substitui o editor).
                                    stack = stack.dropLast(1).let { s ->
                                        if (s.lastOrNull() == Screen.Pack(screen.packId)) s else s + Screen.Pack(screen.packId)
                                    }
                                },
                            )
                            Screen.Sounds -> SoundsScreen(
                                newStickerPack = newSoundSticker,
                                onNewStickerShown = { newSoundSticker = null },
                                onBack = ::pop,
                                onOpenPack = { push(Screen.Pack(it)) },
                                onFromVideo = { push(Screen.AnimatedEditor(it, null, sound = true)) },
                                onFromPhoto = { push(Screen.Editor(it, sound = true)) },
                                onExportVideo = { push(Screen.AnimatedEditor(null, null, sound = true)) },
                            )
                            Screen.About -> AboutScreen(onBack = ::pop)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    /** Mídia recebida por "Compartilhar" (SEND) ou "Abrir com"/"Editar com" (VIEW/EDIT) da galeria. */
    private fun handleShareIntent(intent: Intent?) {
        intent ?: return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> intent.data
            else -> null
        }
        val type = intent.type ?: uri?.let { runCatching { contentResolver.getType(it) }.getOrNull() } ?: return
        if (!(type.startsWith("image/") || type.startsWith("video/"))) return
        if (uri != null) {
            sharedIsAnimated = type.startsWith("video/") || type == "image/gif"
            sharedImage = uri
            stack = listOf(Screen.Home)
        }
    }

    private fun push(screen: Screen) {
        navForward = true
        stack = stack + screen
    }

    private fun pop() {
        navForward = false
        if (stack.size > 1) stack = stack.dropLast(1)
    }
}
