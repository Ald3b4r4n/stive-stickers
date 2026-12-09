package br.com.arsoftwaredevelopment.stivestickers.ui.editor

import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopChip
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopIconBlock
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import br.com.arsoftwaredevelopment.stivestickers.R
import br.com.arsoftwaredevelopment.stivestickers.animated.AnimOptions
import br.com.arsoftwaredevelopment.stivestickers.animated.AnimatedStickerMaker
import br.com.arsoftwaredevelopment.stivestickers.animated.FrameSource
import br.com.arsoftwaredevelopment.stivestickers.animated.SoundStickerExporter
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.image.StickerSpec
import br.com.arsoftwaredevelopment.stivestickers.ui.components.AnimatedStickerImage
import br.com.arsoftwaredevelopment.stivestickers.ui.components.ConfirmDialog
import br.com.arsoftwaredevelopment.stivestickers.ui.components.PopButton
import br.com.arsoftwaredevelopment.stivestickers.ui.components.stickerBackground
import br.com.arsoftwaredevelopment.stivestickers.ui.theme.Brand
import br.com.arsoftwaredevelopment.stivestickers.whatsapp.WhatsAppHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Editor de figurinhas animadas (vídeo, GIF ou WebP) e, com [soundMode],
 * preparação de vídeo para a "figurinha com som" do WhatsApp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimatedEditorScreen(
    packId: String?,
    initialMedia: Uri?,
    soundMode: Boolean,
    onClose: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var source by remember { mutableStateOf<FrameSource?>(null) }
    var duration by remember { mutableStateOf(0L) }
    var startMs by remember { mutableFloatStateOf(0f) }
    var endMs by remember { mutableFloatStateOf(0f) }
    var fps by remember { mutableIntStateOf(10) }
    var fill by remember { mutableStateOf(true) }
    var removeBg by remember { mutableStateOf(false) }
    var outline by remember { mutableStateOf(true) }
    var outlineColor by remember { mutableStateOf(Color.White) }
    var outlineWidth by remember { mutableFloatStateOf(0.03f) }
    var spec by remember { mutableStateOf(StickerSpec()) }
    var target by remember { mutableStateOf(EditTarget.IMAGE) }
    var emojis by remember { mutableStateOf(listOf("😀")) }
    var previewRaw by remember { mutableStateOf<Bitmap?>(null) }
    var previewLayer by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var result by remember { mutableStateOf<AnimatedStickerMaker.Result?>(null) }
    var resultFile by remember { mutableStateOf<File?>(null) }
    var exported by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    // O leitor de vídeo não aceita leituras simultâneas (prévia, mini player e geração).
    val frameLock = remember { Mutex() }

    val maxWindow = if (soundMode) SoundStickerExporter.MAX_DURATION_MS else AnimatedStickerMaker.MAX_DURATION_MS

    val msgUnsupported = stringResource(if (soundMode) R.string.anim_unsupported_video else R.string.anim_unsupported)
    val msgNoAudio = stringResource(R.string.sound_no_audio)
    val msgLoading = stringResource(R.string.anim_loading)
    val msgAi = stringResource(R.string.ai_processing)
    val msgCompress = stringResource(R.string.anim_compressing)
    val msgFramesFmt = stringResource(R.string.anim_frames_progress)
    val msgExporting = stringResource(R.string.sound_exporting)
    val msgSaved = stringResource(R.string.sticker_saved)
    val msgPermission = stringResource(R.string.sound_permission)

    fun toast(m: String) = Toast.makeText(context, m, Toast.LENGTH_LONG).show()

    DisposableEffect(Unit) { onDispose { source?.close(); job?.cancel() } }

    fun coverScale(b: Bitmap) = max(b.width, b.height) / (0.92f * min(b.width, b.height))

    fun open(uri: Uri) {
        scope.launch {
            busy = msgLoading
            val src = try {
                FrameSource.openRobust(context, uri)
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                null
            }
            busy = null
            // Imagens paradas (ou GIF de 1 quadro) não servem para figurinha animada.
            if (src == null || src.durationMs < 150 || (soundMode && src.kind != FrameSource.Kind.VIDEO)) {
                src?.close(); toast(msgUnsupported)
                if (source == null) onClose()
                return@launch
            }
            if (soundMode && !src.hasAudio) toast(msgNoAudio)
            playing = false
            source?.close()
            source = src
            mediaUri = uri
            duration = src.durationMs
            startMs = 0f
            endMs = min(src.durationMs, if (soundMode) maxWindow else 3_000L).toFloat()
            previewRaw = null
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) open(uri) else if (source == null) onClose()
    }
    fun pick() = picker.launch(
        PickVisualMediaRequest(
            if (soundMode) ActivityResultContracts.PickVisualMedia.VideoOnly
            else ActivityResultContracts.PickVisualMedia.ImageAndVideo
        )
    )
    // Arquivos fora da galeria (Downloads, WhatsApp, Drive...): MP4 e outros vídeos, GIF e WebP.
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) open(uri)
    }
    fun pickFile() = runCatching {
        filePicker.launch(if (soundMode) arrayOf("video/*") else arrayOf("video/*", "image/gif", "image/webp"))
    }.let { }
    LaunchedEffect(Unit) { if (initialMedia != null) open(initialMedia) else pick() }

    // Quadro de prévia no início do trecho (com pequeno atraso enquanto arrasta).
    LaunchedEffect(source, startMs) {
        val src = source ?: return@LaunchedEffect
        delay(250)
        val f = withContext(Dispatchers.IO) {
            frameLock.withLock { runCatching { src.frameAt(startMs.toLong()) }.getOrNull() }
        } ?: return@LaunchedEffect
        val first = previewRaw == null
        previewRaw = f
        if (first) spec = spec.copy(scale = if (fill) coverScale(f) else 1f, offsetX = 0f, offsetY = 0f, rotation = 0f)
    }
    LaunchedEffect(previewRaw, removeBg, outline, outlineColor, outlineWidth) {
        val raw = previewRaw ?: return@LaunchedEffect
        if (soundMode || !removeBg) { previewLayer = raw; return@LaunchedEffect }
        busy = msgAi
        previewLayer = runCatching {
            AnimatedStickerMaker.processFrame(context, raw, options(startMs, endMs, fps, true, outline, outlineColor, outlineWidth, spec))
        }.getOrElse { removeBg = false; raw }
        busy = null
    }

    fun generate() {
        val src = source ?: return
        job = scope.launch {
            try {
                busy = msgLoading
                val r = frameLock.withLock {
                    AnimatedStickerMaker.make(
                    context, src,
                    options(startMs, endMs, fps, removeBg, outline, outlineColor, outlineWidth, spec),
                ) { p ->
                    scope.launch {
                        busy = when (p) {
                            is AnimatedStickerMaker.Progress.Frames -> msgFramesFmt.format(p.done, p.total)
                            AnimatedStickerMaker.Progress.Compressing -> msgCompress
                        }
                    }
                    }
                }
                val f = File(context.cacheDir, "anim_preview_${System.currentTimeMillis()}.webp")
                withContext(Dispatchers.IO) { f.writeBytes(r.bytes) }
                resultFile?.delete()
                resultFile = f
                result = r
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                toast(t.message ?: "Erro")
            } finally {
                busy = null
            }
        }
    }

    fun doExport() {
        val uri = mediaUri ?: return
        val raw = previewRaw ?: return
        job = scope.launch {
            try {
                busy = msgExporting
                SoundStickerExporter.export(
                    context, uri, startMs.toLong(), endMs.toLong(),
                    SoundStickerExporter.visibleRegion(raw.width, raw.height, spec),
                )
                exported = true
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                toast(t.message ?: "Erro")
            } finally {
                busy = null
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) doExport() else toast(msgPermission)
    }

    fun exportSound() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else doExport()
    }

    // Gerar, exportar ou ver o resultado pausa o mini player.
    LaunchedEffect(busy, result, exported) { if (busy != null || result != null || exported) playing = false }

    BackHandler {
        when {
            busy != null -> { job?.cancel(); busy = null }
            source != null -> confirmDiscard = true
            else -> onClose()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(if (soundMode) R.string.sound_title else R.string.anim_title))
                        Text(
                            stringResource(if (soundMode) R.string.sound_subtitle else R.string.anim_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (source != null) confirmDiscard = true else onClose() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = ::pick) { Icon(Icons.Rounded.VideoLibrary, stringResource(R.string.anim_pick)) }
                    IconButton(onClick = ::pickFile) { Icon(Icons.Rounded.FolderOpen, stringResource(R.string.pick_file)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val wide = maxWidth >= 720.dp
            if (source == null) {
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    PopIconBlock(
                        if (soundMode) Icons.Rounded.GraphicEq else Icons.Rounded.Movie,
                        fill = if (soundMode) Brand.Mint else Brand.Sky, size = 120.dp,
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(stringResource(if (soundMode) R.string.sound_pick_hint else R.string.anim_pick_hint), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    PopButton(stringResource(R.string.anim_pick), Icons.Rounded.VideoLibrary, ::pick)
                }
            } else {
                val stageSize = if (wide) min(maxWidth.value - 420f, maxHeight.value - 32f).dp
                else min(maxWidth.value - 32f, maxHeight.value * 0.42f).dp
                val stage: @Composable () -> Unit = {
                    ComposeStage(
                        layer = previewLayer,
                        spec = spec,
                        target = target,
                        onSpec = { spec = if (soundMode) it.copy(rotation = 0f) else it },
                        modifier = Modifier.size(stageSize),
                    )
                }
                val controls: @Composable (Modifier) -> Unit = { mod ->
                    Surface(
                        modifier = mod, color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground),
                    ) {
                        Column(Modifier.navigationBarsPadding()) {
                            Column(
                                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Trecho
                                SectionTitle(stringResource(R.string.anim_trim))
                                source?.let { src ->
                                    ClipPlayer(
                                        source = src,
                                        poster = previewRaw,
                                        startMs = startMs,
                                        endMs = endMs,
                                        fps = fps,
                                        playing = playing,
                                        onPlayingChange = { playing = it },
                                        frameLock = frameLock,
                                        soundByDefault = soundMode,
                                    )
                                }
                                Text(
                                    "${fmt(startMs)} – ${fmt(endMs)}  ·  ${fmt(endMs - startMs)}",
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                                )
                                if (duration > 300) {
                                    RangeSlider(
                                        value = startMs..endMs,
                                        valueRange = 0f..duration.toFloat(),
                                        onValueChange = { r ->
                                            var s = r.start; var e = r.endInclusive
                                            if (e - s > maxWindow) { if (s != startMs) e = s + maxWindow else s = e - maxWindow }
                                            if (e - s < 300f) { if (s != startMs) s = (e - 300f).coerceAtLeast(0f) else e = (s + 300f).coerceAtMost(duration.toFloat()) }
                                            startMs = s; endMs = e
                                        },
                                    )
                                }
                                Text(
                                    stringResource(if (soundMode) R.string.sound_trim_hint else R.string.anim_trim_hint),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                // Enquadramento
                                SectionTitle(stringResource(R.string.anim_framing))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PopChip(selected = fill, onClick = {
                                        fill = true; previewRaw?.let { spec = spec.copy(scale = coverScale(it), offsetX = 0f, offsetY = 0f) }
                                    }, label = { Text(stringResource(R.string.anim_fill)) })
                                    PopChip(selected = !fill, onClick = {
                                        fill = false; spec = spec.copy(scale = 1f, offsetX = 0f, offsetY = 0f)
                                    }, label = { Text(stringResource(R.string.anim_fit)) })
                                }
                                if (!soundMode) {
                                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                        SegmentedButton(
                                            selected = target == EditTarget.IMAGE, onClick = { target = EditTarget.IMAGE },
                                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                                            icon = { Icon(Icons.Rounded.Image, null, Modifier.size(18.dp)) },
                                        ) { Text(stringResource(R.string.move_image)) }
                                        SegmentedButton(
                                            selected = target == EditTarget.TEXT,
                                            onClick = { if (spec.text.isBlank()) showTextDialog = true else target = EditTarget.TEXT },
                                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                                            icon = { Icon(Icons.Rounded.TextFields, null, Modifier.size(18.dp)) },
                                        ) { Text(stringResource(R.string.move_text)) }
                                    }
                                }
                                Text(stringResource(R.string.gesture_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                if (soundMode) {
                                    SoundInfoCard()
                                } else {
                                    // Fluidez
                                    SectionTitle(stringResource(R.string.anim_fps))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(6, 10, 15).forEach { v ->
                                            PopChip(selected = fps == v, onClick = { fps = v }, label = { Text("$v fps") })
                                        }
                                    }
                                    // Remoção de fundo
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.AutoFixHigh, null, tint = Brand.Coral, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(R.string.mode_auto), style = MaterialTheme.typography.titleSmall)
                                            Text(stringResource(R.string.anim_ai_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(checked = removeBg, onCheckedChange = { removeBg = it })
                                    }
                                    if (removeBg) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            SectionTitle(stringResource(R.string.outline), Modifier.weight(1f))
                                            Switch(checked = outline, onCheckedChange = { outline = it })
                                        }
                                        if (outline) {
                                            ColorRow(outlineColor) { outlineColor = it }
                                            Slider(value = outlineWidth, onValueChange = { outlineWidth = it }, valueRange = 0.01f..0.06f)
                                        }
                                    }
                                    // Texto
                                    SectionTitle(stringResource(R.string.move_text))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        PopChip(
                                            selected = spec.text.isNotBlank(), onClick = { showTextDialog = true },
                                            label = { Text(stringResource(if (spec.text.isBlank()) R.string.add_text else R.string.edit_text)) },
                                            leadingIcon = { Icon(Icons.Rounded.TextFields, null, Modifier.size(18.dp)) },
                                        )
                                        if (spec.text.isNotBlank()) {
                                            TextButton(onClick = { spec = spec.copy(text = ""); target = EditTarget.IMAGE }) { Text(stringResource(R.string.remove_text)) }
                                        }
                                    }
                                    if (spec.text.isNotBlank()) {
                                        ColorRow(Color(spec.textColor)) { spec = spec.copy(textColor = it.toArgb()) }
                                        Slider(value = spec.textSize, onValueChange = { spec = spec.copy(textSize = it) }, valueRange = 0.05f..0.3f)
                                    }
                                    SectionTitle(stringResource(R.string.emoji))
                                    EmojiPicker(selected = emojis, onChange = { emojis = it })
                                }
                            }
                            PopButton(
                                text = stringResource(if (soundMode) R.string.sound_export else R.string.anim_generate),
                                icon = if (soundMode) Icons.Rounded.GraphicEq else Icons.Rounded.Movie,
                                onClick = { if (soundMode) exportSound() else generate() },
                                enabled = previewRaw != null,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
                if (wide) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { stage() }
                    controls(Modifier.width(400.dp).fillMaxHeight())
                } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.padding(vertical = 8.dp)) { stage() }
                    controls(Modifier.weight(1f).fillMaxWidth())
                }
            }

            busy?.let { msg ->
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable(onClick = {}),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(
                            Modifier.padding(28.dp).width(240.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(msg, textAlign = TextAlign.Center)
                            TextButton(onClick = { job?.cancel(); busy = null }) { Text(stringResource(R.string.cancel)) }
                        }
                    }
                }
            }
        }
    }

    // Resultado da figurinha animada
    val r = result
    val rf = resultFile
    if (r != null && rf != null) {
        AlertDialog(
            onDismissRequest = { result = null },
            title = { Text(stringResource(R.string.anim_result_title)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    AnimatedStickerImage(rf, Modifier.size(220.dp).clip(RoundedCornerShape(24.dp)).stickerBackground())
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.anim_result_info, r.frameCount, r.bytes.size / 1024),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = packId ?: return@TextButton
                    val bytes = r.bytes
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { runCatching { PackRepository.addSticker(id, bytes, emojis) }.isSuccess }
                        result = null
                        if (ok) { toast(msgSaved); onSaved() }
                    }
                }) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.anim_save))
                }
            },
            dismissButton = { TextButton(onClick = { result = null }) { Text(stringResource(R.string.anim_adjust)) } },
        )
    }

    // Vídeo para figurinha com som exportado
    if (exported) {
        AlertDialog(
            onDismissRequest = { exported = false },
            title = { Text(stringResource(R.string.sound_done_title)) },
            text = { Text(stringResource(R.string.sound_done_steps)) },
            confirmButton = {
                TextButton(onClick = {
                    exported = false
                    val pkg = WhatsAppHelper.installedApps(context).firstOrNull()
                    val launch = pkg?.let { context.packageManager.getLaunchIntentForPackage(it) }
                    if (launch != null) context.startActivity(launch)
                    onClose()
                }) { Text(stringResource(R.string.sound_open_whatsapp)) }
            },
            dismissButton = { TextButton(onClick = { exported = false }) { Text(stringResource(R.string.sound_another)) } },
        )
    }

    if (showTextDialog) {
        TextDialog(
            initial = spec.text,
            onDismiss = { showTextDialog = false },
            onConfirm = { spec = spec.copy(text = it); showTextDialog = false; if (it.isNotBlank()) target = EditTarget.TEXT },
        )
    }
    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.discard_title),
            message = null,
            confirmLabel = stringResource(R.string.discard),
            onDismiss = { confirmDiscard = false },
            onConfirm = { confirmDiscard = false; job?.cancel(); onClose() },
        )
    }
}

private fun options(
    start: Float, end: Float, fps: Int, removeBg: Boolean, outline: Boolean,
    outlineColor: Color, outlineWidth: Float, spec: StickerSpec,
) = AnimOptions(
    startMs = start.toLong(), endMs = end.toLong(), fps = fps, removeBackground = removeBg,
    outline = outline, outlineColor = outlineColor.toArgb(), outlineWidth = outlineWidth, spec = spec,
)

private fun fmt(ms: Float) = String.format(Locale.getDefault(), "%.1fs", ms / 1000f)

@Composable
private fun SoundInfoCard() {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
        Row(Modifier.padding(14.dp)) {
            Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.sound_info), style = MaterialTheme.typography.bodySmall)
        }
    }
}
