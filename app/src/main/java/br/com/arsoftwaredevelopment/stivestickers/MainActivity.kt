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
import br.com.arsoftwaredevelopment.stivestickers.ui.editor.EditorScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.home.HomeScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.pack.PackScreen
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.StiveTheme

sealed interface Screen {
    data object Home : Screen
    data class Pack(val packId: String) : Screen
    data class Editor(val packId: String, val initialImage: Uri? = null) : Screen
    data object About : Screen
}

class MainActivity : ComponentActivity() {

    private var stack by mutableStateOf(listOf<Screen>(Screen.Home))
    private var sharedImage by mutableStateOf<Uri?>(null)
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
                                sharedImage = sharedImage,
                                onSharedImageConsumed = { sharedImage = null },
                                onOpenPack = { push(Screen.Pack(it)) },
                                onCreateSticker = { packId, uri -> push(Screen.Editor(packId, uri)) },
                                onAbout = { push(Screen.About) },
                            )
                            is Screen.Pack -> PackScreen(
                                packId = screen.packId,
                                onBack = ::pop,
                                onNewSticker = { push(Screen.Editor(screen.packId)) },
                            )
                            is Screen.Editor -> EditorScreen(
                                packId = screen.packId,
                                initialImage = screen.initialImage,
                                onClose = ::pop,
                                onSaved = {
                                    navForward = false
                                    // Após salvar, volta para o pacote (substitui o editor).
                                    stack = stack.dropLast(1).let { s ->
                                        if (s.lastOrNull() == Screen.Pack(screen.packId)) s else s + Screen.Pack(screen.packId)
                                    }
                                },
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

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("image/") != true) return
        val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (uri != null) {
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
