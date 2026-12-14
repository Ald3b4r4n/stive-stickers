package br.com.arsoftwaredevelopment.stivestickers.ui.sound

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.data.Sticker
import br.com.arsoftwaredevelopment.stivestickers.sound.SoundDecoder
import br.com.arsoftwaredevelopment.stivestickers.sound.SoundEncoder
import br.com.arsoftwaredevelopment.stivestickers.sound.SoundRules
import br.com.arsoftwaredevelopment.stivestickers.sound.StickerSound
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopChip
import br.com.arsoftwaredevelopment.stivestickers.ui.components.popInk
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private const val TAG = "SoundUi"
private const val MIN_MS = 300f
private const val BARS = 72

/** Toca um trecho de áudio (ou só o som de um vídeo). O player é criado no primeiro toque. */
class SoundPlayer(private val context: Context) {
    var playing by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    private var exo: ExoPlayer? = null
    private var offset = 0L

    fun toggle(uri: Uri, startMs: Long = 0, endMs: Long? = null) = if (playing) stop() else play(uri, startMs, endMs)

    private fun play(uri: Uri, startMs: Long, endMs: Long?) {
        val p = exo ?: ExoPlayer.Builder(context).build().also { e ->
            exo = e
            e.setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).build(), true)
            e.trackSelectionParameters = e.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build()
            e.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) stop() }
                override fun onPlayerError(error: PlaybackException) { Log.w(TAG, "Som não tocou: ${error.errorCodeName}"); stop() }
            })
        }
        offset = startMs
        val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(startMs)
        if (endMs != null) clip.setEndPositionMs(endMs)
        p.setMediaItem(MediaItem.Builder().setUri(uri).setClippingConfiguration(clip.build()).build())
        p.prepare()
        p.play()
        positionMs = startMs
        playing = true
    }

    fun stop() {
        playing = false
        exo?.stop()
    }

    internal fun tick() { exo?.let { positionMs = offset + it.currentPosition } }

    internal fun release() {
        playing = false
        exo?.release()
        exo = null
    }
}

@Composable
fun rememberSoundPlayer(): SoundPlayer {
    val context = LocalContext.current
    val player = remember { SoundPlayer(context.applicationContext) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) player.stop() }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs); player.release() }
    }
    LaunchedEffect(player.playing) { while (player.playing) { player.tick(); delay(33) } }
    return player
}

/** Botão de ouvir/parar um som já pronto. */
@Composable
fun SoundPlayChip(file: File, modifier: Modifier = Modifier) {
    val player = rememberSoundPlayer()
    LaunchedEffect(file) { player.stop() }
    PopChip(
        selected = true, onClick = { player.toggle(Uri.fromFile(file)) }, modifier = modifier,
        label = { Text(stringResource(if (player.playing) R.string.snd_stop else R.string.snd_listen)) },
        leadingIcon = { Icon(if (player.playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)) },
    )
}

