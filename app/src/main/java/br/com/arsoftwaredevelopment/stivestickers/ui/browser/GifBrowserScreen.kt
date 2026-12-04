package br.com.arsoftwaredevelopment.stivestickers.ui.browser

import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopChip
import androidx.compose.foundation.border
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.DecoSticker
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import br.com.arsoftwaredevelopment.stivestickers.web.MediaDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.URLEncoder

private data class Engine(val name: String, val build: (String) -> String)

private val ENGINES = listOf(
    Engine("Tenor") { q -> "https://tenor.com/search/" + URLEncoder.encode(q.trim().replace(Regex("\\s+"), "-"), "UTF-8") + "-gifs" },
    Engine("GIPHY") { q -> "https://giphy.com/search/" + URLEncoder.encode(q.trim().replace(Regex("\\s+"), "-"), "UTF-8") },
    Engine("Google") { q -> "https://www.google.com/search?tbm=isch&tbs=itp:animated&q=" + URLEncoder.encode("$q gif", "UTF-8") },
)

private data class Candidate(val url: String, val width: Int, val height: Int, val kind: String) {
    val isVideo get() = kind == "video" || url.contains(".mp4", true) || url.contains(".webm", true)
}

/** Coleta GIFs, WebPs e vídeos visíveis na página. */
private const val COLLECT_JS = """
(function(){
  var out=[], seen={};
  function add(u,w,h,k){ if(!u||seen[u]) return; if(u.indexOf('blob:')===0) return; seen[u]=1; out.push({u:u,w:w||0,h:h||0,k:k}); }
  function anim(u){ return /\.(gif|webp|mp4|webm)(\?|#|$)/i.test(u) || /(giphy|tenor)\.com\/.*media/i.test(u) || /media\.tenor|media[0-9]*\.giphy/i.test(u); }
  document.querySelectorAll('video').forEach(function(v){
    var u=v.currentSrc||v.src; if(!u){ var s=v.querySelector('source'); u=s&&s.src; }
    add(u, v.videoWidth||v.clientWidth, v.videoHeight||v.clientHeight, 'video');
  });
  document.querySelectorAll('img').forEach(function(i){
    var u=i.currentSrc||i.src; if(u && anim(u)) add(u, i.naturalWidth||i.clientWidth, i.naturalHeight||i.clientHeight, 'img');
  });
  document.querySelectorAll('source').forEach(function(s){
    var u=s.src||(s.srcset||'').split(' ')[0]; if(u && anim(u)) add(u,0,0,'source');
  });
  document.querySelectorAll('meta[property="og:image"],meta[property="og:video"],meta[property="og:video:url"]').forEach(function(m){
    var u=m.content; if(u && anim(u)) add(u,0,0,'meta');
  });
  return JSON.stringify(out.slice(0,80));
})()
"""

