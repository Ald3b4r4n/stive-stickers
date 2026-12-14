package br.com.arsoftwaredevelopment.stivestickers.ui.editor

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import android.util.Log
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.animated.AnimatedStickerMaker
import br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource
import br.com.arsoftwaredevelopment.stivestickers.ui.components.pop
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val THUMBS = 8

/**
 * Mini player do editor animado: mostra o vídeo (ou GIF/WebP), toca em loop só o trecho
 * escolhido e traz uma faixa de miniaturas com o trecho que entra na figurinha em destaque.
 * Tocar ou arrastar a faixa mostra qualquer ponto do arquivo.
 *
 * Vídeos tocam no ExoPlayer (com som opcional); GIF e WebP tocam os mesmos quadros que a
 * figurinha vai ter, no FPS escolhido. Leituras de quadros passam por [frameLock], o mesmo
 * cadeado do editor, porque o leitor de vídeo não aceita acessos simultâneos.
 */
@Composable
internal fun ClipPlayer(
    source: FrameSource,
    poster: Bitmap?,
    startMs: Float,
    endMs: Float,
    fps: Int,
    playing: Boolean,
    onPlayingChange: (Boolean) -> Unit,
    frameLock: Mutex,
    soundByDefault: Boolean,
    maxWindowMs: Long,
    onRangeChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ink = popInk()
    val duration = source.durationMs.coerceAtLeast(1L)
    val start by rememberUpdatedState(startMs)
    val end by rememberUpdatedState(endMs)
    val setPlaying by rememberUpdatedState(onPlayingChange)

    var position by remember(source) { mutableFloatStateOf(startMs) }
    var muted by remember(soundByDefault) { mutableStateOf(!soundByDefault) }
    var still by remember(source) { mutableStateOf<Bitmap?>(null) }
    var preparing by remember { mutableStateOf(false) }
    var videoSize by remember { mutableStateOf(VideoSize.UNKNOWN) }

    // ── Player de vídeo (só para vídeos; GIF/WebP usam os quadros do próprio arquivo) ──
    val uri = source.playableUri
    var videoFailed by remember(uri) { mutableStateOf(false) }
    val exo = remember(uri) {
        uri?.let {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(it))
                repeatMode = Player.REPEAT_MODE_OFF
                prepare()
                seekTo(startMs.toLong())
            }
        }
    }
    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(size: VideoSize) { videoSize = size }
            override fun onPlayerError(error: PlaybackException) {
                Log.w("ClipPlayer", "Vídeo não tocou, usando quadros: ${error.errorCodeName}")
                videoFailed = true
            }
        }
        exo?.addListener(listener)
        onDispose { exo?.removeListener(listener); exo?.release() }
    }
    // Se o vídeo não tocar, o mini player cai para os quadros lidos pelo editor.
    val player = exo?.takeIf { !videoFailed }
    // Pausa quando o app sai da tela.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) setPlaying(false) }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    // Mexer nas pontas do trecho pausa e mostra o quadro da ponta arrastada.
    var lastStart by remember { mutableFloatStateOf(startMs) }
    var lastEnd by remember { mutableFloatStateOf(endMs) }
    LaunchedEffect(startMs, endMs) {
        val moved = when {
            startMs != lastStart -> startMs
            endMs != lastEnd -> endMs
            else -> null
        }
        lastStart = startMs; lastEnd = endMs
        if (moved != null) { setPlaying(false); position = moved }
    }

    LaunchedEffect(muted, player) { player?.volume = if (muted) 0f else 1f }

    // Parado: o vídeo vai até a posição; GIF/WebP carregam o quadro dela.
    LaunchedEffect(position, playing, player) {
        if (playing) return@LaunchedEffect
        if (player != null) { player.seekTo(position.toLong()); return@LaunchedEffect }
        if (still != null) delay(150)
        val f = withContext(Dispatchers.IO) {
            frameLock.withLock { runCatching { source.frameAt(position.toLong())?.let { shrink(it, 360) } }.getOrNull() }
        }
        if (f != null) still = f
    }

    // Tocando: repete o trecho escolhido.
    LaunchedEffect(playing, player, fps) {
        if (!playing) { player?.pause(); return@LaunchedEffect }
        if (player != null) {
            if (position < start || position >= end - 60f) player.seekTo(start.toLong())
            player.play()
            while (true) {
                val pos = player.currentPosition.toFloat()
                if (pos >= end || player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(start.toLong()); position = start
                } else if (player.playbackState == Player.STATE_READY) {
                    position = pos
                }
                delay(33)
            }
        } else {
            preparing = true
            val (times, step) = AnimatedStickerMaker.sampleTimes(start.toLong(), end.toLong(), fps)
            val frames = withContext(Dispatchers.IO) {
                frameLock.withLock { runCatching { source.framesAt(times).map { shrink(it, 320) } }.getOrDefault(emptyList()) }
            }
            preparing = false
            if (frames.isEmpty()) { setPlaying(false); return@LaunchedEffect }
            var i = 0
            while (true) {
                still = frames[i]
                position = times.getOrElse(i) { start.toLong() }.toFloat()
                delay(step.toLong())
                i = (i + 1) % frames.size
            }
        }
    }

    // ── Miniaturas da faixa (uma por vez, para não travar a prévia do editor) ──
    var thumbs by remember(source) { mutableStateOf<List<Bitmap?>>(List(THUMBS) { null }) }
    LaunchedEffect(source) {
        delay(400)
        val times = List(THUMBS) { ((it + 0.5f) * duration / THUMBS).toLong() }
        if (source.kind == FrameSource.Kind.VIDEO) {
            times.forEachIndexed { i, t ->
                val b = withContext(Dispatchers.IO) {
                    frameLock.withLock { runCatching { source.frameAt(t)?.let { shrink(it, 120) } }.getOrNull() }
                }
                thumbs = thumbs.toMutableList().also { it[i] = b }
            }
        } else {
            thumbs = withContext(Dispatchers.IO) {
                frameLock.withLock { runCatching { source.framesAt(times).map { shrink(it, 120) } }.getOrDefault(emptyList()) }
            }
        }
    }

    fun scrub(ms: Float) {
        setPlaying(false)
        position = ms.coerceIn(0f, duration.toFloat())
    }

    // Regras do trecho: entre [minW] e [maxWindowMs]; uma ponta empurra a outra se preciso.
    val minW = min(300f, duration.toFloat())
    val maxW = maxWindowMs.toFloat().coerceAtLeast(minW)
    val range by rememberUpdatedState(onRangeChange)
    fun moveStart(ms: Float) {
        val s = ms.coerceIn(0f, duration - minW)
        val e = end.coerceIn(s + minW, min(s + maxW, duration.toFloat()))
        range(s, e)
    }
    fun moveEnd(ms: Float) {
        val e = ms.coerceIn(minW, duration.toFloat())
        val s = start.coerceIn(max(0f, e - maxW), e - minW)
        range(s, e)
    }

    val inClip = position >= startMs - 1f && position <= endMs + 1f
    val aspect = when {
        videoSize.width > 0 && videoSize.height > 0 -> {
            val rotated = videoSize.unappliedRotationDegrees % 180 != 0
            val w = videoSize.width * videoSize.pixelWidthHeightRatio
            if (rotated) videoSize.height / w else w / videoSize.height
        }
        poster != null -> poster.width.toFloat() / poster.height
        else -> 16f / 9f
    }.coerceIn(0.3f, 3f)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Tela
        Box(Modifier.fillMaxWidth().heightIn(max = 180.dp), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                    .clip(shape)
                    .background(Color.Black)
                    .border(2.dp, ink, shape)
                    .clickable { setPlaying(!playing) },
                contentAlignment = Alignment.Center,
            ) {
                if (player != null) {
                    val rotation = videoSize.unappliedRotationDegrees
                    AndroidView(
                        factory = { ctx -> TextureView(ctx).also { player.setVideoTextureView(it) } },
                        update = { tv -> applyRotation(tv, rotation) },
                        onRelease = { tv -> player.clearVideoTextureView(tv) },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    (still ?: poster)?.let {
                        Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    }
                }
                if (preparing) CircularProgressIndicator(Modifier.size(32.dp), color = Color.White)
                // Selo: o quadro mostrado entra ou não na figurinha.
                Text(
                    stringResource(if (inClip) R.string.clip_in else R.string.clip_out),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (inClip) Brand.Ink else Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(if (inClip) Brand.Lemon else Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        // Faixa de miniaturas: alças amarelas marcam início e fim do trecho (arraste-as);
        // tocar ou arrastar fora delas mostra aquele ponto do vídeo.
        val stripShape = RoundedCornerShape(10.dp)
        val handleW = 16.dp
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(stripShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(2.dp, ink, stripShape)
                .pointerInput(source, duration) {
                    val hw = handleW.toPx()
                    val track = (size.width - 2 * hw).coerceAtLeast(1f)
                    fun xOf(ms: Float) = hw + ms / duration * track
                    fun msOf(x: Float) = (x - hw) / track * duration
                    val grab = 26.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val x0 = down.position.x
                        val dS = kotlin.math.abs(x0 - (xOf(start) - hw / 2))
                        val dE = kotlin.math.abs(x0 - (xOf(end) + hw / 2))
                        val mode = when {
                            dS <= grab && dS <= dE -> 1
                            dE <= grab -> 2
                            else -> 0
                        }
                        val offset = when (mode) { 1 -> xOf(start) - x0; 2 -> xOf(end) - x0; else -> 0f }
                        fun apply(x: Float) = when (mode) {
                            1 -> moveStart(msOf(x + offset))
                            2 -> moveEnd(msOf(x + offset))
                            else -> scrub(msOf(x))
                        }
                        if (mode == 0) apply(x0) else setPlaying(false)
                        down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!c.pressed) break
                            if (c.positionChanged()) { apply(c.position.x); c.consume() }
                        }
                    }
                },
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = handleW)) {
                thumbs.forEach { b ->
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val hw = handleW.toPx()
                val w = size.width
                val h = size.height
                val track = w - 2 * hw
                val sx = hw + startMs / duration * track
                val ex = hw + endMs / duration * track
                val dim = Color.Black.copy(alpha = 0.6f)
                drawRect(dim, Offset.Zero, Size(sx, h))
                drawRect(dim, Offset(ex, 0f), Size(w - ex, h))
                val bw = 3.dp.toPx()
                drawRect(Brand.Lemon, Offset(sx, 0f), Size(max(0f, ex - sx), bw))
                drawRect(Brand.Lemon, Offset(sx, h - bw), Size(max(0f, ex - sx), bw))
                // Alças
                val r = CornerRadius(4.dp.toPx())
                drawRoundRect(Brand.Lemon, Offset(sx - hw, 0f), Size(hw, h), r)
                drawRoundRect(Brand.Lemon, Offset(ex, 0f), Size(hw, h), r)
                val gripH = h * 0.36f
                val gw = 2.dp.toPx()
                for (gx in listOf(sx - hw / 2, ex + hw / 2)) {
                    drawLine(Brand.Ink, Offset(gx - 2.5.dp.toPx(), (h - gripH) / 2), Offset(gx - 2.5.dp.toPx(), (h + gripH) / 2), gw)
                    drawLine(Brand.Ink, Offset(gx + 2.5.dp.toPx(), (h - gripH) / 2), Offset(gx + 2.5.dp.toPx(), (h + gripH) / 2), gw)
                }
                val px = hw + position / duration * track
                drawLine(ink, Offset(px, 0f), Offset(px, h), 4.dp.toPx())
                drawLine(Color.White, Offset(px, 0f), Offset(px, h), 2.dp.toPx())
            }
        }

        // Marcar as pontas onde a agulha está
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { setPlaying(false); moveStart(position) }) { Text(stringResource(R.string.clip_set_start)) }
            Text(
                "${formatClock(startMs.roundToInt().toLong())} – ${formatClock(endMs.roundToInt().toLong())}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { setPlaying(false); moveEnd(position) }) { Text(stringResource(R.string.clip_set_end)) }
        }

        // Controles
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .padding(end = 2.dp, bottom = 2.dp)
                    .size(44.dp)
                    .pop(Brand.Lemon, ink, CircleShape, shadow = 2.dp)
                    .clickable { setPlaying(!playing) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    stringResource(if (playing) R.string.clip_pause else R.string.clip_play),
                    tint = Brand.Ink,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (playing) R.string.clip_playing else R.string.clip_play),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "${formatClock(position.roundToInt().toLong())} / ${formatClock(duration)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (player != null && source.hasAudio) {
                IconButton(onClick = { muted = !muted }) {
                    Icon(
                        if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        stringResource(if (muted) R.string.clip_sound_on else R.string.clip_sound_off),
                    )
                }
            }
        }
    }
}

/** Gira a imagem do vídeo quando o decodificador não aplicou a rotação do arquivo. */
private fun applyRotation(tv: TextureView, degrees: Int) {
    val apply = {
        val w = tv.width.toFloat()
        val h = tv.height.toFloat()
        val m = Matrix()
        if (degrees != 0 && w > 0 && h > 0) {
            m.postRotate(degrees.toFloat(), w / 2, h / 2)
            val r = RectF(0f, 0f, w, h).also { m.mapRect(it) }
            m.postScale(w / r.width(), h / r.height(), w / 2, h / 2)
        }
        tv.setTransform(m)
    }
    if (tv.width == 0) tv.post(apply) else apply()
}

/** Reduz um quadro para o lado maior ≤ [maxPx] (economiza memória no player). */
private fun shrink(b: Bitmap, maxPx: Int): Bitmap {
    val m = max(b.width, b.height)
    if (m <= maxPx) return b
    val s = maxPx / m.toFloat()
    return Bitmap.createScaledBitmap(b, (b.width * s).roundToInt().coerceAtLeast(1), (b.height * s).roundToInt().coerceAtLeast(1), true)
}