/** Som de uma figurinha já salva: ouvir, escolher de um arquivo, gravar, trocar ou remover. */
@Composable
fun StickerSoundSection(packId: String, sticker: Sticker) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var trim by remember { mutableStateOf<Uri?>(null) }
    var recording by remember { mutableStateOf(false) }
    val msgPermission = stringResource(R.string.snd_mic_permission)

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) trim = uri }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) recording = true else Toast.makeText(context, msgPermission, Toast.LENGTH_LONG).show()
    }
    fun record() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) recording = true else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    val sound = sticker.soundFileName
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.snd_title), style = MaterialTheme.typography.labelLarge)
        if (sound != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SoundPlayChip(PackRepository.stickerFile(packId, sound))
                PopChip(
                    selected = false,
                    onClick = { scope.launch(Dispatchers.IO) { PackRepository.setSound(packId, sticker.fileName, null) } },
                    label = { Text(stringResource(R.string.snd_remove)) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PopChip(
                selected = false, onClick = { runCatching { filePicker.launch(arrayOf("audio/*", "video/*", "application/ogg")) } },
                label = { Text(stringResource(R.string.snd_choose)) },
                leadingIcon = { Icon(Icons.Rounded.LibraryMusic, null, Modifier.size(18.dp)) },
            )
            PopChip(
                selected = false, onClick = ::record,
                label = { Text(stringResource(R.string.snd_record)) },
                leadingIcon = { Icon(Icons.Rounded.Mic, null, Modifier.size(18.dp)) },
            )
        }
        Text(
            stringResource(R.string.snd_hint),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }

    if (recording) RecordDialog(onDismiss = { recording = false }, onRecorded = { recording = false; trim = it })
    trim?.let { uri ->
        SoundTrimDialog(
            uri = uri,
            onDismiss = { trim = null },
            onReady = { s ->
                trim = null
                scope.launch(Dispatchers.IO) { PackRepository.setSound(packId, sticker.fileName, s) }
            },
        )
    }
}

/** Escolhe o trecho (até 10 s) de um áudio ou vídeo e o converte para o formato do WhatsApp. */
@Composable
fun SoundTrimDialog(uri: Uri, onDismiss: () -> Unit, onReady: (StickerSound) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = rememberSoundPlayer()
    var duration by remember(uri) { mutableLongStateOf(0L) }
    var start by remember(uri) { mutableFloatStateOf(0f) }
    var end by remember(uri) { mutableFloatStateOf(0f) }
    var peaks by remember(uri) { mutableStateOf(FloatArray(BARS)) }
    var busy by remember { mutableStateOf(false) }
    val msgNoAudio = stringResource(R.string.snd_no_audio)
    val msgFailed = stringResource(R.string.snd_failed)
    val dismiss by rememberUpdatedState(onDismiss)

    fun fail(t: Throwable) {
        Log.w(TAG, "Falha no som", t)
        Toast.makeText(context, if (t is SoundDecoder.NoAudioException) msgNoAudio else msgFailed, Toast.LENGTH_LONG).show()
    }

    LaunchedEffect(uri) {
        try {
            val d = SoundDecoder.durationMs(context, uri).takeIf { it > 0 } ?: containerDurationMs(context, uri)
            check(d > 0) { "Sem duração" }
            duration = d
            end = min(d.toFloat(), SoundRules.ENCODE_MAX_MS.toFloat())
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            fail(t); dismiss()
            return@LaunchedEffect
        }
        // O desenho do som é só um guia: se falhar, ainda dá para escolher o trecho ouvindo.
        try {
            SoundDecoder.waveform(context, uri, duration, BARS) { peaks = it }
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            Log.w(TAG, "Sem desenho do som", t)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.snd_trim_title)) },
        text = {
            if (duration <= 0) Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else SoundTrimmer(
                durationMs = duration, startMs = start, endMs = end, peaks = peaks,
                positionMs = if (player.playing) player.positionMs else null,
                onRange = { s, e -> player.stop(); start = s; end = e },
                onPlay = { player.toggle(uri, start.toLong(), end.toLong()) },
            )
        },
        confirmButton = {
            TextButton(
                enabled = duration > 0 && !busy,
                onClick = {
                    player.stop()
                    busy = true
                    scope.launch {
                        try {
                            onReady(SoundEncoder.encode(context, uri, start.toLong(), end.toLong()))
                        } catch (c: CancellationException) {
                            throw c
                        } catch (t: Throwable) {
                            fail(t)
                        } finally {
                            busy = false
                        }
                    }
                },
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.snd_use))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Desenho do som com o trecho em destaque; arraste o desenho para levar o trecho a outro ponto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SoundTrimmer(
    durationMs: Long, startMs: Float, endMs: Float, peaks: FloatArray, positionMs: Long?,
    onRange: (Float, Float) -> Unit, onPlay: () -> Unit,
) {
    val total = durationMs.toFloat()
    val minW = min(MIN_MS, total)
    val maxW = SoundRules.ENCODE_MAX_MS.toFloat()
    val start by rememberUpdatedState(startMs)
    val end by rememberUpdatedState(endMs)
    val range by rememberUpdatedState(onRange)
    // Uma ponta empurra a outra quando o trecho passa do limite.
    fun moveStart(ms: Float) { val s = ms.coerceIn(0f, total - minW); range(s, end.coerceIn(s + minW, min(s + maxW, total))) }
    fun moveEnd(ms: Float) { val e = ms.coerceIn(minW, total); range(start.coerceIn(max(0f, e - maxW), e - minW), e) }
    fun moveWindow(s: Float) { val w = end - start; val ns = s.coerceIn(0f, total - w); range(ns, ns + w) }

    val ink = popInk()
    val dim = MaterialTheme.colorScheme.outlineVariant
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            Modifier.fillMaxWidth().height(76.dp).clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant).border(2.dp, ink, shape)
                .pointerInput(durationMs) {
                    detectTapGestures { p -> moveWindow(p.x / size.width * total - (end - start) / 2) }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures { c, dx -> c.consume(); moveWindow(start + dx / size.width * total) }
                },
        ) {
            val x0 = startMs / total * size.width
            val x1 = endMs / total * size.width
            drawRect(Brand.Lemon, Offset(x0, 0f), Size((x1 - x0).coerceAtLeast(2f), size.height))
            val step = size.width / peaks.size
            peaks.forEachIndexed { i, v ->
                val cx = (i + 0.5f) * step
                val h = (v * size.height * 0.84f).coerceAtLeast(3f)
                drawRoundRect(
                    if (cx in x0..x1) Brand.Ink else dim.copy(alpha = 1f),
                    Offset(cx - step * 0.3f, (size.height - h) / 2), Size(step * 0.6f, h), CornerRadius(step * 0.3f),
                )
            }
            if (positionMs != null) {
                val x = positionMs / total * size.width
                drawLine(Brand.Coral, Offset(x, 0f), Offset(x, size.height), 3.dp.toPx())
            }
        }
        RangeSlider(
            value = startMs..endMs,
            onValueChange = { r ->
                if (r.start != start) moveStart(r.start) else if (r.endInclusive != end) moveEnd(r.endInclusive)
            },
            valueRange = 0f..total,
        )
        Nudge(stringResource(R.string.snd_start), startMs) { moveStart(start + it) }
        Nudge(stringResource(R.string.snd_end), endMs) { moveEnd(end + it) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PopChip(
                selected = true, onClick = onPlay,
                label = { Text(stringResource(if (positionMs != null) R.string.snd_stop else R.string.snd_listen)) },
                leadingIcon = { Icon(if (positionMs != null) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)) },
            )
            Text(stringResource(R.string.snd_length, seconds(endMs - startMs)), style = MaterialTheme.typography.labelLarge)
        }
        Text(
            stringResource(R.string.snd_trim_hint),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Ajuste fino de uma ponta, de 0,1 em 0,1 s. */
@Composable
private fun Nudge(label: String, ms: Float, onMove: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { onMove(-100f) }) { Text("−0,1") }
        Text(clock(ms), style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = { onMove(100f) }) { Text("+0,1") }
    }
}