/**
 * Navegador interno para pesquisar GIFs (Tenor, GIPHY, Google Imagens ou qualquer site)
 * e transformá-los em figurinhas animadas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GifBrowserScreen(onClose: () -> Unit, onMediaReady: (Uri) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var engine by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf<String?>(null) }
    var addressText by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(100) }
    var canBack by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf<List<Candidate>?>(null) }
    var confirm by remember { mutableStateOf<Candidate?>(null) }
    var downloading by remember { mutableStateOf(false) }
    // Ao sair da tela inicial, o histórico é limpo para "voltar" não cair em about:blank.
    val clearHistoryOnFinish = remember { booleanArrayOf(false) }

    val msgNone = stringResource(R.string.browser_none_found)
    val msgFailed = stringResource(R.string.browser_download_failed)
    val msgNotAnimated = stringResource(R.string.browser_not_animated)

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
        }
    }
    DisposableEffect(Unit) { onDispose { webView.stopLoading(); webView.destroy() } }

    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme
            return scheme != "http" && scheme != "https" // bloqueia intent://, market:// etc.
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            // "about:blank" é usado para voltar à tela inicial do navegador.
            if (url == "about:blank") return
            currentUrl = url; addressText = url; canBack = view.canGoBack()
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (clearHistoryOnFinish[0] && url != "about:blank") {
                view.clearHistory(); clearHistoryOnFinish[0] = false
            }
            canBack = view.canGoBack()
        }
    }
    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) { progress = newProgress }
    }
    webView.setOnLongClickListener {
        val hit = webView.hitTestResult
        val url = hit.extra
        if ((hit.type == WebView.HitTestResult.IMAGE_TYPE || hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) && url != null) {
            confirm = Candidate(url, 0, 0, "img"); true
        } else false
    }

    fun load(url: String) {
        val u = if (url.startsWith("http://") || url.startsWith("https://")) url
        else if (url.contains('.') && !url.contains(' ')) "https://$url"
        else ENGINES[engine].build(url)
        if (currentUrl == null) clearHistoryOnFinish[0] = true
        currentUrl = u; addressText = u
        webView.loadUrl(u)
    }

    fun search() { if (query.isNotBlank()) load(ENGINES[engine].build(query)) }

    fun collect() {
        webView.evaluateJavascript(COLLECT_JS) { raw ->
            val list = runCatching {
                val json = JSONArray(JSONArray("[$raw]").getString(0))
                (0 until json.length()).map { i ->
                    val o = json.getJSONObject(i)
                    Candidate(o.getString("u"), o.optInt("w"), o.optInt("h"), o.optString("k"))
                }
            }.getOrDefault(emptyList())
                .sortedByDescending { it.width * it.height }
            if (list.isEmpty()) Toast.makeText(context, msgNone, Toast.LENGTH_LONG).show() else candidates = list
        }
    }

    fun use(c: Candidate) {
        confirm = null; candidates = null
        downloading = true
        scope.launch {
            val ua = webView.settings.userAgentString
            val file = runCatching { MediaDownloader.download(context, c.url, currentUrl, ua) }.getOrNull()
            if (file == null) {
                downloading = false
                Toast.makeText(context, msgFailed, Toast.LENGTH_LONG).show(); return@launch
            }
            // Confere se é mesmo animado (GIF/WebP com mais de um quadro, ou vídeo).
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    FrameSource.open(context, Uri.fromFile(file)).use { it.durationMs > 150 }
                }.getOrDefault(false)
            }
            downloading = false
            if (ok) onMediaReady(Uri.fromFile(file)) else {
                file.delete(); Toast.makeText(context, msgNotAnimated, Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler {
        when {
            currentUrl != null && webView.canGoBack() -> webView.goBack()
            currentUrl != null -> { currentUrl = null; webView.loadUrl("about:blank") }
            else -> onClose()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    if (currentUrl == null) Text(stringResource(R.string.browser_title))
                    else OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { load(addressText) }),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    )
                },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.back)) } },
                actions = {
                    if (currentUrl != null) {
                        IconButton(onClick = { webView.goBack() }, enabled = canBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                        IconButton(onClick = { webView.reload() }) { Icon(Icons.Rounded.Refresh, null) }
                        IconButton(onClick = { currentUrl = null; webView.loadUrl("about:blank") }) { Icon(Icons.Rounded.Home, null) }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (currentUrl != null && !downloading) {
                ExtendedFloatingActionButton(
                    onClick = ::collect,
                    icon = { Icon(Icons.Rounded.Gif, null) },
                    text = { Text(stringResource(R.string.browser_capture)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            // O WebView fica sempre na árvore para manter o histórico de navegação.
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
            if (currentUrl != null && progress < 100) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
            }
            if (currentUrl == null) {
                BrowserHome(
                    query = query, onQuery = { query = it },
                    engine = engine, onEngine = { engine = it },
                    onSearch = ::search,
                    onQuick = { query = it; load(ENGINES[engine].build(it)) },
                )
            }
            if (downloading) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.browser_downloading))
                        }
                    }
                }
            }
        }
    }

    candidates?.let { list ->
        ModalBottomSheet(onDismissRequest = { candidates = null }) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp)) {
                Text(stringResource(R.string.browser_found, list.size), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.browser_pick_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    modifier = Modifier.height(420.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(list, key = { it.url }) { c ->
                        Surface(
                            onClick = { use(c) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.aspectRatio(1f),
                        ) {
                            CandidateThumb(c, currentUrl)
                        }
                    }
                }
            }
        }
    }

    confirm?.let { c ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.browser_use_title)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.size(180.dp).clip(RoundedCornerShape(20.dp)).stickerBackground()) { CandidateThumb(c, currentUrl) }
                    Spacer(Modifier.height(8.dp))
                    Text(Uri.parse(c.url).host ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            confirmButton = {
                TextButton(onClick = { use(c) }) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.browser_use))
                }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Miniatura: baixa e mostra o 1º quadro (vídeos mostram um ícone). */
@Composable
private fun CandidateThumb(c: Candidate, referer: String?) {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(null, c.url) {
        if (c.isVideo) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val f: File = MediaDownloader.download(context, c.url, referer, null)
                FrameSource.open(context, Uri.fromFile(f)).use { it.frameAt(0) }
            }.getOrNull()
        }
    }
    Box(Modifier.fillMaxSize().stickerBackground(), contentAlignment = Alignment.Center) {
        val b = bmp
        when {
            b != null -> Image(b.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            c.isVideo -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Movie, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                if (c.width > 0) Text("${c.width}×${c.height}", style = MaterialTheme.typography.labelSmall)
            }
            else -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BrowserHome(
    query: String, onQuery: (String) -> Unit,
    engine: Int, onEngine: (Int) -> Unit,
    onSearch: () -> Unit,
    onQuick: (String) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)
                    .pop(Brand.Sky, popInk(), RoundedCornerShape(24.dp), shadow = 5.dp)
                    .padding(22.dp)
            ) {
                DecoSticker("😂", rotation = 12f, modifier = Modifier.align(Alignment.TopEnd))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Gif, null, tint = Brand.Ink, modifier = Modifier.size(40.dp))
                    Text(stringResource(R.string.browser_hero_title), color = Brand.Ink, style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.browser_hero_subtitle), color = Brand.Ink.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.browser_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { IconButton(onClick = onSearch) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, null) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ENGINES.forEachIndexed { i, e ->
                    PopChip(selected = engine == i, onClick = { onEngine(i) }, label = { Text(e.name) })
                }
            }
            Text(stringResource(R.string.browser_trending), style = MaterialTheme.typography.titleSmall)
            val quick = stringResource(R.string.browser_quick_terms).split(',').map { it.trim() }
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quick.forEach { t ->
                    Surface(onClick = { onQuick(t) }, shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(t, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = androidx.compose.foundation.BorderStroke(2.dp, popInk()),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Brand.Lemon).border(1.5.dp, Brand.Ink, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.TouchApp, null, Modifier.size(18.dp), tint = Brand.Ink)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.browser_how_title), style = MaterialTheme.typography.titleSmall)
                    }
                    Text(stringResource(R.string.browser_how_text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.browser_rights), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Start)
                }
            }
        }
    }
}