private fun clock(ms: Float) = String.format(Locale.getDefault(), "%d:%04.1f", (ms / 60_000).toInt(), ms % 60_000 / 1000)
private fun seconds(ms: Float) = String.format(Locale.getDefault(), "%.1f", ms / 1000)

/** Grava até 10 s com o microfone, num arquivo temporário. */
@Composable
private fun RecordDialog(onDismiss: () -> Unit, onRecorded: (Uri) -> Unit) {
    val context = LocalContext.current
    val msgFailed = stringResource(R.string.snd_record_failed)
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var elapsed by remember { mutableLongStateOf(0L) }
    val recorded by rememberUpdatedState(onRecorded)

    fun start() {
        val dir = File(context.cacheDir, "recordings").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val f = File(dir, "rec_${System.currentTimeMillis()}.m4a")
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setAudioEncodingBitRate(128_000)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            file = f
            recorder = r
        } catch (t: Throwable) {
            Log.w(TAG, "Gravação falhou", t)
            r.release()
            Toast.makeText(context, msgFailed, Toast.LENGTH_LONG).show()
        }
    }

    fun finish() {
        val r = recorder ?: return
        recorder = null
        // stop() falha quando quase nada foi gravado.
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        val f = file
        if (ok && f != null) recorded(Uri.fromFile(f))
        else Toast.makeText(context, msgFailed, Toast.LENGTH_LONG).show()
    }

    DisposableEffect(Unit) { onDispose { recorder?.let { runCatching { it.stop() }; it.release() } } }
    LaunchedEffect(recorder) {
        if (recorder == null) return@LaunchedEffect
        val t0 = System.currentTimeMillis()
        while (true) {
            elapsed = System.currentTimeMillis() - t0
            if (elapsed >= SoundRules.MAX_DURATION_MS) { finish(); break }
            delay(50)
        }
    }

    AlertDialog(
        onDismissRequest = { if (recorder == null) onDismiss() },
        title = { Text(stringResource(R.string.snd_record_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (recorder == null) R.string.snd_record_hint else R.string.snd_recording, seconds(elapsed.toFloat())))
                if (recorder != null) LinearProgressIndicator(
                    progress = { (elapsed / SoundRules.MAX_DURATION_MS.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(), color = Brand.Coral,
                )
            }
        },
        confirmButton = {
            OutlinedButton(onClick = { if (recorder == null) start() else finish() }) {
                Icon(if (recorder == null) Icons.Rounded.Mic else Icons.Rounded.Stop, null, Modifier.size(18.dp), tint = Brand.Coral)
                Text("  " + stringResource(if (recorder == null) R.string.snd_record else R.string.snd_stop))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private suspend fun containerDurationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
    val r = android.media.MediaMetadataRetriever()
    try {
        r.setDataSource(context, uri)
        r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } finally {
        runCatching { r.release() }
    }
}
